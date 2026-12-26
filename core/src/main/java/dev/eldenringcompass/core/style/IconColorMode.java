package dev.eldenringcompass.core.style;

/**
 * Dynamic color treatment applied to waypoint PNG icons to match each {@link CompassStyle}.
 * Pure pixel transformation lives here so all loaders share the exact same icon look.
 */
public enum IconColorMode {
    /** Keeps the icon's original full-color artwork (e.g. Dorado / Elden Ring style). */
    ORIGINAL,
    /** Desaturated vanilla stone-gray palette matching the Gris (Minecraft UI) style. */
    GRAYSCALE,
    /** Sleek high-contrast cool monochrome slate matching the Oscuro minimalist style. */
    DARK_MINIMAL;

    /**
     * Transforms a single ARGB pixel according to this mode while preserving exact alpha.
     */
    public int transformArgb(int argb) {
        int a = (argb >>> 24) & 0xFF;
        if (a == 0 || this == ORIGINAL) {
            return argb;
        }
        int r = (argb >>> 16) & 0xFF;
        int g = (argb >>> 8) & 0xFF;
        int b = argb & 0xFF;

        double lum = 0.299 * r + 0.587 * g + 0.114 * b;

        return switch (this) {
            case ORIGINAL -> argb;
            case GRAYSCALE -> {
                // Crisp vanilla stone-gray with slightly lifted midtones for readability
                int v = clampByte(lum * 1.06 + 6.0);
                yield (a << 24) | (v << 16) | (v << 8) | v;
            }
            case DARK_MINIMAL -> {
                // High-contrast cool silver-slate monochrome matching the minimalist dark bar
                double stretched = (lum - 18.0) * 1.18 + 10.0;
                int nr = clampByte(stretched * 0.88);
                int ng = clampByte(stretched * 0.91);
                int nb = clampByte(stretched * 0.98);
                yield (a << 24) | (nr << 16) | (ng << 8) | nb;
            }
        };
    }

    private static int clampByte(double value) {
        int rounded = (int) Math.round(value);
        return Math.max(0, Math.min(255, rounded));
    }
}
