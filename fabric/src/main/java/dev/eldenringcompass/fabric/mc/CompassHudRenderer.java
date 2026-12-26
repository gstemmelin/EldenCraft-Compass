package dev.eldenringcompass.fabric.mc;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.compass.CompassLayout;
import dev.eldenringcompass.core.compass.CompassLayoutCalculator;
import dev.eldenringcompass.core.compass.CompassMath;
import dev.eldenringcompass.core.config.CompassSettings;
import dev.eldenringcompass.core.waypoint.ElevationDirection;
import dev.eldenringcompass.core.waypoint.WaypointProjection;
import dev.eldenringcompass.fabric.EldenRingCompassClient;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix3x2fStack;
import java.util.List;

/**
 * Minecraft 26.2 HUD renderer for the compass bar, degree ticks, waypoint markers,
 * elevation arrows, and focused waypoint label.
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
    private static final int ARROW_COLOR = 0xFFEBD9B4;
    private static final int WAYPOINT_LABEL_COLOR = 0xFFF3E6C8;
    private static final int BADGE_OUTLINE_DARK = 0xDD14110D;

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        EldenRingCompassCore core = EldenRingCompassClient.core();
        if (player == null || mc.level == null || core == null) {
            return;
        }

        CompassSettings settings = core.settings();
        if (!settings.showCompass) {
            return;
        }

        FabricWorldContext.get().worldKey().ifPresent(key -> core.waypoints().syncWorld(key));
        String dimension = mc.level.dimension().identifier().toString();

        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        double playerYaw = player.getViewYRot(partialTick);
        Vec3 pos = player.getPosition(partialTick);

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
            settings.showTicks
        );

        List<WaypointProjection> projections = core.waypoints().projectVisible(
            dimension,
            pos.x,
            pos.y,
            pos.z,
            playerYaw,
            barWidth,
            CompassLayoutCalculator.DEFAULT_FOV_DEGREES,
            CompassLayoutCalculator.DEFAULT_FADE_FRACTION,
            settings.elevationThreshold,
            settings.focusAngleDegrees
        );

        drawFadingBackdrop(graphics, x, y, barWidth, barHeight);
        drawCenterReticle(graphics, centerX, y, barHeight);

        graphics.enableScissor(x, y - 6, x + barWidth, y + barHeight + 6);
        try {
            drawTicks(graphics, layout, centerX, y + barHeight);
            drawCardinals(graphics, mc.font, layout, centerX, y, barHeight);
            drawWaypoints(graphics, mc.font, projections, centerX, y, barHeight, settings.showArrows);
        } finally {
            graphics.disableScissor();
        }

        int labelY = y + barHeight + 3;
        if (settings.showHeadingDegrees) {
            drawHeadingDegrees(graphics, mc.font, layout.headingDegrees(), centerX, labelY);
            labelY += 9;
        }

        drawFocusedWaypointLabel(graphics, mc.font, projections, centerX, labelY, settings);
    }

    private void drawFadingBackdrop(GuiGraphicsExtractor graphics, int x, int y, int width, int height) {
        int fadeWidth = Math.max(1, (int) Math.round(width * CompassLayoutCalculator.DEFAULT_FADE_FRACTION));
        int middleStart = x + fadeWidth;
        int middleEnd = x + width - fadeWidth;

        if (middleEnd > middleStart) {
            graphics.fill(middleStart, y, middleEnd, y + height, BG_COLOR);
            graphics.fill(middleStart, y, middleEnd, y + 1, BORDER_COLOR);
            graphics.fill(middleStart, y + height - 1, middleEnd, y + height, BORDER_COLOR);
        }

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

            int lx0 = x + segStartOffset;
            int lx1 = x + segEndOffset;
            graphics.fill(lx0, y, lx1, y + height, bg);
            graphics.fill(lx0, y, lx1, y + 1, border);
            graphics.fill(lx0, y + height - 1, lx1, y + height, border);

            int rx0 = x + width - segEndOffset;
            int rx1 = x + width - segStartOffset;
            graphics.fill(rx0, y, rx1, y + height, bg);
            graphics.fill(rx0, y, rx1, y + 1, border);
            graphics.fill(rx0, y + height - 1, rx1, y + height, border);
        }
    }

    private void drawCenterReticle(GuiGraphicsExtractor graphics, int centerX, int y, int height) {
        graphics.fill(centerX - 1, y - 2, centerX + 2, y - 1, RETICLE_COLOR);
        graphics.fill(centerX, y - 3, centerX + 1, y + 1, RETICLE_COLOR);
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

    private void drawWaypoints(
        GuiGraphicsExtractor graphics,
        Font font,
        List<WaypointProjection> projections,
        int centerX,
        int y,
        int height,
        boolean showArrows
    ) {
        int barCenterY = y + height / 2;
        for (WaypointProjection proj : projections) {
            float fade = proj.fade();
            int badgeColor = CompassMath.withAlpha(proj.waypoint().argbColor(), fade);
            int outlineColor = CompassMath.withAlpha(BADGE_OUTLINE_DARK, fade);
            int letterColor = CompassMath.withAlpha(0xFFFFFFFF, fade);
            if ((badgeColor >>> 24) < MIN_VISIBLE_TEXT_ALPHA) {
                continue;
            }

            int wx = Math.round(centerX + proj.offsetX());
            int half = proj.focused() ? 6 : 5;
            int top = barCenterY - half;
            int bottom = barCenterY + half;

            // Crisp dark backing + colored badge + highlight inner rim
            graphics.fill(wx - half - 1, top - 1, wx + half + 1, bottom + 1, outlineColor);
            graphics.fill(wx - half, top, wx + half, bottom, badgeColor);
            if (proj.focused()) {
                int rim = CompassMath.withAlpha(0xFFFFFFFF, fade * 0.85f);
                graphics.outline(wx - half - 1, top - 1, (half + 1) * 2, (half + 1) * 2, rim);
            }

            // Fallback initial letter (replaced by custom PNG icons in Stage 6)
            String initial = proj.waypoint().initial();
            float scale = proj.focused() ? 0.8f : 0.7f;
            int textW = font.width(initial);
            Matrix3x2fStack pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(wx, barCenterY - font.lineHeight * scale * 0.5f + 0.5f);
            pose.scale(scale, scale);
            graphics.text(font, initial, Math.round(-textW * 0.5f), 0, letterColor, true);
            pose.popMatrix();

            // Elevation arrow when height difference exceeds threshold
            if (showArrows && proj.elevation() != ElevationDirection.NONE) {
                int arrowColor = CompassMath.withAlpha(ARROW_COLOR, fade);
                if (proj.elevation() == ElevationDirection.UP) {
                    drawArrowUp(graphics, wx, top - 5, arrowColor);
                } else {
                    drawArrowDown(graphics, wx, bottom + 2, arrowColor);
                }
            }
        }
    }

    private void drawArrowUp(GuiGraphicsExtractor graphics, int cx, int topY, int color) {
        graphics.fill(cx, topY, cx + 1, topY + 1, color);
        graphics.fill(cx - 1, topY + 1, cx + 2, topY + 2, color);
        graphics.fill(cx - 2, topY + 2, cx + 3, topY + 3, color);
    }

    private void drawArrowDown(GuiGraphicsExtractor graphics, int cx, int topY, int color) {
        graphics.fill(cx - 2, topY, cx + 3, topY + 1, color);
        graphics.fill(cx - 1, topY + 1, cx + 2, topY + 2, color);
        graphics.fill(cx, topY + 2, cx + 1, topY + 3, color);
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

    private void drawFocusedWaypointLabel(
        GuiGraphicsExtractor graphics,
        Font font,
        List<WaypointProjection> projections,
        int centerX,
        int topY,
        CompassSettings settings
    ) {
        if (!settings.showNames && !settings.showDistances) {
            return;
        }
        WaypointProjection focused = null;
        for (WaypointProjection proj : projections) {
            if (proj.focused()) {
                focused = proj;
                break;
            }
        }
        if (focused == null) {
            return;
        }

        StringBuilder sb = new StringBuilder();
        if (settings.showNames) {
            sb.append(focused.waypoint().name());
        }
        if (settings.showDistances) {
            if (!sb.isEmpty()) {
                sb.append(" · ");
            }
            sb.append(Math.round(focused.horizontalDistance())).append("m");
        }

        String text = sb.toString();
        float scale = 0.8f;
        int textW = font.width(text);
        int textColor = CompassMath.withAlpha(WAYPOINT_LABEL_COLOR, Math.max(0.5f, focused.fade()));
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(centerX, topY);
        pose.scale(scale, scale);
        graphics.text(font, text, Math.round(-textW * 0.5f), 0, textColor, true);
        pose.popMatrix();
    }
}
