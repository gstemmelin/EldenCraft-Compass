package dev.eldenringcompass.fabric.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.icon.WaypointIcon;
import dev.eldenringcompass.core.style.IconColorMode;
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
 * Visual grid picker displaying the default "Initial" option plus every
 * automatically discovered waypoint PNG icon.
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

    @Override
    protected void init() {
        clearWidgets();
        FabricIconManager.ensureLoaded(core);

        int totalItems = 1 + core.icons().all().size();
        int maxPage = Math.max(0, (totalItems - 1) / PAGE_SIZE);
        if (page > maxPage) {
            page = maxPage;
        }

        int centerX = this.width / 2;
        int gridW = COLS * CELL_SIZE + (COLS - 1) * CELL_GAP;
        int gridH = ROWS * CELL_SIZE + (ROWS - 1) * CELL_GAP;
        int footerY = Math.min(this.height - 32, this.height / 2 + gridH / 2 + 22);

        if (maxPage > 0) {
            Button prev = Button.builder(Component.literal("<"), btn -> {
                if (page > 0) {
                    page--;
                    init();
                }
            }).bounds(centerX - gridW / 2, footerY - 26, 24, 20).build();
            prev.active = page > 0;
            addRenderableWidget(prev);

            Button next = Button.builder(Component.literal(">"), btn -> {
                if (page < maxPage) {
                    page++;
                    init();
                }
            }).bounds(centerX + gridW / 2 - 24, footerY - 26, 24, 20).build();
            next.active = page < maxPage;
            addRenderableWidget(next);
        }

        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.reload_icons"),
            btn -> {
                FabricIconManager.reload(core);
                init();
            }
        ).bounds(centerX - 104, footerY, 100, 20).build());

        addRenderableWidget(Button.builder(
            Component.translatable("gui.eldenringcompass.cancel"),
            btn -> onClose()
        ).bounds(centerX + 4, footerY, 100, 20).build());
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        List<WaypointIcon> icons = core.icons().all();
        int totalItems = 1 + icons.size();
        int gridW = COLS * CELL_SIZE + (COLS - 1) * CELL_GAP;
        int gridH = ROWS * CELL_SIZE + (ROWS - 1) * CELL_GAP;
        int startX = this.width / 2 - gridW / 2;
        int startY = Math.max(42, this.height / 2 - gridH / 2 - 8);

        graphics.centeredText(this.font, this.title, this.width / 2, startY - 24, 0xFFEBD9B4);

        int firstIdx = page * PAGE_SIZE;
        int lastIdx = Math.min(totalItems, firstIdx + PAGE_SIZE);
        String hoveredCaption = null;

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

            int bg = hovered ? 0xCC2A2319 : 0xAA12100C;
            int border = selected ? 0xFFE3C57E : (hovered ? 0xFFBDA472 : 0x666E5E42);
            graphics.fill(cx, cy, cx + CELL_SIZE, cy + CELL_SIZE, bg);
            graphics.outline(cx, cy, CELL_SIZE, CELL_SIZE, border);

            if (isInitial) {
                int bx = cx + CELL_SIZE / 2 - 10;
                int by = cy + CELL_SIZE / 2 - 10;
                int badgeRgb = (fallbackColor == WaypointPalette.DEFAULT_STYLE_COLOR)
                    ? StyleRegistry.get(core.settings().styleId).reticleColor()
                    : (0xFF000000 | fallbackColor);
                graphics.fill(bx - 1, by - 1, bx + 21, by + 21, 0xCC14110D);
                graphics.fill(bx, by, bx + 20, by + 20, badgeRgb);
                graphics.centeredText(this.font, fallbackInitial, cx + CELL_SIZE / 2, by + 6, 0xFFFFFFFF);
                if (hovered) {
                    hoveredCaption = Component.translatable("field.eldenringcompass.icon_initial").getString();
                }
            } else {
                IconColorMode mode = StyleRegistry.get(core.settings().styleId).iconColorMode();
                FabricIconManager.drawIcon(graphics, icon.id(), cx + 10, cy + 10, 24, 1.0f, mode, fallbackColor);
                if (hovered) {
                    hoveredCaption = iconDisplayLabel(icon);
                }
            }
        }

        if (hoveredCaption != null) {
            graphics.centeredText(this.font, hoveredCaption, this.width / 2, startY + gridH + 6, 0xFFEBD9B4);
        }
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
            int startX = this.width / 2 - gridW / 2;
            int startY = Math.max(42, this.height / 2 - gridH / 2 - 8);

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
