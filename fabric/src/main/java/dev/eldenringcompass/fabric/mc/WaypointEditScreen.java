package dev.eldenringcompass.fabric.mc;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.icon.WaypointIcon;
import dev.eldenringcompass.core.style.IconColorMode;
import dev.eldenringcompass.core.style.StyleRegistry;
import dev.eldenringcompass.core.waypoint.Waypoint;
import dev.eldenringcompass.core.waypoint.WaypointPalette;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/**
 * Screen for creating or editing a waypoint (name, coordinates, color, icon placeholder, visibility).
 */
public final class WaypointEditScreen extends Screen {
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

    private Button colorButton;
    private Button visibleButton;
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

    @Override
    protected void init() {
        int centerX = this.width / 2;
        int startY = Math.max(42, this.height / 2 - 86);
        int fieldWidth = 220;
        int leftX = centerX - fieldWidth / 2;

        nameBox = new EditBox(this.font, leftX, startY, fieldWidth, 20, Component.translatable("field.eldenringcompass.name"));
        nameBox.setMaxLength(40);
        nameBox.setValue(draftName);
        nameBox.setResponder(v -> draftName = v);
        addRenderableWidget(nameBox);

        int coordY = startY + 38;
        int thirdW = (fieldWidth - 12) / 3;

        xBox = new EditBox(this.font, leftX, coordY, thirdW, 20, Component.literal("X"));
        xBox.setValue(draftX);
        xBox.setResponder(v -> draftX = v);
        addRenderableWidget(xBox);

        yBox = new EditBox(this.font, leftX + thirdW + 6, coordY, thirdW, 20, Component.literal("Y"));
        yBox.setValue(draftY);
        yBox.setResponder(v -> draftY = v);
        addRenderableWidget(yBox);

        zBox = new EditBox(this.font, leftX + (thirdW + 6) * 2, coordY, thirdW, 20, Component.literal("Z"));
        zBox.setValue(draftZ);
        zBox.setResponder(v -> draftZ = v);
        addRenderableWidget(zBox);

        int rowY = coordY + 30;
        int halfW = (fieldWidth - 6) / 2;

        colorButton = Button.builder(colorButtonLabel(), btn -> {
            selectedColor = WaypointPalette.next(selectedColor).rgb();
            btn.setMessage(colorButtonLabel());
        }).bounds(leftX, rowY, halfW, 20).build();
        addRenderableWidget(colorButton);

        visibleButton = Button.builder(visibleButtonLabel(), btn -> {
            visible = !visible;
            btn.setMessage(visibleButtonLabel());
        }).bounds(leftX + halfW + 6, rowY, halfW, 20).build();
        addRenderableWidget(visibleButton);

        FabricIconManager.ensureLoaded(core);

        // Live icon picker button
        iconButton = Button.builder(
            iconButtonLabel(),
            btn -> this.minecraft.gui.setScreen(new IconPickerScreen(
                this,
                core,
                selectedIconId,
                currentInitial(),
                selectedColor,
                chosen -> {
                    this.selectedIconId = chosen;
                    if (iconButton != null) {
                        iconButton.setMessage(iconButtonLabel());
                    }
                }
            ))
        ).bounds(leftX, rowY + 26, fieldWidth, 20).build();
        addRenderableWidget(iconButton);

        int buttonsY = rowY + 64;
        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.save"),
            btn -> trySave()
        ).bounds(leftX, buttonsY, halfW, 20).build());

        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.cancel"),
            btn -> onClose()
        ).bounds(leftX + halfW + 6, buttonsY, halfW, 20).build());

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
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        int centerX = this.width / 2;
        int startY = Math.max(42, this.height / 2 - 86);
        int leftX = centerX - 110;

        graphics.centeredText(this.font, this.title, centerX, startY - 26, 0xFFEBD9B4);
        graphics.text(this.font, Component.translatable("field.eldenringcompass.name"), leftX, startY - 10, 0xFFD0C4AA, true);
        graphics.text(this.font, Component.literal("X"), leftX, startY + 28, 0xFFD0C4AA, true);
        graphics.text(this.font, Component.literal("Y"), leftX + 75, startY + 28, 0xFFD0C4AA, true);
        graphics.text(this.font, Component.literal("Z"), leftX + 150, startY + 28, 0xFFD0C4AA, true);

        // Live color swatch preview next to the Color button
        int swatchX = leftX - 18;
        int swatchY = startY + 70;
        int activeAccent = StyleRegistry.get(core.settings().styleId).reticleColor();
        int swatchArgb = (selectedColor == WaypointPalette.DEFAULT_STYLE_COLOR)
            ? activeAccent
            : (0xFF000000 | selectedColor);
        graphics.fill(swatchX - 1, swatchY - 1, swatchX + 13, swatchY + 13, 0xFF14110D);
        graphics.fill(swatchX, swatchY, swatchX + 12, swatchY + 12, swatchArgb);

        // Live icon preview next to the Icon picker button
        int iconPreviewX = leftX - 20;
        int iconPreviewY = startY + 96;
        graphics.fill(iconPreviewX - 1, iconPreviewY - 1, iconPreviewX + 17, iconPreviewY + 17, 0xAA14110D);
        IconColorMode mode = StyleRegistry.get(core.settings().styleId).iconColorMode();
        if (!FabricIconManager.drawIcon(graphics, selectedIconId, iconPreviewX, iconPreviewY, 16, 1.0f, mode, selectedColor)) {
            graphics.fill(iconPreviewX + 1, iconPreviewY + 1, iconPreviewX + 15, iconPreviewY + 15, swatchArgb);
            graphics.centeredText(this.font, currentInitial(), iconPreviewX + 8, iconPreviewY + 4, 0xFFFFFFFF);
        }

        if (!errorMessage.isEmpty()) {
            graphics.centeredText(this.font, Component.literal(errorMessage), centerX, startY + 120, 0xFFFF6B6B);
        }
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

    private Component visibleButtonLabel() {
        return Component.translatable(
            visible ? "field.eldenringcompass.visible_on" : "field.eldenringcompass.visible_off"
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
        String source = (nameBox != null && !nameBox.getValue().isBlank()) ? nameBox.getValue().trim() : original.name();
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
