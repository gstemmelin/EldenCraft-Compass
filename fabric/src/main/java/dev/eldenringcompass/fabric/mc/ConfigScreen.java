package dev.eldenringcompass.fabric.mc;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.config.CompassSettings;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Main configuration screen accessible via keybind and Mod Menu.
 */
public final class ConfigScreen extends Screen {
    private final Screen parent;
    private final EldenRingCompassCore core;
    private final CompassSettings draft;
    private boolean resetAllPending = false;

    private EditBox thresholdBox;

    public ConfigScreen(Screen parent, EldenRingCompassCore core) {
        super(Component.translatable("screen.eldenringcompass.config_title"));
        this.parent = parent;
        this.core = core;
        this.draft = core.settings().copy();
    }

    @Override
    protected void init() {
        clearWidgets();
        if (!resetAllPending) {
            // Keep draft synced if a child screen (e.g. WaypointListScreen) toggled degrees
            draft.showHeadingDegrees = core.settings().showHeadingDegrees;
            draft.styleId = core.settings().styleId;
            draft.copyLayoutFrom(core.settings());
        }
        int centerX = this.width / 2;
        int colGap = 8;
        int colW = 148;
        int leftX = centerX - colW - colGap / 2;
        int rightX = centerX + colGap / 2;
        int y = Math.max(36, this.height / 2 - 98);

        // Row 1: Compass | Degrees
        addToggle(leftX, y, colW, "opt.eldenringcompass.compass", () -> draft.showCompass, v -> draft.showCompass = v);
        addToggle(rightX, y, colW, "opt.eldenringcompass.degrees", () -> draft.showHeadingDegrees, v -> draft.showHeadingDegrees = v);

        // Row 2: Ticks | Arrows
        y += 24;
        addToggle(leftX, y, colW, "opt.eldenringcompass.ticks", () -> draft.showTicks, v -> draft.showTicks = v);
        addToggle(rightX, y, colW, "opt.eldenringcompass.arrows", () -> draft.showArrows, v -> draft.showArrows = v);

        // Row 3: Distances | Names
        y += 24;
        addToggle(leftX, y, colW, "opt.eldenringcompass.distances", () -> draft.showDistances, v -> draft.showDistances = v);
        addToggle(rightX, y, colW, "opt.eldenringcompass.names", () -> draft.showNames, v -> draft.showNames = v);

        // Row 4: Death waypoint | Auto-remove death waypoint
        y += 24;
        addToggle(leftX, y, colW, "opt.eldenringcompass.death_waypoint", () -> draft.deathWaypointEnabled, v -> draft.deathWaypointEnabled = v);
        addToggle(rightX, y, colW, "opt.eldenringcompass.auto_remove_death", () -> draft.autoRemoveDeathWaypoint, v -> draft.autoRemoveDeathWaypoint = v);

        // Row 5: Height threshold
        y += 30;
        thresholdBox = new EditBox(this.font, rightX, y, colW, 18, Component.translatable("opt.eldenringcompass.height_threshold"));
        thresholdBox.setMaxLength(6);
        thresholdBox.setValue(formatNumber(draft.elevationThreshold));
        addRenderableWidget(thresholdBox);

        // Row 5: Quick navigation buttons (HUD Editor | Styles | Waypoints)
        y += 30;
        int thirdW = (colW * 2 + colGap - 12) / 3;
        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.edit_hud"),
            btn -> {
                applyAndPersist();
                this.minecraft.gui.setScreen(new HudEditorScreen(this, core));
            }
        ).bounds(leftX, y, thirdW, 20).build());

        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.styles"),
            btn -> {
                applyAndPersist();
                this.minecraft.gui.setScreen(new StyleSelectorScreen(this, core));
            }
        ).bounds(leftX + thirdW + 6, y, thirdW, 20).build());

        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.waypoints"),
            btn -> {
                applyAndPersist();
                this.minecraft.gui.setScreen(new WaypointListScreen(this, core));
            }
        ).bounds(leftX + (thirdW + 6) * 2, y, thirdW, 20).build());

        // Footer: Reset | Save | Cancel
        y += 30;
        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.reset"),
            btn -> {
                draft.resetAll();
                resetAllPending = true;
                init();
            }
        ).bounds(leftX, y, 88, 20).build());

        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.save"),
            btn -> {
                applyAndPersist();
                onClose();
            }
        ).bounds(leftX + 94, y, 102, 20).build());

        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.cancel"),
            btn -> onClose()
        ).bounds(leftX + 202, y, 102, 20).build());
    }

    private void addToggle(
        int x,
        int y,
        int w,
        String key,
        java.util.function.BooleanSupplier getter,
        java.util.function.Consumer<Boolean> setter
    ) {
        addRenderableWidget(Button.builder(toggleLabel(key, getter.getAsBoolean()), btn -> {
            boolean next = !getter.getAsBoolean();
            setter.accept(next);
            btn.setMessage(toggleLabel(key, next));
        }).bounds(x, y, w, 20).build());
    }

    private Component toggleLabel(String key, boolean enabled) {
        Component state = Component.translatable(enabled ? "gui.eldenringcompass.on" : "gui.eldenringcompass.off");
        return Component.translatable(key, state);
    }

    private void applyAndPersist() {
        try {
            double val = Double.parseDouble(thresholdBox.getValue().trim().replace(',', '.'));
            draft.elevationThreshold = val;
        } catch (NumberFormatException ignored) {}
        draft.sanitize();
        if (resetAllPending) {
            core.settings().copyFrom(draft);
            resetAllPending = false;
        } else {
            // Only overwrite the options owned by ConfigScreen so layout and style
            // edits saved inside child screens (HUD Editor / Styles) are never lost.
            core.settings().copyGeneralOptionsFrom(draft);
        }
        core.saveSettings();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int startY = Math.max(36, this.height / 2 - 98);
        int leftX = centerX - 148 - 4;

        graphics.centeredText(this.font, this.title, centerX, startY - 24, 0xFFEBD9B4);
        graphics.text(
            this.font,
            Component.translatable("opt.eldenringcompass.height_threshold"),
            leftX,
            startY + 107,
            0xFFD0C4AA,
            true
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

    private static String formatNumber(double value) {
        if (Math.rint(value) == value) {
            return String.valueOf((long) value);
        }
        return String.format("%.1f", value);
    }
}
