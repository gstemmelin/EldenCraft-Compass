package dev.eldenringcompass.mc1211;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.icon.IconRegistry;
import dev.eldenringcompass.core.icon.IconSource;
import dev.eldenringcompass.core.icon.WaypointIcon;
import dev.eldenringcompass.core.style.IconColorMode;
import dev.eldenringcompass.core.waypoint.WaypointPalette;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

public final class FabricIconManager {
    private static final String BUILTIN_PREFIX = "textures/waypoints";

    private record VariantKey(String iconId, IconColorMode mode, int customColor) {}

    private static final Map<String, ResourceLocation> BASE_TEXTURES = new HashMap<>();
    private static final Map<String, byte[]> RAW_PNG_BYTES = new HashMap<>();
    private static final Map<VariantKey, ResourceLocation> VARIANT_TEXTURES = new HashMap<>();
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
        VARIANT_TEXTURES.clear();

        Map<ResourceLocation, Resource> resources = mc.getResourceManager().listResources(
            BUILTIN_PREFIX,
            id -> id.getNamespace().equals(EldenRingCompassCore.MOD_ID)
                && id.getPath().toLowerCase(Locale.ROOT).endsWith(".png")
        );
        for (Map.Entry<ResourceLocation, Resource> entry : resources.entrySet()) {
            ResourceLocation resId = entry.getKey();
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
                        ResourceLocation texId = ResourceLocation.fromNamespaceAndPath(
                            EldenRingCompassCore.MOD_ID,
                            "external/" + iconId
                        );
                        DynamicTexture dynamicTexture = new DynamicTexture(image);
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
        GuiGraphics graphics,
        String iconId,
        int x,
        int y,
        int size,
        float alpha,
        IconColorMode colorMode,
        int customColor
    ) {
        IconColorMode safeMode = colorMode == null ? IconColorMode.ORIGINAL : colorMode;
        ResourceLocation texId = resolveVariantTexture(iconId, safeMode, customColor);
        if (texId == null) {
            return false;
        }
        if (alpha < 0.03f) {
            return true;
        }
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, Math.max(0.0f, Math.min(1.0f, alpha)));
        graphics.blit(texId, x, y, size, size, 0.0f, 0.0f, 1, 1, 1, 1);
        RenderSystem.setShaderColor(1.0f, 1.0f, 1.0f, 1.0f);
        return true;
    }

    private static ResourceLocation resolveVariantTexture(String iconId, IconColorMode mode, int customColor) {
        ResourceLocation base = BASE_TEXTURES.get(iconId);
        if (base == null) {
            return null;
        }
        boolean useCustom = customColor != WaypointPalette.DEFAULT_STYLE_COLOR;
        int normalizedCustom = useCustom ? (customColor & 0x00FFFFFF) : WaypointPalette.DEFAULT_STYLE_COLOR;
        if (!useCustom && mode == IconColorMode.ORIGINAL) {
            return base;
        }
        VariantKey key = new VariantKey(iconId, useCustom ? IconColorMode.ORIGINAL : mode, normalizedCustom);
        ResourceLocation existing = VARIANT_TEXTURES.get(key);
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
                    int argb = abgrToArgb(source.getPixelRGBA(px, py));
                    int outArgb = useCustom
                        ? IconColorMode.tintArgb(argb, normalizedCustom)
                        : mode.transformArgb(argb);
                    transformed.setPixelRGBA(px, py, argbToAbgr(outArgb));
                }
            }
            source.close();
            String suffix = useCustom
                ? String.format(Locale.ROOT, "rgb_%06x", normalizedCustom)
                : mode.name().toLowerCase(Locale.ROOT);
            ResourceLocation variantId = ResourceLocation.fromNamespaceAndPath(
                EldenRingCompassCore.MOD_ID,
                "styled/" + suffix + "/" + iconId
            );
            mc.getTextureManager().register(variantId, new DynamicTexture(transformed));
            VARIANT_TEXTURES.put(key, variantId);
            return variantId;
        } catch (Exception ignored) {
            return base;
        }
    }

    private static int abgrToArgb(int abgr) {
        int a = abgr & 0xFF000000;
        int b = (abgr >>> 16) & 0xFF;
        int g = abgr & 0x0000FF00;
        int r = abgr & 0xFF;
        return a | (r << 16) | g | b;
    }

    private static int argbToAbgr(int argb) {
        int a = argb & 0xFF000000;
        int r = (argb >>> 16) & 0xFF;
        int g = argb & 0x0000FF00;
        int b = argb & 0xFF;
        return a | (b << 16) | g | r;
    }
}
