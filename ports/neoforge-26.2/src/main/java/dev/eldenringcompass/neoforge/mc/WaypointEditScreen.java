package dev.eldenringcompass.neoforge.mc;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.icon.WaypointIcon;
import dev.eldenringcompass.core.style.CompassStyle;
import dev.eldenringcompass.core.style.StyleRegistry;
import dev.eldenringcompass.core.waypoint.Waypoint;
import dev.eldenringcompass.core.waypoint.WaypointPalette;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Theme-adaptive screen for creating or editing a waypoint.
 */
public final class WaypointEditScreen extends Screen {
    private static final int PANEL_W = 286;
    private static final int PANEL_H = 228;
    private static final int PAD_X = 20;

    private final Screen parent;
    private final EldenRingCompassCore core;
    private final Waypoint original;
    private final boolean isNew;

    private EditBox nameBox;
    private EditBox xBox;
    private EditBox yBox;
    private EditBox zBox;
    private String draftName;
    private String draftX;
    private String draftY;
    private String draftZ;
    private int selectedColor;
    private String selectedIconId;
    private boolean visible;
    private String errorMessage = "";

    private Button iconButton;

    public WaypointEditScreen(Screen parent, EldenRingCompassCore core, Waypoint waypoint, boolean isNew) {
        super(Component.translatable(isNew ? "screen.eldenringcompass.wp_new" : "screen.eldenringcompass.wp_edit"));
        this.parent = parent;
        this.core = core;
        this.original = waypoint;
        this.isNew = isNew;
        this.draftName = waypoint.name();
        this.draftX = formatCoord(waypoint.x());
        this.draftY = formatCoord(waypoint.y());
        this.draftZ = formatCoord(waypoint.z());
        this.selectedColor = waypoint.color();
        this.selectedIconId = waypoint.iconId();
        this.visible = waypoint.visible();
    }

    private CompassStyle activeStyle() {
        return StyleRegistry.get(core.settings().styleId);
    }

    @Override
    protected void init() {
        clearWidgets();
        FabricIconManager.ensureLoaded(core);

        int panelX = (this.width - PANEL_W) / 2;
        int panelY = Math.max(10, (this.height - PANEL_H) / 2);
        int fieldW = PANEL_W - PAD_X * 2;
        int leftX = panelX + PAD_X;

        int startY = panelY + 52;
        nameBox = new EditBox(this.font, leftX, startY, fieldW, 19, Component.translatable("field.eldenringcompass.name"));
        nameBox.setMaxLength(40);
        nameBox.setValue(draftName);
        nameBox.setResponder(v -> draftName = v);
        addRenderableWidget(nameBox);

        int coordY = startY + 34;
        int thirdW = (fieldW - 12) / 3;
        xBox = new EditBox(this.font, leftX, coordY, thirdW, 19, Component.literal("X"));
        xBox.setValue(draftX);
        xBox.setResponder(v -> draftX = v);
        addRenderableWidget(xBox);

        yBox = new EditBox(this.font, leftX + thirdW + 6, coordY, thirdW, 19, Component.literal("Y"));
        yBox.setValue(draftY);
        yBox.setResponder(v -> draftY = v);
        addRenderableWidget(yBox);

        zBox = new EditBox(this.font, leftX + (thirdW + 6) * 2, coordY, thirdW, 19, Component.literal("Z"));
        zBox.setValue(draftZ);
        zBox.setResponder(v -> draftZ = v);
        addRenderableWidget(zBox);

        int rowY = coordY + 28;
        int colorBtnW = fieldW - 22;
        addRenderableWidget(ThemedButton.create(
            leftX + 22, rowY, colorBtnW, 20,
            colorButtonLabel(),
            btn -> {
                selectedColor = WaypointPalette.next(selectedColor).rgb();
                btn.setMessage(colorButtonLabel());
            },
            this::activeStyle
        ));

        int iconRowY = rowY + 26;
        iconButton = ThemedButton.create(
            leftX + 22, iconRowY, colorBtnW, 20,
            iconButtonLabel(),
            btn -> this.minecraft.gui.setScreen(new IconPickerScreen(
                this, core, selectedIconId, currentInitial(), selectedColor,
                chosen -> {
                    this.selectedIconId = chosen;
                    if (iconButton != null) {
                        iconButton.setMessage(iconButtonLabel());
                    }
                }
            )),
            this::activeStyle
        );
        addRenderableWidget(iconButton);

        int visRowY = iconRowY + 26;
        addRenderableWidget(ThemedButton.toggle(
            leftX, visRowY, fieldW, 19,
            Component.translatable("field.eldenringcompass.visible_label"),
            () -> visible,
            btn -> visible = !visible,
            this::activeStyle
        ));

        int footerY = panelY + PANEL_H - 28;
        int halfW = (fieldW - 8) / 2;
        addRenderableWidget(ThemedButton.create(
            leftX, footerY, halfW, 20,
            Component.translatable("gui.eldenringcompass.cancel"),
            btn -> onClose(),
            this::activeStyle
        ));

        addRenderableWidget(ThemedButton.primary(
            leftX + halfW + 8, footerY, halfW, 20,
            Component.translatable("gui.eldenringcompass.save"),
            btn -> trySave(),
            this::activeStyle
        ));

        setInitialFocus(nameBox);
    }

    private void trySave() {
        double x, y, z;
        try {
            x = Double.parseDouble(xBox.getValue().trim().replace(',', '.'));
            y = Double.parseDouble(yBox.getValue().trim().replace(',', '.'));
            z = Double.parseDouble(zBox.getValue().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            errorMessage = Component.translatable("error.eldenringcompass.invalid_coords").getString();
            return;
        }
        String name = nameBox.getValue().trim();
        if (name.isEmpty()) {
            errorMessage = Component.translatable("error.eldenringcompass.empty_name").getString();
            return;
        }

        Waypoint result = original.updated(name, x, y, z, selectedColor, selectedIconId, visible);
        if (isNew) {
            core.waypoints().add(result);
        } else {
            core.waypoints().update(result);
        }
        onClose();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        CompassStyle style = activeStyle();
        graphics.fill(0, 0, this.width, this.height, ThemeChrome.dimBackdrop(style));

        int panelX = (this.width - PANEL_W) / 2;
        int panelY = Math.max(10, (this.height - PANEL_H) / 2);
        int centerX = this.width / 2;
        int leftX = panelX + PAD_X;
        int startY = panelY + 52;
        int fieldW = PANEL_W - PAD_X * 2;
        int thirdW = (fieldW - 12) / 3;

        ThemeChrome.drawPanel(graphics, style, panelX, panelY, PANEL_W, PANEL_H);
        ThemeChrome.drawHeader(graphics, this.font, style, this.title, null, centerX, panelY + 12, PANEL_W);

        graphics.text(this.font, Component.translatable("field.eldenringcompass.name"), leftX, startY - 10, ThemeChrome.mutedTextColor(style), false);
        graphics.text(this.font, Component.literal("X"), leftX, startY + 24, ThemeChrome.mutedTextColor(style), false);
        graphics.text(this.font, Component.literal("Y"), leftX + thirdW + 6, startY + 24, ThemeChrome.mutedTextColor(style), false);
        graphics.text(this.font, Component.literal("Z"), leftX + (thirdW + 6) * 2, startY + 24, ThemeChrome.mutedTextColor(style), false);

        // Live color swatch box
        int swatchY = startY + 64;
        int swatchArgb = (selectedColor == WaypointPalette.DEFAULT_STYLE_COLOR)
            ? style.reticleColor()
            : (0xFF000000 | selectedColor);
        graphics.fill(leftX, swatchY, leftX + 18, swatchY + 16, swatchArgb);
        graphics.outline(leftX, swatchY, 18, 16, ThemeChrome.borderColor(style, false));

        // Live icon preview box
        int iconPreviewY = startY + 89;
        graphics.fill(leftX, iconPreviewY, leftX + 18, iconPreviewY + 18, ThemeChrome.surfaceFill(style, false));
        graphics.outline(leftX, iconPreviewY, 18, 18, ThemeChrome.borderColor(style, false));
        if (!FabricIconManager.drawIcon(graphics, selectedIconId, leftX + 1, iconPreviewY + 1, 16, 1.0f, style.iconColorMode(), selectedColor)) {
            ThemeChrome.drawInitialBadge(graphics, this.font, style, currentInitial(), leftX + 2, iconPreviewY + 2, 14, swatchArgb, 1.0f);
        }

        if (!errorMessage.isEmpty()) {
            graphics.centeredText(this.font, Component.literal(errorMessage), centerX, panelY + PANEL_H - 42, ThemeChrome.errorColor());
        }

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

    private Component colorButtonLabel() {
        WaypointPalette.ColorOption option = WaypointPalette.byRgb(selectedColor);
        return Component.translatable(
            "field.eldenringcompass.color_value",
            Component.translatable(option.translationKey())
        );
    }

    private Component iconButtonLabel() {
        if (selectedIconId == null || selectedIconId.isBlank()) {
            return Component.translatable(
                "field.eldenringcompass.icon_value",
                Component.translatable("field.eldenringcompass.icon_initial")
            );
        }
        String key = "icon.eldenringcompass." + selectedIconId;
        Component label = Component.translatable(key);
        if (label.getString().equals(key)) {
            String pretty = core.icons().find(selectedIconId)
                .map(WaypointIcon::displayName)
                .orElse(selectedIconId);
            label = Component.literal(pretty);
        }
        return Component.translatable("field.eldenringcompass.icon_value", label);
    }

    private String currentInitial() {
        String source = (nameBox != null && !nameBox.getValue().isBlank()) ? nameBox.getValue().trim() : draftName.trim();
        if (source.isEmpty()) {
            return "?";
        }
        int cp = source.codePointAt(0);
        return new String(Character.toChars(Character.toUpperCase(cp)));
    }

    private static String formatCoord(double value) {
        if (Math.rint(value) == value) {
            return String.valueOf((long) value);
        }
        return String.format("%.1f", value);
    }
}
