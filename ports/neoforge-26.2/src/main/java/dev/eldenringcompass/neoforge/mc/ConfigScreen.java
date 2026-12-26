package dev.eldenringcompass.neoforge.mc;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.config.CompassSettings;
import dev.eldenringcompass.core.style.CompassStyle;
import dev.eldenringcompass.core.style.StyleRegistry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Polished, theme-adaptive configuration screen accessible via keybind (O) and Mod Menu.
 */
public final class ConfigScreen extends Screen {
    private static final int PANEL_W = 348;
    private static final int PANEL_H = 238;
    private static final int PAD_X = 16;
    private static final int COL_GAP = 8;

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

    private CompassStyle activeStyle() {
        return StyleRegistry.get(resetAllPending ? draft.styleId : core.settings().styleId);
    }

    @Override
    protected void init() {
        clearWidgets();
        if (!resetAllPending) {
            draft.showHeadingDegrees = core.settings().showHeadingDegrees;
            draft.styleId = core.settings().styleId;
            draft.copyLayoutFrom(core.settings());
        }

        int panelX = (this.width - PANEL_W) / 2;
        int panelY = Math.max(10, (this.height - PANEL_H) / 2);
        int innerW = PANEL_W - PAD_X * 2;
        int colW = (innerW - COL_GAP) / 2;
        int leftX = panelX + PAD_X;
        int rightX = leftX + colW + COL_GAP;

        // Section 1: Display toggles
        int y = panelY + 52;
        addToggle(leftX, y, colW, "opt.eldenringcompass.compass_short", () -> draft.showCompass, v -> draft.showCompass = v);
        addToggle(rightX, y, colW, "opt.eldenringcompass.degrees_short", () -> draft.showHeadingDegrees, v -> draft.showHeadingDegrees = v);
        y += 22;
        addToggle(leftX, y, colW, "opt.eldenringcompass.ticks_short", () -> draft.showTicks, v -> draft.showTicks = v);
        addToggle(rightX, y, colW, "opt.eldenringcompass.arrows_short", () -> draft.showArrows, v -> draft.showArrows = v);
        y += 22;
        addToggle(leftX, y, colW, "opt.eldenringcompass.distances_short", () -> draft.showDistances, v -> draft.showDistances = v);
        addToggle(rightX, y, colW, "opt.eldenringcompass.names_short", () -> draft.showNames, v -> draft.showNames = v);

        // Section 2: Waypoints & Death
        y += 34;
        addToggle(leftX, y, colW, "opt.eldenringcompass.death_wp_short", () -> draft.deathWaypointEnabled, v -> draft.deathWaypointEnabled = v);
        addToggle(rightX, y, colW, "opt.eldenringcompass.auto_clear_short", () -> draft.autoRemoveDeathWaypoint, v -> draft.autoRemoveDeathWaypoint = v);
        y += 23;
        thresholdBox = new EditBox(this.font, rightX, y, colW - 44, 18, Component.translatable("opt.eldenringcompass.height_threshold"));
        thresholdBox.setMaxLength(6);
        thresholdBox.setValue(formatNumber(draft.elevationThreshold));
        addRenderableWidget(thresholdBox);

        // Section 3: Customization actions
        y += 34;
        int thirdW = (innerW - 12) / 3;
        addRenderableWidget(ThemedButton.create(
            leftX, y, thirdW, 20,
            Component.translatable("gui.eldenringcompass.edit_hud"),
            btn -> {
                applyAndPersist();
                this.minecraft.gui.setScreen(new HudEditorScreen(this, core));
            },
            this::activeStyle
        ));

        addRenderableWidget(ThemedButton.create(
            leftX + thirdW + 6, y, thirdW, 20,
            Component.translatable("gui.eldenringcompass.styles"),
            btn -> {
                applyAndPersist();
                this.minecraft.gui.setScreen(new StyleSelectorScreen(this, core));
            },
            this::activeStyle
        ));

        addRenderableWidget(ThemedButton.create(
            leftX + (thirdW + 6) * 2, y, thirdW, 20,
            Component.translatable("gui.eldenringcompass.waypoints"),
            btn -> {
                applyAndPersist();
                this.minecraft.gui.setScreen(new WaypointListScreen(this, core));
            },
            this::activeStyle
        ));

        // Footer
        int footerY = panelY + PANEL_H - 28;
        addRenderableWidget(ThemedButton.create(
            leftX, footerY, 86, 20,
            Component.translatable("gui.eldenringcompass.reset"),
            btn -> {
                draft.resetAll();
                resetAllPending = true;
                init();
            },
            this::activeStyle
        ));

        addRenderableWidget(ThemedButton.create(
            panelX + PANEL_W - PAD_X - 156, footerY, 74, 20,
            Component.translatable("gui.eldenringcompass.cancel"),
            btn -> onClose(),
            this::activeStyle
        ));

        addRenderableWidget(ThemedButton.primary(
            panelX + PANEL_W - PAD_X - 76, footerY, 76, 20,
            Component.translatable("gui.eldenringcompass.save"),
            btn -> {
                applyAndPersist();
                onClose();
            },
            this::activeStyle
        ));
    }

    private void addToggle(int x, int y, int w, String labelKey, BooleanSupplier getter, Consumer<Boolean> setter) {
        addRenderableWidget(ThemedButton.toggle(
            x, y, w, 19,
            Component.translatable(labelKey),
            getter,
            btn -> setter.accept(!getter.getAsBoolean()),
            this::activeStyle
        ));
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
            core.settings().copyGeneralOptionsFrom(draft);
        }
        core.saveSettings();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        CompassStyle style = activeStyle();
        graphics.fill(0, 0, this.width, this.height, ThemeChrome.dimBackdrop(style));

        int panelX = (this.width - PANEL_W) / 2;
        int panelY = Math.max(10, (this.height - PANEL_H) / 2);
        int centerX = this.width / 2;
        int leftX = panelX + PAD_X;
        int innerW = PANEL_W - PAD_X * 2;
        int colW = (innerW - COL_GAP) / 2;
        int rightX = leftX + colW + COL_GAP;

        ThemeChrome.drawPanel(graphics, style, panelX, panelY, PANEL_W, PANEL_H);

        Component subtitle = Component.translatable(
            "screen.eldenringcompass.config_subtitle",
            Component.translatable(style.translationKey())
        );
        ThemeChrome.drawHeader(graphics, this.font, style, this.title, subtitle, centerX, panelY + 11, PANEL_W);

        ThemeChrome.drawSectionHeader(graphics, this.font, style, Component.translatable("section.eldenringcompass.display"), leftX, panelY + 41, innerW);
        ThemeChrome.drawSectionHeader(graphics, this.font, style, Component.translatable("section.eldenringcompass.waypoints_death"), leftX, panelY + 119, innerW);
        ThemeChrome.drawSectionHeader(graphics, this.font, style, Component.translatable("section.eldenringcompass.customization"), leftX, panelY + 176, innerW);

        // Threshold label & unit suffix
        graphics.text(
            this.font,
            Component.translatable("opt.eldenringcompass.height_threshold_short"),
            leftX + 2,
            panelY + 157,
            ThemeChrome.labelColor(style),
            false
        );
        graphics.text(
            this.font,
            Component.translatable("unit.eldenringcompass.blocks"),
            rightX + colW - 39,
            panelY + 157,
            ThemeChrome.mutedTextColor(style),
            false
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

    private static String formatNumber(double value) {
        if (Math.rint(value) == value) {
            return String.valueOf((long) value);
        }
        return String.format("%.1f", value);
    }
}
