package dev.eldenringcompass.mc1201;

import dev.eldenringcompass.core.compass.CompassMath;
import dev.eldenringcompass.core.style.CompassStyle;
import dev.eldenringcompass.core.style.OrnamentMode;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/**
 * Custom button widget styled dynamically from the active {@link CompassStyle}.
 * Supports primary (accent), standard, and live ON/OFF toggle indicator modes.
 */
public final class ThemedButton extends Button {
    private final Supplier<CompassStyle> styleSupplier;
    private final boolean primary;
    private final BooleanSupplier toggleState;

    private ThemedButton(
        int x,
        int y,
        int width,
        int height,
        Component message,
        OnPress onPress,
        Supplier<CompassStyle> styleSupplier,
        boolean primary,
        BooleanSupplier toggleState
    ) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION);
        this.styleSupplier = styleSupplier;
        this.primary = primary;
        this.toggleState = toggleState;
    }

    public static ThemedButton create(
        int x, int y, int width, int height,
        Component message,
        OnPress onPress,
        Supplier<CompassStyle> styleSupplier
    ) {
        return new ThemedButton(x, y, width, height, message, onPress, styleSupplier, false, null);
    }

    public static ThemedButton primary(
        int x, int y, int width, int height,
        Component message,
        OnPress onPress,
        Supplier<CompassStyle> styleSupplier
    ) {
        return new ThemedButton(x, y, width, height, message, onPress, styleSupplier, true, null);
    }

    public static ThemedButton toggle(
        int x, int y, int width, int height,
        Component label,
        BooleanSupplier stateSupplier,
        OnPress onPress,
        Supplier<CompassStyle> styleSupplier
    ) {
        return new ThemedButton(x, y, width, height, label, onPress, styleSupplier, false, stateSupplier);
    }

    @Override
    protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        CompassStyle style = styleSupplier.get();
        int x = getX();
        int y = getY();
        int w = getWidth();
        int h = getHeight();
        boolean activeState = isActive();
        boolean hovered = activeState && isHoveredOrFocused();

        int bg;
        int border;
        int textColor;

        if (!activeState) {
            bg = CompassMath.withAlpha(ThemeChrome.surfaceFill(style, false), 0.55f);
            border = CompassMath.withAlpha(ThemeChrome.borderColor(style, false), 0.45f);
            textColor = CompassMath.withAlpha(ThemeChrome.mutedTextColor(style), 0.6f);
        } else if (primary) {
            bg = ThemeChrome.accentSurfaceFill(style, hovered);
            border = hovered ? (0xFF000000 | (style.reticleColor() & 0x00FFFFFF)) : ThemeChrome.borderColor(style, true);
            textColor = style.majorTextColor();
        } else {
            bg = ThemeChrome.surfaceFill(style, hovered);
            border = ThemeChrome.borderColor(style, hovered);
            textColor = hovered ? 0xFFFFFFFF : style.majorTextColor();
        }

        graphics.fill(x, y, x + w, y + h, bg);

        switch (style.ornamentMode()) {
            case VANILLA -> {
                graphics.renderOutline(x, y, w, h, hovered ? 0xFFFFFFFF : 0xFF1A1A1A);
                graphics.fill(x + 1, y + 1, x + w - 1, y + 2, hovered ? 0xAAFFFFFF : 0x66B0B0B0);
                graphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, 0x66101010);
            }
            case ORNATE -> {
                graphics.renderOutline(x, y, w, h, border);
                if (hovered || primary) {
                    graphics.fill(x + 1, y + 1, x + w - 1, y + 2, CompassMath.withAlpha(style.reticleColor(), 0.35f));
                }
            }
            case MINIMAL -> {
                graphics.renderOutline(x, y, w, h, border);
                if (hovered || primary) {
                    graphics.fill(x + 1, y + h - 2, x + w - 1, y + h - 1, CompassMath.withAlpha(style.reticleColor(), hovered ? 0.85f : 0.45f));
                }
            }
        }

        Font font = Minecraft.getInstance().font;
        if (toggleState != null) {
            boolean on = toggleState.getAsBoolean();
            // Left-aligned label
            int textY = y + (h - font.lineHeight) / 2 + 1;
            graphics.drawString(font, getMessage(), x + 7, textY, textColor, true);

            // Right-side pill switch indicator
            int pillW = 20;
            int pillH = 10;
            int pillX = x + w - pillW - 6;
            int pillY = y + (h - pillH) / 2;
            int pillBg = on
                ? CompassMath.withAlpha(style.reticleColor(), 0.35f)
                : 0x66101216;
            int pillBorder = on
                ? (0xFF000000 | (style.reticleColor() & 0x00FFFFFF))
                : CompassMath.withAlpha(ThemeChrome.mutedTextColor(style), 0.55f);
            graphics.fill(pillX, pillY, pillX + pillW, pillY + pillH, pillBg);
            graphics.renderOutline(pillX, pillY, pillW, pillH, pillBorder);

            int knobSize = 6;
            int knobX = on ? (pillX + pillW - knobSize - 2) : (pillX + 2);
            int knobY = pillY + 2;
            int knobColor = on
                ? (0xFF000000 | (style.reticleColor() & 0x00FFFFFF))
                : CompassMath.withAlpha(ThemeChrome.mutedTextColor(style), 0.85f);
            graphics.fill(knobX, knobY, knobX + knobSize, knobY + knobSize, knobColor);
        } else {
            int textW = font.width(getMessage());
            int textX = x + (w - textW) / 2;
            int textY = y + (h - font.lineHeight) / 2 + 1;
            graphics.drawString(font, getMessage(), textX, textY, textColor, true);
        }
    }
}
