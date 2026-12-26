package dev.eldenringcompass.core.compass;

import java.util.ArrayList;
import java.util.List;

/**
 * Computes which cardinal labels and degree ticks are visible inside a compass bar
 * for a given player yaw, bar width, FOV span, and edge fade fraction.
 */
public final class CompassLayoutCalculator {
    public static final double DEFAULT_FOV_DEGREES = 180.0;
    public static final double DEFAULT_FADE_FRACTION = 0.22;
    public static final int TICK_STEP_DEGREES = 5;

    private CompassLayoutCalculator() {}

    public static CompassLayout calculate(
        double playerMinecraftYaw,
        double barWidth,
        double fovDegrees,
        double fadeFraction,
        boolean showTicks
    ) {
        double safeFov = Math.max(30.0, Math.min(360.0, fovDegrees));
        double halfFov = safeFov * 0.5;
        double halfWidth = Math.max(1.0, barWidth * 0.5);

        int heading = (int) Math.round(CompassMath.minecraftYawToCompassDegrees(playerMinecraftYaw)) % 360;

        List<CompassLayout.CardinalMarker> cardinals = new ArrayList<>();
        for (CardinalDirection dir : CardinalDirection.values()) {
            double delta = CompassMath.wrapDegrees(dir.minecraftYaw() - playerMinecraftYaw);
            if (Math.abs(delta) > halfFov) {
                continue;
            }
            double normalized = delta / halfFov;
            float fade = CompassMath.edgeFadeFactor(normalized, fadeFraction);
            if (fade <= 0.0f) {
                continue;
            }
            float offsetX = (float) CompassMath.angleToOffset(delta, halfFov, halfWidth);
            cardinals.add(new CompassLayout.CardinalMarker(dir, offsetX, fade));
        }

        List<CompassLayout.TickMarker> ticks = new ArrayList<>();
        if (showTicks) {
            for (int compassDeg = 0; compassDeg < 360; compassDeg += TICK_STEP_DEGREES) {
                double tickYaw = CompassMath.compassDegreesToMinecraftYaw(compassDeg);
                double delta = CompassMath.wrapDegrees(tickYaw - playerMinecraftYaw);
                if (Math.abs(delta) > halfFov) {
                    continue;
                }
                double normalized = delta / halfFov;
                float fade = CompassMath.edgeFadeFactor(normalized, fadeFraction);
                if (fade <= 0.0f) {
                    continue;
                }
                float offsetX = (float) CompassMath.angleToOffset(delta, halfFov, halfWidth);
                CompassLayout.TickKind kind;
                if (compassDeg % 45 == 0) {
                    kind = CompassLayout.TickKind.MAJOR;
                } else if (compassDeg % 15 == 0) {
                    kind = CompassLayout.TickKind.MEDIUM;
                } else {
                    kind = CompassLayout.TickKind.MINOR;
                }
                ticks.add(new CompassLayout.TickMarker(compassDeg, offsetX, fade, kind));
            }
        }

        return new CompassLayout(heading, cardinals, ticks);
    }
}
