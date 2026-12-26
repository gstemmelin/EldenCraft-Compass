package dev.eldenringcompass.fabric.mc;

import com.mojang.blaze3d.platform.NativeImage;
import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.compass.CompassMath;
import dev.eldenringcompass.core.icon.IconRegistry;
import dev.eldenringcompass.core.icon.IconSource;
import dev.eldenringcompass.core.icon.WaypointIcon;
import dev.eldenringcompass.core.style.IconColorMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Automatically discovers built-in PNG icons from
 * {@code assets/eldenringcompass/textures/waypoints/} and external user PNGs from
 * {@code config/eldenringcompass/icons/}, and dynamically generates cached styled
 * variants ({@link IconColorMode}) so icons match each compass theme.
 */
public final class FabricIconManager {
    private static final String BUILTIN_PREFIX = "textures/waypoints";
    private static final Map<String, Identifier> BASE_TEXTURES = new HashMap<>();
    private static final Map<String, byte[]> RAW_PNG_BYTES = new HashMap<>();
    private static final Map<String, Map<IconColorMode, Identifier>> STYLED_TEXTURES = new HashMap<>();
    private static boolean loaded = false;

    private FabricIconManager() {}

    public static void ensureLoaded(EldenRingCompassCore core) {
        if (!loaded) {
            reload(core);
        }
    }

    public static void reload(EldenRingCompassCore core) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || mc.getResourceManager() == null || mc.getTextureManager() == null) {
            return;
        }

        List<WaypointIcon> discovered = new ArrayList<>();
        BASE_TEXTURES.clear();
        RAW_PNG_BYTES.clear();
        STYLED_TEXTURES.clear();

        // 1. Auto-discover bundled PNGs from assets/eldenringcompass/textures/waypoints/
        Map<Identifier, Resource> resources = mc.getResourceManager().listResources(
            BUILTIN_PREFIX,
            id -> id.getNamespace().equals(EldenRingCompassCore.MOD_ID)
                && id.getPath().toLowerCase(Locale.ROOT).endsWith(".png")
        );
        for (Map.Entry<Identifier, Resource> entry : resources.entrySet()) {
            Identifier resId = entry.getKey();
            String path = resId.getPath();
            String fileName = path.substring(path.lastIndexOf('/') + 1);
            String iconId = IconRegistry.sanitizeIconId(fileName);
            if (iconId.isEmpty()) {
                continue;
            }
            discovered.add(new WaypointIcon(iconId, IconRegistry.prettyName(iconId), IconSource.BUILTIN));
            BASE_TEXTURES.put(iconId, resId);
            try (InputStream in = entry.getValue().open()) {
                RAW_PNG_BYTES.put(iconId, in.readAllBytes());
            } catch (Exception e) {
                core.logger().warn("Failed to cache raw bytes for icon " + iconId + ": " + e.getMessage());
            }
        }

        // 2. Auto-discover external user PNGs from config/eldenringcompass/icons/
        Path externalDir = core.paths().externalIconsDir();
        try {
            Files.createDirectories(externalDir);
            try (Stream<Path> files = Files.list(externalDir)) {
                List<Path> pngs = files
                    .filter(p -> Files.isRegularFile(p) && p.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".png"))
                    .toList();
                for (Path png : pngs) {
                    String iconId = IconRegistry.sanitizeIconId(png.getFileName().toString());
                    if (iconId.isEmpty()) {
                        continue;
                    }
                    try {
                        byte[] bytes = Files.readAllBytes(png);
                        NativeImage image = NativeImage.read(bytes);
                        Identifier texId = Identifier.fromNamespaceAndPath(
                            EldenRingCompassCore.MOD_ID,
                            "external/" + iconId
                        );
                        DynamicTexture dynamicTexture = new DynamicTexture(() -> "erc_icon_" + iconId, image);
                        mc.getTextureManager().register(texId, dynamicTexture);
                        discovered.removeIf(existing -> existing.id().equals(iconId));
                        discovered.add(new WaypointIcon(iconId, IconRegistry.prettyName(iconId), IconSource.EXTERNAL));
                        BASE_TEXTURES.put(iconId, texId);
                        RAW_PNG_BYTES.put(iconId, bytes);
                    } catch (Exception e) {
                        core.logger().warn("Failed to load external waypoint icon " + png + ": " + e.getMessage());
                    }
                }
            }
        } catch (Exception e) {
            core.logger().warn("Failed to scan external icons directory " + externalDir + ": " + e.getMessage());
        }

        core.icons().replaceAll(discovered);
        loaded = true;
        core.logger().info("Loaded " + discovered.size() + " waypoint icons.");
    }

    public static boolean hasTexture(String iconId) {
        return iconId != null && !iconId.isBlank() && BASE_TEXTURES.containsKey(iconId);
    }

    public static boolean drawIcon(
        GuiGraphicsExtractor graphics,
        String iconId,
        int x,
        int y,
        int size,
        float alpha
    ) {
        return drawIcon(graphics, iconId, x, y, size, alpha, IconColorMode.ORIGINAL);
    }

    /**
     * Draws a registered icon styled with {@code colorMode} and scaled neatly into a
     * square {@code size x size} box with smooth alpha tinting.
     */
    public static boolean drawIcon(
        GuiGraphicsExtractor graphics,
        String iconId,
        int x,
        int y,
        int size,
        float alpha,
        IconColorMode colorMode
    ) {
        Identifier texId = resolveStyledTexture(iconId, colorMode == null ? IconColorMode.ORIGINAL : colorMode);
        if (texId == null) {
            return false;
        }
        int color = CompassMath.withAlpha(0xFFFFFFFF, alpha);
        if ((color >>> 24) < 8) {
            return true;
        }
        graphics.blit(
            RenderPipelines.GUI_TEXTURED,
            texId,
            x,
            y,
            0.0f,
            0.0f,
            size,
            size,
            1,
            1,
            1,
            1,
            color
        );
        return true;
    }

    private static Identifier resolveStyledTexture(String iconId, IconColorMode mode) {
        Identifier base = BASE_TEXTURES.get(iconId);
        if (base == null) {
            return null;
        }
        if (mode == IconColorMode.ORIGINAL) {
            return base;
        }

        Map<IconColorMode, Identifier> variants = STYLED_TEXTURES.computeIfAbsent(
            iconId, k -> new EnumMap<>(IconColorMode.class)
        );
        Identifier existing = variants.get(mode);
        if (existing != null) {
            return existing;
        }

        byte[] raw = RAW_PNG_BYTES.get(iconId);
        Minecraft mc = Minecraft.getInstance();
        if (raw == null || mc == null || mc.getTextureManager() == null) {
            return base;
        }

        try {
            NativeImage source = NativeImage.read(raw);
            int w = source.getWidth();
            int h = source.getHeight();
            NativeImage transformed = new NativeImage(w, h, false);
            for (int py = 0; py < h; py++) {
                for (int px = 0; px < w; px++) {
                    transformed.setPixel(px, py, mode.transformArgb(source.getPixel(px, py)));
                }
            }
            source.close();

            String modeKey = mode.name().toLowerCase(Locale.ROOT);
            Identifier variantId = Identifier.fromNamespaceAndPath(
                EldenRingCompassCore.MOD_ID,
                "styled/" + modeKey + "/" + iconId
            );
            DynamicTexture dynamic = new DynamicTexture(() -> "erc_" + modeKey + "_" + iconId, transformed);
            mc.getTextureManager().register(variantId, dynamic);
            variants.put(mode, variantId);
            return variantId;
        } catch (Exception ignored) {
            return base;
        }
    }
}
