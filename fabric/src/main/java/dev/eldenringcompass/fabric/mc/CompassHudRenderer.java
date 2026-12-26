package dev.eldenringcompass.fabric.mc;

import dev.eldenringcompass.core.compass.CompassLayout;
import dev.eldenringcompass.core.compass.CompassLayoutCalculator;
import dev.eldenringcompass.core.compass.CompassMath;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2fStack;

/**
 * Minecraft 26.2 HUD renderer for the compass bar.
 * Isolates all {@link GuiGraphicsExtractor} and {@link Minecraft} rendering calls.
 */
public final class CompassHudRenderer implements HudElement {
    private static final int DEFAULT_WIDTH = 260;
    private static final int DEFAULT_HEIGHT = 20;
    private static final int DEFAULT_TOP_MARGIN = 8;
    private static final int FADE_SEGMENTS = 16;
    private static final int MIN_VISIBLE_TEXT_ALPHA = 12;

    // Temporary Elden Ring-inspired palette (replaced by pluggable CompassStyle in Stage 4)
    private static final int BG_COLOR = 0x88100E0B;
    private static final int BORDER_COLOR = 0xAA9E824D;
    private static final int MAJOR_TEXT_COLOR = 0xFFEBD9B4;
    private static final int MINOR_TEXT_COLOR = 0xFFB8A98A;
    private static final int MAJOR_TICK_COLOR = 0xFFD4B77A;
    private static final int MEDIUM_TICK_COLOR = 0x99A38F68;
    private static final int MINOR_TICK_COLOR = 0x55857659;
    private static final int RETICLE_COLOR = 0xFFE3C57E;
    private static final int HEADING_COLOR = 0xFFD9C7A3;

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        if (player == null || mc.level == null) {
            return;
        }

        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        double playerYaw = player.getViewYRot(partialTick);

        int barWidth = DEFAULT_WIDTH;
        int barHeight = DEFAULT_HEIGHT;
        int x = (graphics.guiWidth() - barWidth) / 2;
        int y = DEFAULT_TOP_MARGIN;
        int centerX = x + barWidth / 2;

        CompassLayout layout = CompassLayoutCalculator.calculate(
            playerYaw,
            barWidth,
            CompassLayoutCalculator.DEFAULT_FOV_DEGREES,
            CompassLayoutCalculator.DEFAULT_FADE_FRACTION,
            true
        );

        drawFadingBackdrop(graphics, x, y, barWidth, barHeight);
        drawCenterReticle(graphics, centerX, y, barHeight);

        graphics.enableScissor(x, y, x + barWidth, y + barHeight);
        try {
            drawTicks(graphics, layout, centerX, y + barHeight);
            drawCardinals(graphics, mc.font, layout, centerX, y, barHeight);
        } finally {
            graphics.disableScissor();
        }

        drawHeadingDegrees(graphics, mc.font, layout.headingDegrees(), centerX, y + barHeight + 2);
    }

    private void drawFadingBackdrop(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        int fadeWidth = Math.max(1, (int) Math.round(width * CompassLayoutCalculator.DEFAULT_FADE_FRACTION));
        int middleStart = x + fadeWidth;
        int middleEnd = x + width - fadeWidth;

        // Solid center body
        if (middleEnd > middleStart) {
            graphics.fill(middleStart, y, middleEnd, y + height, BG_COLOR);
            graphics.fill(middleStart, y, middleEnd, y + 1, BORDER_COLOR);
            graphics.fill(middleStart, y + height - 1, middleEnd, y + height, BORDER_COLOR);
        }

        // Smooth left and right fade segments
        for (int i = 0; i < FADE_SEGMENTS; i++) {
            int segStartOffset = (i * fadeWidth) / FADE_SEGMENTS;
            int segEndOffset = ((i + 1) * fadeWidth) / FADE_SEGMENTS;
            if (segEndOffset <= segStartOffset) {
                continue;
            }
            float t = (i + 0.5f) / FADE_SEGMENTS;
            float eased = t * t * (3.0f - 2.0f * t);
            int bg = CompassMath.withAlpha(BG_COLOR, eased);
            int border = CompassMath.withAlpha(BORDER_COLOR, eased);

            // Left edge
            int lx0 = x + segStartOffset;
            int lx1 = x + segEndOffset;
            graphics.fill(lx0, y, lx1, y + height, bg);
            graphics.fill(lx0, y, lx1, y + 1, border);
            graphics.fill(lx0, y + height - 1, lx1, y + height, border);

            // Right edge
            int rx0 = x + width - segEndOffset;
            int rx1 = x + width - segStartOffset;
            graphics.fill(rx0, y, rx1, y + height, bg);
            graphics.fill(rx0, y, rx1, y + 1, border);
            graphics.fill(rx0, y + height - 1, rx1, y + height, border);
        }
    }

    private void drawCenterReticle(GuiGraphicsExtractor graphics, int centerX, int y, int height) {
        // Subtle diamond pointer above top border
        graphics.fill(centerX - 1, y - 2, centerX + 2, y - 1, RETICLE_COLOR);
        graphics.fill(centerX, y - 3, centerX + 1, y + 1, RETICLE_COLOR);
        // Thin vertical center tick at bottom border
        graphics.fill(centerX, y + height - 3, centerX + 1, y + height + 1, RETICLE_COLOR);
    }

    private void drawTicks(GuiGraphicsExtractor graphics, CompassLayout layout, int centerX, int bottomY) {
        for (CompassLayout.TickMarker tick : layout.ticks()) {
            int tx = Math.round(centerX + tick.offsetX());
            int tickHeight;
            int baseColor;
            switch (tick.kind()) {
                case MAJOR -> {
                    tickHeight = 5;
                    baseColor = MAJOR_TICK_COLOR;
                }
                case MEDIUM -> {
                    tickHeight = 4;
                    baseColor = MEDIUM_TICK_COLOR;
                }
                case MINOR -> {
                    tickHeight = 2;
                    baseColor = MINOR_TICK_COLOR;
                }
                default -> {
                    continue;
                }
            }
            int color = CompassMath.withAlpha(baseColor, tick.fade());
            if ((color >>> 24) > 0) {
                graphics.fill(tx, bottomY - 1 - tickHeight, tx + 1, bottomY - 1, color);
            }
        }
    }

    private void drawCardinals(GuiGraphicsExtractor graphics, Font font, CompassLayout layout, int centerX, int y, int height) {
        for (CompassLayout.CardinalMarker marker : layout.cardinals()) {
            boolean major = marker.direction().isMajor();
            int baseColor = major ? MAJOR_TEXT_COLOR : MINOR_TEXT_COLOR;
            int color = CompassMath.withAlpha(baseColor, marker.fade());
            if ((color >>> 24) < MIN_VISIBLE_TEXT_ALPHA) {
                // Avoid Minecraft font renderer treating very low alpha as fully opaque
                continue;
            }

            Component label = Component.translatable(marker.direction().translationKey());
            float mx = centerX + marker.offsetX();

            if (major) {
                int drawX = Math.round(mx - font.width(label) * 0.5f);
                int drawY = y + Math.round((height - font.lineHeight) * 0.5f) - 1;
                graphics.text(font, label, drawX, drawY, color, true);
            } else {
                float scale = 0.75f;
                int textW = font.width(label);
                Matrix3x2fStack pose = graphics.pose();
                pose.pushMatrix();
                pose.translate(mx, y + (height - font.lineHeight * scale) * 0.5f - 1.0f);
                pose.scale(scale, scale);
                graphics.text(font, label, Math.round(-textW * 0.5f), 0, color, true);
                pose.popMatrix();
            }
        }
    }

    private void drawHeadingDegrees(GuiGraphicsExtractor graphics, Font font, int headingDegrees, int centerX, int topY) {
        String text = headingDegrees + "°";
        float scale = 0.75f;
        int textW = font.width(text);
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(centerX, topY);
        pose.scale(scale, scale);
        graphics.text(font, text, Math.round(-textW * 0.5f), 0, HEADING_COLOR, true);
        pose.popMatrix();
    }
}
