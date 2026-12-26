package dev.eldenringcompass.fabric.mc;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.style.CompassStyle;
import dev.eldenringcompass.core.style.StyleRegistry;
import dev.eldenringcompass.core.waypoint.ElevationDirection;
import dev.eldenringcompass.core.waypoint.Waypoint;
import dev.eldenringcompass.core.waypoint.WaypointPalette;
import dev.eldenringcompass.core.waypoint.WaypointProjection;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;

/**
 * In-game selector for compass styles ({@link StyleRegistry}) with a live preview.
 * Dynamically lists all registered styles so new styles appear automatically.
 */
public final class StyleSelectorScreen extends Screen {
    private static final int PREVIEW_WIDTH = 260;
    private static final int PREVIEW_HEIGHT = 20;

    private final Screen parent;
    private final EldenRingCompassCore core;
    private final String originalStyleId;
    private String selectedStyleId;

    public StyleSelectorScreen(Screen parent, EldenRingCompassCore core) {
        super(Component.translatable("screen.eldenringcompass.styles_title"));
        this.parent = parent;
        this.core = core;
        this.originalStyleId = StyleRegistry.resolveId(core.settings().styleId);
        this.selectedStyleId = this.originalStyleId;
    }

    @Override
    protected void init() {
        clearWidgets();
        List<CompassStyle> styles = StyleRegistry.all();
        int centerX = this.width / 2;
        int btnWidth = 100;
        int gap = 8;
        int totalWidth = styles.size() * btnWidth + Math.max(0, styles.size() - 1) * gap;
        int startX = centerX - totalWidth / 2;
        int buttonsY = this.height / 2 + 12;

        for (int i = 0; i < styles.size(); i++) {
            CompassStyle style = styles.get(i);
            boolean active = style.id().equals(selectedStyleId);
            Component label = active
                ? Component.literal("[ ").append(Component.translatable(style.translationKey())).append(" ]")
                : Component.translatable(style.translationKey());
            addRenderableWidget(Button.builder(label, btn -> {
                selectedStyleId = style.id();
                init();
            }).bounds(startX + i * (btnWidth + gap), buttonsY, btnWidth, 22).build());
        }

        int footerY = buttonsY + 38;
        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.save"),
            btn -> {
                core.settings().styleId = selectedStyleId;
                core.saveSettings();
                onClose();
            }
        ).bounds(centerX - 104, footerY, 100, 20).build());

        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.cancel"),
            btn -> {
                core.settings().styleId = originalStyleId;
                onClose();
            }
        ).bounds(centerX + 4, footerY, 100, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        CompassStyle previewStyle = StyleRegistry.get(selectedStyleId);

        graphics.centeredText(this.font, this.title, centerX, this.height / 2 - 78, 0xFFEBD9B4);
        graphics.centeredText(
            this.font,
            Component.translatable("screen.eldenringcompass.styles_preview"),
            centerX,
            this.height / 2 - 60,
            0xFFB8A98A
        );

        int previewX = centerX - PREVIEW_WIDTH / 2;
        int previewY = this.height / 2 - 42;

        // Subtle preview frame backdrop so translucent styles are easy to compare
        graphics.fill(previewX - 12, previewY - 10, previewX + PREVIEW_WIDTH + 12, previewY + PREVIEW_HEIGHT + 28, 0x44222830);
        graphics.outline(previewX - 12, previewY - 10, PREVIEW_WIDTH + 24, PREVIEW_HEIGHT + 38, 0x55888888);

        // Gentle sweeping yaw to demonstrate edge fading & movement
        double sweepYaw = 180.0 + Math.sin(System.currentTimeMillis() / 1600.0) * 18.0;

        // Sample waypoints so every style token (badge/icon, arrows, focused label) is visible
        FabricIconManager.ensureLoaded(core);
        List<WaypointProjection> sampleWaypoints = List.of(
            new WaypointProjection(
                Waypoint.create(
                    Component.translatable("preview.eldenringcompass.sample_grace").getString(),
                    0, 78, -120, "minecraft:overworld", WaypointPalette.DEFAULT_STYLE_COLOR, "grace", true
                ),
                0.0f, 1.0f, 120.0, 0.0, ElevationDirection.UP, true
            ),
            new WaypointProjection(
                Waypoint.create(
                    Component.translatable("preview.eldenringcompass.sample_cave").getString(),
                    80, 42, -80, "minecraft:overworld", WaypointPalette.DEFAULT_STYLE_COLOR, "cave", true
                ),
                66.0f, 1.0f, 113.0, 45.0, ElevationDirection.DOWN, false
            )
        );

        CompassHudRenderer.renderBar(
            graphics,
            this.font,
            previewStyle,
            previewX,
            previewY,
            PREVIEW_WIDTH,
            PREVIEW_HEIGHT,
            sweepYaw,
            sampleWaypoints,
            core.settings(),
            1.0f
        );
    }

    @Override
    public void onClose() {
        this.minecraft.gui.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
