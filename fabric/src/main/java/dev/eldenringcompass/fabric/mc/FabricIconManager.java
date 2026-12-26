package dev.eldenringcompass.fabric.mc;

import com.mojang.blaze3d.platform.NativeImage;
import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.compass.CompassMath;
import dev.eldenringcompass.core.icon.IconRegistry;
import dev.eldenringcompass.core.icon.IconSource;
import dev.eldenringcompass.core.icon.WaypointIcon;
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
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Automatically discovers and caches built-in PNG icons from
 * {@code assets/eldenringcompass/textures/waypoints/} and external user PNGs from
 * {@code config/eldenringcompass/icons/}.
 */
public final class FabricIconManager {
    private static final String BUILTIN_PREFIX = "textures/waypoints";
    private static final Map<String, Identifier> TEXTURES = new HashMap<>();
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
        TEXTURES.clear();

        // 1. Auto-discover bundled PNGs from assets/eldenringcompass/textures/waypoints/
        Map<Identifier, Resource> resources = mc.getResourceManager().listResources(
            BUILTIN_PREFIX,
            id -> id.getNamespace().equals(EldenRingCompassCore.MOD_ID)
                && id.getPath().toLowerCase(Locale.ROOT).endsWith(".png")
        );
        for (Identifier resId : resources.keySet()) {
            String path = resId.getPath();
            String fileName = path.substring(path.lastIndexOf('/') + 1);
            String iconId = IconRegistry.sanitizeIconId(fileName);
            if (iconId.isEmpty()) {
                continue;
            }
            discovered.add(new WaypointIcon(iconId, IconRegistry.prettyName(iconId), IconSource.BUILTIN));
            TEXTURES.put(iconId, resId);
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
                    try (InputStream in = Files.newInputStream(png)) {
                        NativeImage image = NativeImage.read(in);
                        Identifier texId = Identifier.fromNamespaceAndPath(
                            EldenRingCompassCore.MOD_ID,
                            "external/" + iconId
                        );
                        DynamicTexture dynamicTexture = new DynamicTexture(() -> "erc_icon_" + iconId, image);
                        mc.getTextureManager().register(texId, dynamicTexture);
                        discovered.removeIf(existing -> existing.id().equals(iconId));
                        discovered.add(new WaypointIcon(iconId, IconRegistry.prettyName(iconId), IconSource.EXTERNAL));
                        TEXTURES.put(iconId, texId);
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
        return iconId != null && !iconId.isBlank() && TEXTURES.containsKey(iconId);
    }

    /**
     * Draws a registered icon scaled neatly into a square {@code size x size} box
     * with smooth alpha tinting. Returns {@code false} if the icon is unavailable.
     */
    public static boolean drawIcon(
        GuiGraphicsExtractor graphics,
        String iconId,
        int x,
        int y,
        int size,
        float alpha
    ) {
        Identifier texId = TEXTURES.get(iconId);
        if (texId == null) {
            return false;
        }
        int color = CompassMath.withAlpha(0xFFFFFFFF, alpha);
        if ((color >>> 24) < 8) {
            return true;
        }
        // Using region=1x1 and texture=1x1 maps full UV [0..1] regardless of PNG resolution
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
}
