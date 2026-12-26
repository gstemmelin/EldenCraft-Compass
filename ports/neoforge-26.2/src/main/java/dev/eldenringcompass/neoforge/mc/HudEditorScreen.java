package dev.eldenringcompass.neoforge.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.config.CompassSettings;
import dev.eldenringcompass.core.config.HudRect;
import dev.eldenringcompass.core.style.CompassStyle;
import dev.eldenringcompass.core.style.StyleRegistry;
import dev.eldenringcompass.core.waypoint.ElevationDirection;
import dev.eldenringcompass.core.waypoint.Waypoint;
import dev.eldenringcompass.core.waypoint.WaypointPalette;
import dev.eldenringcompass.core.waypoint.WaypointProjection;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import java.util.List;
import java.util.Locale;

/**
 * Interactive HUD layout editor using Minecraft's own screen input events (no direct GLFW).
 * Supports dragging to move, 8 edge/corner handles to resize, mouse wheel to scale,
 * manual numeric inputs (X, Y, W, H, Scale, Opacity), anchor cycling, Save, Cancel, and Reset.
 */
public final class HudEditorScreen extends Screen {
    private enum DragMode {
        NONE, MOVE, N, S, E, W, NE, NW, SE, SW
    }

    private static final int HANDLE_HALF = 4;
    private static final int HANDLE_HIT_RADIUS = 7;

    private final Screen parent;
    private final EldenRingCompassCore core;
    private final CompassSettings draft;

    private DragMode dragMode = DragMode.NONE;
    private double dragStartMouseX;
    private double dragStartMouseY;
    private HudRect dragStartRect;
    private int dragStartWidth;
    private int dragStartHeight;

    private EditBox xBox;
    private EditBox yBox;
    private EditBox widthBox;
    private EditBox heightBox;
    private EditBox scaleBox;
    private EditBox opacityBox;
    private Button anchorButton;
    private boolean updatingFields = false;

    public HudEditorScreen(Screen parent, EldenRingCompassCore core) {
        super(Component.translatable("screen.eldenringcompass.editor_title"));
        this.parent = parent;
        this.core = core;
        this.draft = core.settings().copy();
    }

    private CompassStyle activeStyle() {
        return StyleRegistry.get(draft.styleId);
    }

    @Override
    protected void init() {
        clearWidgets();
        int centerX = this.width / 2;
        int panelY = this.height - 76;

        int boxW = 54;
        int gap = 6;
        int rowWidth = boxW * 6 + gap * 5;
        int startX = centerX - rowWidth / 2;

        xBox = createNumericField(startX, panelY, boxW, "X", this::applyNumericFields);
        yBox = createNumericField(startX + (boxW + gap), panelY, boxW, "Y", this::applyNumericFields);
        widthBox = createNumericField(startX + (boxW + gap) * 2, panelY, boxW, "W", this::applyNumericFields);
        heightBox = createNumericField(startX + (boxW + gap) * 3, panelY, boxW, "H", this::applyNumericFields);
        scaleBox = createNumericField(startX + (boxW + gap) * 4, panelY, boxW, "Scale", this::applyNumericFields);
        opacityBox = createNumericField(startX + (boxW + gap) * 5, panelY, boxW, "Opacity", this::applyNumericFields);

        int btnY = panelY + 26;
        anchorButton = ThemedButton.create(
            centerX - 180, btnY, 130, 20,
            anchorLabel(),
            btn -> {
                HudRect before = draft.resolveRect(this.width, this.height);
                draft.anchor = draft.anchor.next();
                draft.setScreenPosition(this.width, this.height, before.x(), before.y());
                btn.setMessage(anchorLabel());
                syncFieldsFromDraft();
            },
            this::activeStyle
        );
        addRenderableWidget(anchorButton);

        addRenderableWidget(ThemedButton.create(
            centerX - 44, btnY, 72, 20,
            Component.translatable("gui.eldenringcompass.reset"),
            btn -> {
                draft.resetHudLayout();
                anchorButton.setMessage(anchorLabel());
                syncFieldsFromDraft();
            },
            this::activeStyle
        ));

        addRenderableWidget(ThemedButton.create(
            centerX + 34, btnY, 70, 20,
            Component.translatable("gui.eldenringcompass.cancel"),
            btn -> onClose(),
            this::activeStyle
        ));

        addRenderableWidget(ThemedButton.primary(
            centerX + 110, btnY, 70, 20,
            Component.translatable("gui.eldenringcompass.save"),
            btn -> {
                applyNumericFields();
                core.settings().copyLayoutFrom(draft);
                core.saveSettings();
                onClose();
            },
            this::activeStyle
        ));

        syncFieldsFromDraft();
    }

    private EditBox createNumericField(int x, int y, int w, String label, Runnable onChange) {
        EditBox box = new EditBox(this.font, x, y, w, 18, Component.literal(label));
        box.setMaxLength(8);
        box.setResponder(s -> {
            if (!updatingFields) {
                onChange.run();
            }
        });
        addRenderableWidget(box);
        return box;
    }

    private void syncFieldsFromDraft() {
        updatingFields = true;
        try {
            xBox.setValue(String.valueOf(draft.offsetX));
            yBox.setValue(String.valueOf(draft.offsetY));
            widthBox.setValue(String.valueOf(draft.width));
            heightBox.setValue(String.valueOf(draft.height));
            scaleBox.setValue(String.format(Locale.ROOT, "%.2f", draft.scale));
            opacityBox.setValue(String.valueOf(Math.round(draft.opacity * 100.0f)));
        } finally {
            updatingFields = false;
        }
    }

    private void applyNumericFields() {
        Integer x = tryParseInt(xBox.getValue());
        Integer y = tryParseInt(yBox.getValue());
        Integer w = tryParseInt(widthBox.getValue());
        Integer h = tryParseInt(heightBox.getValue());
        Float sc = tryParseFloat(scaleBox.getValue());
        Integer op = tryParseInt(opacityBox.getValue());

        if (x != null) draft.offsetX = x;
        if (y != null) draft.offsetY = y;
        if (w != null) draft.width = w;
        if (h != null) draft.height = h;
        if (sc != null) draft.scale = sc;
        if (op != null) draft.opacity = op / 100.0f;
        draft.sanitize();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        CompassStyle style = activeStyle();
        int guideColor = (0x33000000) | (style.reticleColor() & 0x00FFFFFF);

        // Subtle viewport center crosshairs to make manual alignment easy
        int cx = this.width / 2;
        int cy = this.height / 2;
        graphics.fill(cx, 0, cx + 1, this.height, guideColor);
        graphics.fill(0, cy, this.width, cy + 1, guideColor);

        HudRect rect = draft.resolveRect(this.width, this.height);

        double previewYaw = 180.0;
        FabricIconManager.ensureLoaded(core);
        List<WaypointProjection> sample = List.of(
            new WaypointProjection(
                Waypoint.create(
                    Component.translatable("preview.eldenringcompass.sample_grace").getString(),
                    0, 80, -100, "minecraft:overworld", WaypointPalette.DEFAULT_STYLE_COLOR, "grace", true
                ),
                0.0f, 1.0f, 100.0, 0.0, ElevationDirection.UP, true
            )
        );

        CompassHudRenderer.renderBarScaled(
            graphics, this.font, style,
            rect.x(), rect.y(),
            draft.width, draft.height, draft.scale,
            previewYaw, sample, draft, draft.opacity
        );

        // Selection frame & 8 resize handles
        graphics.outline(rect.x() - 1, rect.y() - 1, rect.width() + 2, rect.height() + 2, style.reticleColor());
        drawHandles(graphics, style, rect);

        // Bottom control bar backdrop
        int panelY = this.height - 96;
        ThemeChrome.drawPanel(graphics, style, cx - 196, panelY, 392, 82);

        super.extractRenderState(graphics, mouseX, mouseY, partialTick);

        // Field labels
        int boxW = 54;
        int gap = 6;
        int startX = cx - (boxW * 6 + gap * 5) / 2;
        int labelY = this.height - 87;
        int lblColor = ThemeChrome.mutedTextColor(style);
        graphics.text(this.font, Component.literal("X"), startX, labelY, lblColor, false);
        graphics.text(this.font, Component.literal("Y"), startX + (boxW + gap), labelY, lblColor, false);
        graphics.text(this.font, Component.translatable("editor.eldenringcompass.width"), startX + (boxW + gap) * 2, labelY, lblColor, false);
        graphics.text(this.font, Component.translatable("editor.eldenringcompass.height"), startX + (boxW + gap) * 3, labelY, lblColor, false);
        graphics.text(this.font, Component.translatable("editor.eldenringcompass.scale"), startX + (boxW + gap) * 4, labelY, lblColor, false);
        graphics.text(this.font, Component.translatable("editor.eldenringcompass.opacity"), startX + (boxW + gap) * 5, labelY, lblColor, false);

        graphics.centeredText(
            this.font,
            Component.translatable("screen.eldenringcompass.editor_hint"),
            cx,
            this.height - 108,
            ThemeChrome.labelColor(style)
        );
    }

    private void drawHandles(GuiGraphicsExtractor graphics, CompassStyle style, HudRect r) {
        int mx = (r.x() + r.right()) / 2;
        int my = (r.y() + r.bottom()) / 2;
        drawHandle(graphics, style, r.x(), r.y());
        drawHandle(graphics, style, mx, r.y());
        drawHandle(graphics, style, r.right(), r.y());
        drawHandle(graphics, style, r.x(), my);
        drawHandle(graphics, style, r.right(), my);
        drawHandle(graphics, style, r.x(), r.bottom());
        drawHandle(graphics, style, mx, r.bottom());
        drawHandle(graphics, style, r.right(), r.bottom());
    }

    private void drawHandle(GuiGraphicsExtractor graphics, CompassStyle style, int hx, int hy) {
        graphics.fill(hx - HANDLE_HALF, hy - HANDLE_HALF, hx + HANDLE_HALF, hy + HANDLE_HALF, style.badgeOutlineColor());
        graphics.fill(hx - HANDLE_HALF + 1, hy - HANDLE_HALF + 1, hx + HANDLE_HALF - 1, hy + HANDLE_HALF - 1, style.reticleColor());
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            HudRect rect = draft.resolveRect(this.width, this.height);
            DragMode hit = hitTest(rect, event.x(), event.y());
            if (hit != DragMode.NONE) {
                dragMode = hit;
                dragStartMouseX = event.x();
                dragStartMouseY = event.y();
                dragStartRect = rect;
                dragStartWidth = draft.width;
                dragStartHeight = draft.height;
                return true;
            }
        }
        return false;
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (dragMode == DragMode.NONE || dragStartRect == null) {
            return super.mouseDragged(event, dragX, dragY);
        }

        double dx = event.x() - dragStartMouseX;
        double dy = event.y() - dragStartMouseY;
        double invScale = 1.0 / Math.max(0.1f, draft.scale);

        switch (dragMode) {
            case MOVE -> {
                int newX = (int) Math.round(dragStartRect.x() + dx);
                int newY = (int) Math.round(dragStartRect.y() + dy);
                draft.setScreenPosition(this.width, this.height, newX, newY);
            }
            case E -> {
                draft.width = clampWidth(dragStartWidth + (int) Math.round(dx * invScale));
                draft.setScreenPosition(this.width, this.height, dragStartRect.x(), dragStartRect.y());
            }
            case W -> {
                int nextW = clampWidth(dragStartWidth - (int) Math.round(dx * invScale));
                int newRight = dragStartRect.right();
                draft.width = nextW;
                draft.setScreenPosition(this.width, this.height, newRight - draft.scaledWidth(), dragStartRect.y());
            }
            case S -> {
                draft.height = clampHeight(dragStartHeight + (int) Math.round(dy * invScale));
                draft.setScreenPosition(this.width, this.height, dragStartRect.x(), dragStartRect.y());
            }
            case N -> {
                int nextH = clampHeight(dragStartHeight - (int) Math.round(dy * invScale));
                int newBottom = dragStartRect.bottom();
                draft.height = nextH;
                draft.setScreenPosition(this.width, this.height, dragStartRect.x(), newBottom - draft.scaledHeight());
            }
            case SE -> {
                draft.width = clampWidth(dragStartWidth + (int) Math.round(dx * invScale));
                draft.height = clampHeight(dragStartHeight + (int) Math.round(dy * invScale));
                draft.setScreenPosition(this.width, this.height, dragStartRect.x(), dragStartRect.y());
            }
            case SW -> {
                int nextW = clampWidth(dragStartWidth - (int) Math.round(dx * invScale));
                int newRight = dragStartRect.right();
                draft.width = nextW;
                draft.height = clampHeight(dragStartHeight + (int) Math.round(dy * invScale));
                draft.setScreenPosition(this.width, this.height, newRight - draft.scaledWidth(), dragStartRect.y());
            }
            case NE -> {
                int nextH = clampHeight(dragStartHeight - (int) Math.round(dy * invScale));
                int newBottom = dragStartRect.bottom();
                draft.width = clampWidth(dragStartWidth + (int) Math.round(dx * invScale));
                draft.height = nextH;
                draft.setScreenPosition(this.width, this.height, dragStartRect.x(), newBottom - draft.scaledHeight());
            }
            case NW -> {
                int nextW = clampWidth(dragStartWidth - (int) Math.round(dx * invScale));
                int nextH = clampHeight(dragStartHeight - (int) Math.round(dy * invScale));
                int newRight = dragStartRect.right();
                int newBottom = dragStartRect.bottom();
                draft.width = nextW;
                draft.height = nextH;
                draft.setScreenPosition(this.width, this.height, newRight - draft.scaledWidth(), newBottom - draft.scaledHeight());
            }
            default -> {}
        }

        draft.sanitize();
        syncFieldsFromDraft();
        return true;
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (dragMode != DragMode.NONE) {
            dragMode = DragMode.NONE;
            dragStartRect = null;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (scrollY != 0.0) {
            float delta = scrollY > 0 ? 0.05f : -0.05f;
            draft.scale = Math.max(CompassSettings.MIN_SCALE, Math.min(CompassSettings.MAX_SCALE, draft.scale + delta));
            draft.sanitize();
            syncFieldsFromDraft();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private DragMode hitTest(HudRect r, double mx, double my) {
        int midX = (r.x() + r.right()) / 2;
        int midY = (r.y() + r.bottom()) / 2;
        if (near(mx, my, r.x(), r.y())) return DragMode.NW;
        if (near(mx, my, r.right(), r.y())) return DragMode.NE;
        if (near(mx, my, r.x(), r.bottom())) return DragMode.SW;
        if (near(mx, my, r.right(), r.bottom())) return DragMode.SE;
        if (near(mx, my, midX, r.y())) return DragMode.N;
        if (near(mx, my, midX, r.bottom())) return DragMode.S;
        if (near(mx, my, r.x(), midY)) return DragMode.W;
        if (near(mx, my, r.right(), midY)) return DragMode.E;
        if (r.contains(mx, my)) return DragMode.MOVE;
        return DragMode.NONE;
    }

    private static boolean near(double mx, double my, int hx, int hy) {
        return Math.abs(mx - hx) <= HANDLE_HIT_RADIUS && Math.abs(my - hy) <= HANDLE_HIT_RADIUS;
    }

    private static int clampWidth(int w) {
        return Math.max(CompassSettings.MIN_WIDTH, Math.min(CompassSettings.MAX_WIDTH, w));
    }

    private static int clampHeight(int h) {
        return Math.max(CompassSettings.MIN_HEIGHT, Math.min(CompassSettings.MAX_HEIGHT, h));
    }

    private static Integer tryParseInt(String raw) {
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private static Float tryParseFloat(String raw) {
        try {
            return Float.parseFloat(raw.trim().replace(',', '.'));
        } catch (NumberFormatException ignored) {
            return null;
        }
    }

    private Component anchorLabel() {
        return Component.translatable(
            "editor.eldenringcompass.anchor_value",
            Component.translatable(draft.anchor.translationKey())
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
