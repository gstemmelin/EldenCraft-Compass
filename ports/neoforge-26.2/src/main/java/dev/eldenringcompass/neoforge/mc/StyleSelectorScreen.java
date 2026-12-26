package dev.eldenringcompass.neoforge.mc;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.style.CompassStyle;
import dev.eldenringcompass.core.style.StyleRegistry;
import dev.eldenringcompass.core.waypoint.ElevationDirection;
import dev.eldenringcompass.core.waypoint.Waypoint;
import dev.eldenringcompass.core.waypoint.WaypointPalette;
import dev.eldenringcompass.core.waypoint.WaypointProjection;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.List;

/**
 * Theme-adaptive style selector with live animated preview.
 * Selecting a style previews the entire screen chrome, buttons, compass bar, and icons immediately.
 */
public final class StyleSelectorScreen extends Screen {
    private static final int PREVIEW_WIDTH = 260;
    private static final int PREVIEW_HEIGHT = 20;
    private static final int PANEL_W = 328;
    private static final int PANEL_H = 186;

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

    private CompassStyle previewStyle() {
        return StyleRegistry.get(selectedStyleId);
    }

    @Override
    protected void init() {
        clearWidgets();
        List<CompassStyle> styles = StyleRegistry.all();
        int panelY = Math.max(12, (this.height - PANEL_H) / 2);
        int centerX = this.width / 2;

        int btnWidth = 92;
        int gap = 8;
        int totalWidth = styles.size() * btnWidth + Math.max(0, styles.size() - 1) * gap;
        int startX = centerX - totalWidth / 2;
        int buttonsY = panelY + 118;

        for (int i = 0; i < styles.size(); i++) {
            CompassStyle style = styles.get(i);
            boolean active = style.id().equals(selectedStyleId);
            Component label = Component.translatable(style.translationKey());
            addRenderableWidget(active
                ? ThemedButton.primary(startX + i * (btnWidth + gap), buttonsY, btnWidth, 22, label, btn -> {
                    selectedStyleId = style.id();
                    init();
                }, this::previewStyle)
                : ThemedButton.create(startX + i * (btnWidth + gap), buttonsY, btnWidth, 22, label, btn -> {
                    selectedStyleId = style.id();
                    init();
                }, this::previewStyle)
            );
        }

        int footerY = panelY + PANEL_H - 30;
        addRenderableWidget(ThemedButton.create(
            centerX - 102, footerY, 96, 20,
            Component.translatable("gui.eldenringcompass.cancel"),
            btn -> {
                core.settings().styleId = originalStyleId;
                onClose();
            },
            this::previewStyle
        ));

        addRenderableWidget(ThemedButton.primary(
            centerX + 6, footerY, 96, 20,
            Component.translatable("gui.eldenringcompass.save"),
            btn -> {
                core.settings().styleId = selectedStyleId;
                core.saveSettings();
                onClose();
            },
            this::previewStyle
        ));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        CompassStyle style = previewStyle();
        graphics.fill(0, 0, this.width, this.height, ThemeChrome.dimBackdrop(style));

        int panelX = (this.width - PANEL_W) / 2;
        int panelY = Math.max(12, (this.height - PANEL_H) / 2);
        int centerX = this.width / 2;

        ThemeChrome.drawPanel(graphics, style, panelX, panelY, PANEL_W, PANEL_H);
        ThemeChrome.drawHeader(
            graphics, this.font, style, this.title,
            Component.translatable("screen.eldenringcompass.styles_preview"),
            centerX, panelY + 11, PANEL_W
        );

        int previewX = centerX - PREVIEW_WIDTH / 2;
        int previewY = panelY + 56;

        // Subtle preview showcase container
        graphics.fill(previewX - 14, previewY - 12, previewX + PREVIEW_WIDTH + 14, previewY + PREVIEW_HEIGHT + 30, 0x33181E24);
        graphics.outline(previewX - 14, previewY - 12, PREVIEW_WIDTH + 28, PREVIEW_HEIGHT + 42, ThemeChrome.dividerColor(style));

        double sweepYaw = 180.0 + Math.sin(System.currentTimeMillis() / 1600.0) * 18.0;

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
            graphics, this.font, style,
            previewX, previewY, PREVIEW_WIDTH, PREVIEW_HEIGHT,
            sweepYaw, sampleWaypoints, core.settings(), 1.0f
        );

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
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
