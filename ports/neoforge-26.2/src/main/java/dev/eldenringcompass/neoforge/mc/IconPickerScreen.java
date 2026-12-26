package dev.eldenringcompass.neoforge.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.compass.CompassMath;
import dev.eldenringcompass.core.icon.IconSource;
import dev.eldenringcompass.core.icon.WaypointIcon;
import dev.eldenringcompass.core.style.CompassStyle;
import dev.eldenringcompass.core.style.StyleRegistry;
import dev.eldenringcompass.core.waypoint.WaypointPalette;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.function.Consumer;

/**
 * Theme-adaptive visual grid picker displaying the high-contrast "Initial" option
 * plus every automatically discovered waypoint PNG icon.
 */
public final class IconPickerScreen extends Screen {
    private static final int COLS = 6;
    private static final int ROWS = 3;
    private static final int PAGE_SIZE = COLS * ROWS;
    private static final int CELL_SIZE = 44;
    private static final int CELL_GAP = 6;

    private final Screen parent;
    private final EldenRingCompassCore core;
    private final String currentIconId;
    private final String fallbackInitial;
    private final int fallbackColor;
    private final Consumer<String> onSelect;

    private int page = 0;

    public IconPickerScreen(
        Screen parent,
        EldenRingCompassCore core,
        String currentIconId,
        String fallbackInitial,
        int fallbackColor,
        Consumer<String> onSelect
    ) {
        super(Component.translatable("screen.eldenringcompass.icon_picker_title"));
        this.parent = parent;
        this.core = core;
        this.currentIconId = currentIconId == null ? "" : currentIconId;
        this.fallbackInitial = fallbackInitial;
        this.fallbackColor = fallbackColor;
        this.onSelect = onSelect;
    }

    private CompassStyle activeStyle() {
        return StyleRegistry.get(core.settings().styleId);
    }

    @Override
    protected void init() {
        clearWidgets();
        FabricIconManager.ensureLoaded(core);

        int totalItems = 1 + core.icons().all().size();
        int maxPage = Math.max(0, (totalItems - 1) / PAGE_SIZE);
        if (page > maxPage) {
            page = maxPage;
        }

        int gridW = COLS * CELL_SIZE + (COLS - 1) * CELL_GAP;
        int gridH = ROWS * CELL_SIZE + (ROWS - 1) * CELL_GAP;
        int panelH = gridH + 104;
        int panelY = Math.max(10, (this.height - panelH) / 2);
        int centerX = this.width / 2;
        int footerY = panelY + panelH - 28;

        if (maxPage > 0) {
            Button prev = ThemedButton.create(
                centerX - gridW / 2, footerY, 24, 20,
                Component.literal("<"),
                btn -> {
                    if (page > 0) {
                        page--;
                        init();
                    }
                },
                this::activeStyle
            );
            prev.active = page > 0;
            addRenderableWidget(prev);

            Button next = ThemedButton.create(
                centerX + gridW / 2 - 24, footerY, 24, 20,
                Component.literal(">"),
                btn -> {
                    if (page < maxPage) {
                        page++;
                        init();
                    }
                },
                this::activeStyle
            );
            next.active = page < maxPage;
            addRenderableWidget(next);
        }

        addRenderableWidget(ThemedButton.create(
            centerX - 88, footerY, 84, 20,
            Component.translatable("gui.eldenringcompass.reload_icons"),
            btn -> {
                FabricIconManager.reload(core);
                init();
            },
            this::activeStyle
        ));

        addRenderableWidget(ThemedButton.create(
            centerX + 4, footerY, 84, 20,
            Component.translatable("gui.eldenringcompass.cancel"),
            btn -> onClose(),
            this::activeStyle
        ));
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        CompassStyle style = activeStyle();
        graphics.fill(0, 0, this.width, this.height, ThemeChrome.dimBackdrop(style));

        List<WaypointIcon> icons = core.icons().all();
        int totalItems = 1 + icons.size();
        int gridW = COLS * CELL_SIZE + (COLS - 1) * CELL_GAP;
        int gridH = ROWS * CELL_SIZE + (ROWS - 1) * CELL_GAP;
        int panelW = gridW + 32;
        int panelH = gridH + 104;
        int panelX = (this.width - panelW) / 2;
        int panelY = Math.max(10, (this.height - panelH) / 2);
        int startX = panelX + 16;
        int startY = panelY + 42;
        int centerX = this.width / 2;

        ThemeChrome.drawPanel(graphics, style, panelX, panelY, panelW, panelH);

        Component subtitle = Component.translatable("screen.eldenringcompass.icon_picker_subtitle", icons.size());
        ThemeChrome.drawHeader(graphics, this.font, style, this.title, subtitle, centerX, panelY + 11, panelW);

        int firstIdx = page * PAGE_SIZE;
        int lastIdx = Math.min(totalItems, firstIdx + PAGE_SIZE);
        String caption = currentCaption(icons);

        for (int idx = firstIdx; idx < lastIdx; idx++) {
            int local = idx - firstIdx;
            int col = local % COLS;
            int row = local / COLS;
            int cx = startX + col * (CELL_SIZE + CELL_GAP);
            int cy = startY + row * (CELL_SIZE + CELL_GAP);

            boolean isInitial = (idx == 0);
            WaypointIcon icon = isInitial ? null : icons.get(idx - 1);
            String id = isInitial ? "" : icon.id();
            boolean selected = id.equals(currentIconId);
            boolean hovered = mouseX >= cx && mouseX <= cx + CELL_SIZE && mouseY >= cy && mouseY <= cy + CELL_SIZE;

            int bg = selected
                ? ThemeChrome.accentSurfaceFill(style, hovered)
                : ThemeChrome.surfaceFill(style, hovered);
            int border = selected
                ? ThemeChrome.borderColor(style, true)
                : (hovered ? CompassMath.blendRgb(ThemeChrome.borderColor(style, false), style.reticleColor(), 0.55f) : ThemeChrome.borderColor(style, false));

            graphics.fill(cx, cy, cx + CELL_SIZE, cy + CELL_SIZE, bg);
            graphics.outline(cx, cy, CELL_SIZE, CELL_SIZE, border);

            if (isInitial) {
                int badgeRgb = (fallbackColor == WaypointPalette.DEFAULT_STYLE_COLOR)
                    ? style.reticleColor()
                    : (0xFF000000 | fallbackColor);
                ThemeChrome.drawInitialBadge(
                    graphics, this.font, style, fallbackInitial,
                    cx + CELL_SIZE / 2 - 10, cy + CELL_SIZE / 2 - 10, 20, badgeRgb, 1.0f
                );
                if (hovered) {
                    caption = Component.translatable("field.eldenringcompass.icon_initial").getString();
                }
            } else {
                FabricIconManager.drawIcon(graphics, icon.id(), cx + 10, cy + 10, 24, 1.0f, style.iconColorMode(), fallbackColor);
                if (hovered) {
                    String label = iconDisplayLabel(icon);
                    caption = icon.source() == IconSource.EXTERNAL ? label + " *" : label;
                }
            }
        }

        // Consistent caption bar below grid
        int captionY = startY + gridH + 10;
        graphics.centeredText(this.font, caption, centerX, captionY, ThemeChrome.labelColor(style));

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);
    }

    private String currentCaption(List<WaypointIcon> icons) {
        if (currentIconId.isEmpty()) {
            return Component.translatable("field.eldenringcompass.icon_initial").getString();
        }
        return icons.stream()
            .filter(i -> i.id().equals(currentIconId))
            .findFirst()
            .map(IconPickerScreen::iconDisplayLabel)
            .orElse(currentIconId);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            List<WaypointIcon> icons = core.icons().all();
            int totalItems = 1 + icons.size();
            int gridW = COLS * CELL_SIZE + (COLS - 1) * CELL_GAP;
            int gridH = ROWS * CELL_SIZE + (ROWS - 1) * CELL_GAP;
            int panelH = gridH + 104;
            int panelY = Math.max(10, (this.height - panelH) / 2);
            int startX = this.width / 2 - gridW / 2;
            int startY = panelY + 42;

            int firstIdx = page * PAGE_SIZE;
            int lastIdx = Math.min(totalItems, firstIdx + PAGE_SIZE);
            for (int idx = firstIdx; idx < lastIdx; idx++) {
                int local = idx - firstIdx;
                int col = local % COLS;
                int row = local / COLS;
                int cx = startX + col * (CELL_SIZE + CELL_GAP);
                int cy = startY + row * (CELL_SIZE + CELL_GAP);
                if (event.x() >= cx && event.x() <= cx + CELL_SIZE && event.y() >= cy && event.y() <= cy + CELL_SIZE) {
                    String chosen = (idx == 0) ? "" : icons.get(idx - 1).id();
                    onSelect.accept(chosen);
                    onClose();
                    return true;
                }
            }
        }
        return false;
    }

    private static String iconDisplayLabel(WaypointIcon icon) {
        Component translated = Component.translatable(icon.translationKey());
        String str = translated.getString();
        return str.equals(icon.translationKey()) ? icon.displayName() : str;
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
