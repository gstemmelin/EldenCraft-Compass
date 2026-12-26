package dev.eldenringcompass.neoforge.mc;

import dev.eldenringcompass.core.compass.CompassMath;
import dev.eldenringcompass.core.style.CompassStyle;
import dev.eldenringcompass.core.style.OrnamentMode;
import dev.eldenringcompass.core.style.StyleRegistry;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;

/**
 * Shared theme-aware UI drawing helpers so every screen, panel, card, badge, and divider
 * automatically adapts to the active {@link CompassStyle} (Gris, Dorado, Oscuro, or custom).
 */
public final class ThemeChrome {
    private ThemeChrome() {}

    public static CompassStyle style(String styleId) {
        return StyleRegistry.get(styleId);
    }

    public static int panelFill(CompassStyle style) {
        return switch (style.ornamentMode()) {
            case VANILLA -> 0xE62E2E2E;
            case ORNATE -> 0xEB100D09;
            case MINIMAL -> 0xE608090C;
        };
    }

    public static int surfaceFill(CompassStyle style, boolean hovered) {
        return switch (style.ornamentMode()) {
            case VANILLA -> hovered ? 0xE0555555 : 0xCC3C3C3C;
            case ORNATE -> hovered ? 0xE02A2216 : 0xCC18130D;
            case MINIMAL -> hovered ? 0xE01A1D24 : 0xCC0F1116;
        };
    }

    public static int accentSurfaceFill(CompassStyle style, boolean hovered) {
        int base = surfaceFill(style, hovered);
        return CompassMath.blendRgb(base, style.reticleColor(), hovered ? 0.28f : 0.18f);
    }

    public static int borderColor(CompassStyle style, boolean highlighted) {
        if (highlighted) {
            return 0xFF000000 | (style.reticleColor() & 0x00FFFFFF);
        }
        return switch (style.ornamentMode()) {
            case VANILLA -> 0xFF7D7D7D;
            case ORNATE -> 0xCC9E824D;
            case MINIMAL -> 0xFF2D313A;
        };
    }

    public static int titleColor(CompassStyle style) {
        return style.majorTextColor();
    }

    public static int mutedTextColor(CompassStyle style) {
        return style.minorTextColor();
    }

    public static int labelColor(CompassStyle style) {
        return CompassMath.blendRgb(style.majorTextColor(), style.minorTextColor(), 0.25f);
    }

    public static int dividerColor(CompassStyle style) {
        return switch (style.ornamentMode()) {
            case VANILLA -> 0x88707070;
            case ORNATE -> 0x999E824D;
            case MINIMAL -> 0x88353944;
        };
    }

    public static int dimBackdrop(CompassStyle style) {
        return switch (style.ornamentMode()) {
            case VANILLA -> 0x88101010;
            case ORNATE -> 0x990A0806;
            case MINIMAL -> 0xA8050608;
        };
    }

    public static int errorColor() {
        return 0xFFFF6B6B;
    }

    /**
     * Draws a polished modal panel styled after the active {@link CompassStyle}.
     */
    public static void drawPanel(GuiGraphicsExtractor graphics, CompassStyle style, int x, int y, int w, int h) {
        // Soft outer shadow
        graphics.fill(x - 2, y - 2, x + w + 2, y + h + 2, 0x55000000);
        // Main translucent fill
        graphics.fill(x, y, x + w, y + h, panelFill(style));

        switch (style.ornamentMode()) {
            case VANILLA -> {
                // Classic Minecraft light-top/left, dark-bottom/right bevel
                graphics.outline(x, y, w, h, 0xFF141414);
                graphics.fill(x + 1, y + 1, x + w - 1, y + 2, 0xFF9A9A9A);
                graphics.fill(x + 1, y + 1, x + 2, y + h - 1, 0xFF7D7D7D);
                graphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0xFF1C1C1C);
                graphics.fill(x + w - 2, y + 1, x + w - 1, y + h - 1, 0xFF242424);
            }
            case ORNATE -> {
                // Fine Elden Ring double antique-gold hairline with corner diamond pips
                int outer = borderColor(style, false);
                int inner = CompassMath.withAlpha(style.borderAccentColor(), 0.45f);
                int pip = style.reticleColor();
                graphics.outline(x, y, w, h, outer);
                graphics.outline(x + 2, y + 2, w - 4, h - 4, inner);
                drawCornerPip(graphics, x, y, pip);
                drawCornerPip(graphics, x + w - 2, y, pip);
                drawCornerPip(graphics, x, y + h - 2, pip);
                drawCornerPip(graphics, x + w - 2, y + h - 2, pip);
            }
            case MINIMAL -> {
                // Clean sleek hairline border with crisp top accent line
                graphics.outline(x, y, w, h, borderColor(style, false));
                graphics.fill(x + 1, y + 1, x + w - 1, y + 2, CompassMath.withAlpha(style.reticleColor(), 0.28f));
            }
        }
    }

    private static void drawCornerPip(GuiGraphicsExtractor graphics, int px, int py, int color) {
        graphics.fill(px, py, px + 2, py + 2, color);
    }

    /**
     * Draws a centered header title with a delicate divider beneath it.
     */
    public static void drawHeader(
        GuiGraphicsExtractor graphics,
        Font font,
        CompassStyle style,
        Component title,
        Component subtitle,
        int centerX,
        int topY,
        int panelWidth
    ) {
        graphics.centeredText(font, title, centerX, topY, titleColor(style));
        int divY = topY + 13;
        if (subtitle != null) {
            graphics.centeredText(font, subtitle, centerX, topY + 12, mutedTextColor(style));
            divY = topY + 24;
        }
        int halfLine = Math.max(20, panelWidth / 2 - 14);
        int div = dividerColor(style);
        graphics.fill(centerX - halfLine, divY, centerX + halfLine, divY + 1, div);
        if (style.ornamentMode() == OrnamentMode.ORNATE) {
            graphics.fill(centerX - 2, divY - 1, centerX + 2, divY + 2, style.reticleColor());
        } else if (style.ornamentMode() == OrnamentMode.MINIMAL) {
            graphics.fill(centerX - 18, divY, centerX + 18, divY + 1, CompassMath.withAlpha(style.reticleColor(), 0.7f));
        }
    }

    /**
     * Draws a left-aligned section label with a thin horizontal rule extending to the right.
     */
    public static void drawSectionHeader(
        GuiGraphicsExtractor graphics,
        Font font,
        CompassStyle style,
        Component label,
        int x,
        int y,
        int width
    ) {
        int color = style.ornamentMode() == OrnamentMode.ORNATE ? style.reticleColor() : mutedTextColor(style);
        graphics.text(font, label, x, y, color, false);
        int lineX = x + font.width(label) + 6;
        if (lineX < x + width) {
            graphics.fill(lineX, y + 4, x + width, y + 5, CompassMath.withAlpha(dividerColor(style), 0.65f));
        }
    }

    /**
     * Draws a high-contrast square badge with the waypoint initial.
     * Automatically selects dark ink on bright backgrounds so letters are always crisp and legible.
     */
    public static void drawInitialBadge(
        GuiGraphicsExtractor graphics,
        Font font,
        CompassStyle style,
        String initial,
        int x,
        int y,
        int size,
        int bgArgb,
        float alpha
    ) {
        int fill = CompassMath.withAlpha(bgArgb, alpha);
        int outline = CompassMath.withAlpha(style.badgeOutlineColor(), alpha);
        int ink = CompassMath.withAlpha(CompassMath.contrastTextColor(bgArgb), alpha);
        boolean darkInk = (ink & 0x00FFFFFF) == 0x0014161A;

        graphics.fill(x - 1, y - 1, x + size + 1, y + size + 1, outline);
        graphics.fill(x, y, x + size, y + size, fill);
        int tx = x + Math.round((size - font.width(initial)) * 0.5f);
        int ty = y + Math.round((size - font.lineHeight) * 0.5f) + 1;
        graphics.text(font, initial, tx, ty, ink, !darkInk);
    }
}
