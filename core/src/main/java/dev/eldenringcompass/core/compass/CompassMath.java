package dev.eldenringcompass.core.compass;

/**
 * Pure math helpers for yaw normalization, world bearing, bar projection, and edge fading.
 */
public final class CompassMath {
    private CompassMath() {}

    /**
     * Normalizes any angle in degrees into {@code [0, 360)}.
     */
    public static double normalizeDegrees(double degrees) {
        double mod = degrees % 360.0;
        if (mod < 0.0) {
            mod += 360.0;
        }
        // Guard against -0.0 or floating-point rounding to 360.0
        return mod >= 360.0 || mod == 0.0 ? 0.0 : mod;
    }

    /**
     * Wraps any angle in degrees into {@code [-180, 180)}.
     */
    public static double wrapDegrees(double degrees) {
        double normalized = normalizeDegrees(degrees);
        return normalized >= 180.0 ? normalized - 360.0 : normalized;
    }

    /**
     * Converts Minecraft yaw (South=0, West=90, North=180, East=270)
     * into standard compass bearing degrees (North=0, East=90, South=180, West=270).
     */
    public static double minecraftYawToCompassDegrees(double minecraftYaw) {
        return normalizeDegrees(minecraftYaw + 180.0);
    }

    /**
     * Converts standard compass bearing degrees (North=0, East=90, South=180, West=270)
     * into Minecraft yaw (South=0, West=90, North=180, East=270).
     */
    public static double compassDegreesToMinecraftYaw(double compassDegrees) {
        return normalizeDegrees(compassDegrees - 180.0);
    }

    /**
     * Computes the Minecraft yaw pointing along the horizontal delta {@code (dx, dz)}.
     */
    public static double yawToOffset(double dx, double dz) {
        if (dx == 0.0 && dz == 0.0) {
            return 0.0;
        }
        return normalizeDegrees(Math.toDegrees(Math.atan2(-dx, dz)));
    }

    /**
     * Computes Euclidean horizontal distance in blocks.
     */
    public static double horizontalDistance(double dx, double dz) {
        return Math.hypot(dx, dz);
    }

    /**
     * Computes the horizontal pixel offset from the center of the compass bar for an
     * angular difference {@code deltaDegrees = wrapDegrees(targetYaw - playerYaw)}.
     * Positive values are to the right; negative values are to the left.
     */
    public static double angleToOffset(double deltaDegrees, double halfFovDegrees, double halfWidth) {
        if (halfFovDegrees <= 0.0) {
            return 0.0;
        }
        return (deltaDegrees / halfFovDegrees) * halfWidth;
    }

    /**
     * Computes a smooth edge fade multiplier in {@code [0, 1]} for a normalized bar position
     * where {@code 0} is the center and {@code +/-1} are the outer edges.
     */
    public static float edgeFadeFactor(double normalizedPosition, double fadeFraction) {
        double distanceFromCenter = Math.abs(normalizedPosition);
        if (distanceFromCenter >= 1.0) {
            return 0.0f;
        }
        double clampedFade = Math.max(0.0, Math.min(0.5, fadeFraction));
        if (clampedFade == 0.0) {
            return 1.0f;
        }
        double fadeStart = 1.0 - clampedFade;
        if (distanceFromCenter <= fadeStart) {
            return 1.0f;
        }
        double t = (1.0 - distanceFromCenter) / clampedFade;
        // Smoothstep easing for a soft gradient falloff
        return (float) (t * t * (3.0 - 2.0 * t));
    }

    /**
     * Multiplies the alpha channel of an ARGB color by {@code multiplier} (clamped to {@code [0, 1]}).
     */
    public static int withAlpha(int argb, float multiplier) {
        float clamped = Math.max(0.0f, Math.min(1.0f, multiplier));
        int baseAlpha = (argb >>> 24) & 0xFF;
        int newAlpha = Math.round(baseAlpha * clamped);
        return (newAlpha << 24) | (argb & 0x00FFFFFF);
    }

    /**
     * Picks high-contrast dark or light ink for text drawn on top of an ARGB background color.
     */
    public static int contrastTextColor(int bgArgb) {
        int r = (bgArgb >>> 16) & 0xFF;
        int g = (bgArgb >>> 8) & 0xFF;
        int b = bgArgb & 0xFF;
        double luminance = (0.299 * r + 0.587 * g + 0.114 * b) / 255.0;
        return luminance > 0.58 ? 0xFF14161A : 0xFFF7F8FA;
    }

    /**
     * Blends two RGB/ARGB colors by {@code factor} in {@code [0, 1]} (preserving alpha from {@code base}).
     */
    public static int blendRgb(int baseArgb, int targetArgb, float factor) {
        float t = Math.max(0.0f, Math.min(1.0f, factor));
        int a = (baseArgb >>> 24) & 0xFF;
        int r1 = (baseArgb >>> 16) & 0xFF;
        int g1 = (baseArgb >>> 8) & 0xFF;
        int b1 = baseArgb & 0xFF;
        int r2 = (targetArgb >>> 16) & 0xFF;
        int g2 = (targetArgb >>> 8) & 0xFF;
        int b2 = targetArgb & 0xFF;
        int r = Math.round(r1 + (r2 - r1) * t);
        int g = Math.round(g1 + (g2 - g1) * t);
        int b = Math.round(b1 + (b2 - b1) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }
}
