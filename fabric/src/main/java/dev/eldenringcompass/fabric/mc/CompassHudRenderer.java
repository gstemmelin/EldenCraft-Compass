package dev.eldenringcompass.fabric.mc;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.compass.CompassLayout;
import dev.eldenringcompass.core.compass.CompassLayoutCalculator;
import dev.eldenringcompass.core.compass.CompassMath;
import dev.eldenringcompass.core.config.CompassSettings;
import dev.eldenringcompass.core.config.HudRect;
import dev.eldenringcompass.core.style.CompassStyle;
import dev.eldenringcompass.core.style.OrnamentMode;
import dev.eldenringcompass.core.style.StyleRegistry;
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
 * Minecraft 26.2 HUD renderer for the compass bar, styled by {@link CompassStyle}.
 * Isolates all {@link GuiGraphicsExtractor} and {@link Minecraft} rendering calls.
 */
public final class CompassHudRenderer implements HudElement {
    public static final int DEFAULT_WIDTH = 260;
    public static final int DEFAULT_HEIGHT = 20;
    public static final int DEFAULT_TOP_MARGIN = 8;
    private static final int FADE_SEGMENTS = 16;
    private static final int MIN_VISIBLE_TEXT_ALPHA = 12;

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
        // Avoid double-drawing while the interactive HUD editor renders its live draft bar
        if (mc.gui.screen() instanceof HudEditorScreen) {
            return;
        }

        FabricIconManager.ensureLoaded(core);
        FabricWorldContext.get().worldKey().ifPresent(key -> core.waypoints().syncWorld(key));
        String dimension = mc.level.dimension().identifier().toString();

        float partialTick = deltaTracker.getGameTimeDeltaPartialTick(true);
        double playerYaw = player.getViewYRot(partialTick);
        Vec3 pos = player.getPosition(partialTick);

        HudRect rect = settings.resolveRect(graphics.guiWidth(), graphics.guiHeight());

        List<WaypointProjection> projections = core.waypoints().projectVisible(
            dimension,
            pos.x,
            pos.y,
            pos.z,
            playerYaw,
            settings.width,
            CompassLayoutCalculator.DEFAULT_FOV_DEGREES,
            CompassLayoutCalculator.DEFAULT_FADE_FRACTION,
            settings.elevationThreshold,
            settings.focusAngleDegrees
        );

        CompassStyle style = StyleRegistry.get(settings.styleId);
        renderBarScaled(
            graphics,
            mc.font,
            style,
            rect.x(),
            rect.y(),
            settings.width,
            settings.height,
            settings.scale,
            playerYaw,
            projections,
            settings,
            settings.opacity
        );
    }

    /**
     * Renders the compass bar scaled around its top-left screen position {@code (screenX, screenY)}.
     */
    public static void renderBarScaled(
        GuiGraphicsExtractor graphics,
        Font font,
        CompassStyle style,
        int screenX,
        int screenY,
        int width,
        int height,
        float scale,
        double playerYaw,
        List<WaypointProjection> projections,
        CompassSettings settings,
        float opacity
    ) {
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(screenX, screenY);
        pose.scale(scale, scale);
        try {
            renderBar(graphics, font, style, 0, 0, width, height, playerYaw, projections, settings, opacity);
        } finally {
            pose.popMatrix();
        }
    }

    /**
     * Reusable compass bar renderer shared between the live HUD, Style Selector preview,
     * and the Stage 5 HUD editor.
     */
    public static void renderBar(
        GuiGraphicsExtractor graphics,
        Font font,
        CompassStyle style,
        int x,
        int y,
        int width,
        int height,
        double playerYaw,
        List<WaypointProjection> projections,
        CompassSettings settings,
        float opacity
    ) {
        float safeOpacity = Math.max(0.0f, Math.min(1.0f, opacity));
        if (safeOpacity <= 0.01f) {
            return;
        }
        int centerX = x + width / 2;

        CompassLayout layout = CompassLayoutCalculator.calculate(
            playerYaw,
            width,
            CompassLayoutCalculator.DEFAULT_FOV_DEGREES,
            CompassLayoutCalculator.DEFAULT_FADE_FRACTION,
            settings.showTicks
        );

        drawFadingBackdrop(graphics, style, x, y, width, height, safeOpacity);
        drawCenterReticle(graphics, style, centerX, y, height, safeOpacity);

        graphics.enableScissor(x, y - 6, x + width, y + height + 6);
        try {
            drawTicks(graphics, style, layout, centerX, y + height, safeOpacity);
            drawCardinals(graphics, font, style, layout, centerX, y, height, safeOpacity);
            drawWaypoints(graphics, font, style, projections, centerX, y, height, settings.showArrows, safeOpacity);
        } finally {
            graphics.disableScissor();
        }

        int labelY = y + height + 3;
        if (settings.showHeadingDegrees) {
            drawHeadingDegrees(graphics, font, style, layout.headingDegrees(), centerX, labelY, safeOpacity);
            labelY += 9;
        }

        drawFocusedWaypointLabel(graphics, font, style, projections, centerX, labelY, settings, safeOpacity);
    }

    private static void drawFadingBackdrop(
        GuiGraphicsExtractor graphics,
        CompassStyle style,
        int x,
        int y,
        int width,
        int height,
        float opacity
    ) {
        int fadeWidth = Math.max(1, (int) Math.round(width * CompassLayoutCalculator.DEFAULT_FADE_FRACTION));
        int middleStart = x + fadeWidth;
        int middleEnd = x + width - fadeWidth;

        if (middleEnd > middleStart) {
            drawBackdropSegment(graphics, style, middleStart, middleEnd, y, height, opacity);
        }

        for (int i = 0; i < FADE_SEGMENTS; i++) {
            int segStartOffset = (i * fadeWidth) / FADE_SEGMENTS;
            int segEndOffset = ((i + 1) * fadeWidth) / FADE_SEGMENTS;
            if (segEndOffset <= segStartOffset) {
                continue;
            }
            float t = (i + 0.5f) / FADE_SEGMENTS;
            float eased = t * t * (3.0f - 2.0f * t) * opacity;

            // Left edge
            drawBackdropSegment(graphics, style, x + segStartOffset, x + segEndOffset, y, height, eased);
            // Right edge
            drawBackdropSegment(graphics, style, x + width - segEndOffset, x + width - segStartOffset, y, height, eased);
        }

        // Subtle ornate filigree caps on the Dorado (Elden Ring) style
        if (style.ornamentMode() == OrnamentMode.ORNATE) {
            int accent = CompassMath.withAlpha(style.borderAccentColor(), opacity * 0.85f);
            int center = x + width / 2;
            // Delicate inner horizontal highlight bar
            int innerSpan = Math.max(12, width / 3);
            graphics.fill(center - innerSpan, y + 2, center + innerSpan, y + 3, CompassMath.withAlpha(style.borderAccentColor(), opacity * 0.25f));
            // Small flanking diamond pips next to the center reticle
            graphics.fill(center - 16, y - 1, center - 15, y, accent);
            graphics.fill(center + 15, y - 1, center + 16, y, accent);
            graphics.fill(center - 24, y - 1, center - 22, y, CompassMath.withAlpha(style.borderAccentColor(), opacity * 0.45f));
            graphics.fill(center + 22, y - 1, center + 24, y, CompassMath.withAlpha(style.borderAccentColor(), opacity * 0.45f));
        }
    }

    private static void drawBackdropSegment(
        GuiGraphicsExtractor graphics,
        CompassStyle style,
        int x0,
        int x1,
        int y,
        int height,
        float alphaFactor
    ) {
        int bg = CompassMath.withAlpha(style.backgroundColor(), alphaFactor);
        int topBorder = CompassMath.withAlpha(style.borderColor(), alphaFactor);
        int highlight = CompassMath.withAlpha(style.backgroundHighlightColor(), alphaFactor);

        graphics.fill(x0, y, x1, y + height, bg);

        switch (style.ornamentMode()) {
            case VANILLA -> {
                // Classic Minecraft light-top / dark-bottom beveled panel
                int bottomShadow = CompassMath.withAlpha(style.borderAccentColor(), alphaFactor);
                graphics.fill(x0, y, x1, y + 1, topBorder);
                graphics.fill(x0, y + 1, x1, y + 2, highlight);
                graphics.fill(x0, y + height - 1, x1, y + height, bottomShadow);
            }
            case ORNATE -> {
                // Fine gold hairline borders with faint inner top sheen
                graphics.fill(x0, y, x1, y + 1, topBorder);
                graphics.fill(x0, y + height - 1, x1, y + height, topBorder);
                if ((highlight >>> 24) > 0) {
                    graphics.fill(x0, y + 1, x1, y + 2, highlight);
                }
            }
            case MINIMAL -> {
                // Sleek ultra-subtle bottom hairline only
                graphics.fill(x0, y + height - 1, x1, y + height, topBorder);
            }
        }
    }

    private static void drawCenterReticle(
        GuiGraphicsExtractor graphics,
        CompassStyle style,
        int centerX,
        int y,
        int height,
        float opacity
    ) {
        int color = CompassMath.withAlpha(style.reticleColor(), opacity);
        switch (style.ornamentMode()) {
            case VANILLA -> {
                graphics.fill(centerX - 1, y - 2, centerX + 2, y, color);
                graphics.fill(centerX, y, centerX + 1, y + 2, color);
                graphics.fill(centerX, y + height - 2, centerX + 1, y + height + 1, color);
            }
            case ORNATE -> {
                // Small Elden Ring diamond needle above + crisp bottom pip
                int accent = CompassMath.withAlpha(style.borderAccentColor(), opacity);
                graphics.fill(centerX, y - 4, centerX + 1, y - 3, accent);
                graphics.fill(centerX - 1, y - 3, centerX + 2, y - 2, color);
                graphics.fill(centerX - 2, y - 2, centerX + 3, y - 1, accent);
                graphics.fill(centerX - 1, y - 1, centerX + 2, y, color);
                graphics.fill(centerX, y, centerX + 1, y + 2, color);
                graphics.fill(centerX, y + height - 3, centerX + 1, y + height + 1, color);
            }
            case MINIMAL -> {
                // Clean 1px center notch
                graphics.fill(centerX, y - 2, centerX + 1, y + 1, color);
                graphics.fill(centerX, y + height - 2, centerX + 1, y + height + 1, color);
            }
        }
    }

    private static void drawTicks(
        GuiGraphicsExtractor graphics,
        CompassStyle style,
        CompassLayout layout,
        int centerX,
        int bottomY,
        float opacity
    ) {
        for (CompassLayout.TickMarker tick : layout.ticks()) {
            int tx = Math.round(centerX + tick.offsetX());
            int tickHeight;
            int baseColor;
            switch (tick.kind()) {
                case MAJOR -> {
                    tickHeight = 5;
                    baseColor = style.majorTickColor();
                }
                case MEDIUM -> {
                    tickHeight = 4;
                    baseColor = style.mediumTickColor();
                }
                case MINOR -> {
                    tickHeight = 2;
                    baseColor = style.minorTickColor();
                }
                default -> {
                    continue;
                }
            }
            int color = CompassMath.withAlpha(baseColor, tick.fade() * opacity);
            if ((color >>> 24) > 0) {
                graphics.fill(tx, bottomY - 1 - tickHeight, tx + 1, bottomY - 1, color);
            }
        }
    }

    private static void drawCardinals(
        GuiGraphicsExtractor graphics,
        Font font,
        CompassStyle style,
        CompassLayout layout,
        int centerX,
        int y,
        int height,
        float opacity
    ) {
        for (CompassLayout.CardinalMarker marker : layout.cardinals()) {
            boolean major = marker.direction().isMajor();
            int baseColor = major ? style.majorTextColor() : style.minorTextColor();
            int color = CompassMath.withAlpha(baseColor, marker.fade() * opacity);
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

    private static void drawWaypoints(
        GuiGraphicsExtractor graphics,
        Font font,
        CompassStyle style,
        List<WaypointProjection> projections,
        int centerX,
        int y,
        int height,
        boolean showArrows,
        float opacity
    ) {
        int barCenterY = y + height / 2;
        for (WaypointProjection proj : projections) {
            float fade = proj.fade() * opacity;
            int badgeColor = CompassMath.withAlpha(proj.waypoint().resolveBadgeArgb(style.reticleColor()), fade);
            int outlineColor = CompassMath.withAlpha(style.badgeOutlineColor(), fade);
            int letterColor = CompassMath.withAlpha(0xFFFFFFFF, fade);
            if ((badgeColor >>> 24) < MIN_VISIBLE_TEXT_ALPHA) {
                continue;
            }

            int wx = Math.round(centerX + proj.offsetX());
            String iconId = proj.waypoint().iconId();
            boolean drewIcon = false;
            int half = proj.focused() ? 6 : 5;
            int top = barCenterY - half;
            int bottom = barCenterY + half;

            if (iconId != null && !iconId.isBlank() && FabricIconManager.hasTexture(iconId)) {
                int iconSize = proj.focused() ? 14 : 12;
                int halfIcon = iconSize / 2;
                top = barCenterY - halfIcon;
                bottom = barCenterY + halfIcon;
                if (proj.focused()) {
                    int halo = CompassMath.withAlpha(style.reticleColor(), fade * 0.45f);
                    graphics.fill(wx - halfIcon - 1, top - 1, wx + halfIcon + 1, bottom + 1, CompassMath.withAlpha(style.badgeOutlineColor(), fade * 0.65f));
                    graphics.outline(wx - halfIcon - 1, top - 1, iconSize + 2, iconSize + 2, halo);
                }
                drewIcon = FabricIconManager.drawIcon(
                    graphics, iconId, wx - halfIcon, top, iconSize, fade,
                    style.iconColorMode(), proj.waypoint().color()
                );
            }

            if (!drewIcon) {
                graphics.fill(wx - half - 1, top - 1, wx + half + 1, bottom + 1, outlineColor);
                graphics.fill(wx - half, top, wx + half, bottom, badgeColor);
                if (proj.focused()) {
                    int rim = CompassMath.withAlpha(style.reticleColor(), fade * 0.9f);
                    graphics.outline(wx - half - 1, top - 1, (half + 1) * 2, (half + 1) * 2, rim);
                }

                String initial = proj.waypoint().initial();
                float scale = proj.focused() ? 0.8f : 0.7f;
                int textW = font.width(initial);
                Matrix3x2fStack pose = graphics.pose();
                pose.pushMatrix();
                pose.translate(wx, barCenterY - font.lineHeight * scale * 0.5f + 0.5f);
                pose.scale(scale, scale);
                graphics.text(font, initial, Math.round(-textW * 0.5f), 0, letterColor, true);
                pose.popMatrix();
            }

            if (showArrows && proj.elevation() != ElevationDirection.NONE) {
                int arrowColor = CompassMath.withAlpha(style.arrowColor(), fade);
                if (proj.elevation() == ElevationDirection.UP) {
                    drawArrowUp(graphics, wx, top - 5, arrowColor);
                } else {
                    drawArrowDown(graphics, wx, bottom + 2, arrowColor);
                }
            }
        }
    }

    private static void drawArrowUp(GuiGraphicsExtractor graphics, int cx, int topY, int color) {
        graphics.fill(cx, topY, cx + 1, topY + 1, color);
        graphics.fill(cx - 1, topY + 1, cx + 2, topY + 2, color);
        graphics.fill(cx - 2, topY + 2, cx + 3, topY + 3, color);
    }

    private static void drawArrowDown(GuiGraphicsExtractor graphics, int cx, int topY, int color) {
        graphics.fill(cx - 2, topY, cx + 3, topY + 1, color);
        graphics.fill(cx - 1, topY + 1, cx + 2, topY + 2, color);
        graphics.fill(cx, topY + 2, cx + 1, topY + 3, color);
    }

    private static void drawHeadingDegrees(
        GuiGraphicsExtractor graphics,
        Font font,
        CompassStyle style,
        int headingDegrees,
        int centerX,
        int topY,
        float opacity
    ) {
        int color = CompassMath.withAlpha(style.headingTextColor(), opacity);
        if ((color >>> 24) < MIN_VISIBLE_TEXT_ALPHA) {
            return;
        }
        String text = headingDegrees + "°";
        float scale = 0.75f;
        int textW = font.width(text);
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(centerX, topY);
        pose.scale(scale, scale);
        graphics.text(font, text, Math.round(-textW * 0.5f), 0, color, true);
        pose.popMatrix();
    }

    private static void drawFocusedWaypointLabel(
        GuiGraphicsExtractor graphics,
        Font font,
        CompassStyle style,
        List<WaypointProjection> projections,
        int centerX,
        int topY,
        CompassSettings settings,
        float opacity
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
        int textColor = CompassMath.withAlpha(style.waypointLabelColor(), Math.max(0.5f, focused.fade()) * opacity);
        if ((textColor >>> 24) < MIN_VISIBLE_TEXT_ALPHA) {
            return;
        }
        Matrix3x2fStack pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(centerX, topY);
        pose.scale(scale, scale);
        graphics.text(font, text, Math.round(-textW * 0.5f), 0, textColor, true);
        pose.popMatrix();
    }
}
