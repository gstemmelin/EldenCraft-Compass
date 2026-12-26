package dev.eldenringcompass.core.waypoint;

import java.util.List;

/**
 * Built-in curated RGB preset colors for waypoints.
 * {@link #DEFAULT_STYLE_COLOR} ({@code -1}) keeps the active compass style's dynamic icon palette.
 */
public final class WaypointPalette {
    /** Sentinel meaning "follow the active compass style's colors (Dorado / Gris / Oscuro)". */
    public static final int DEFAULT_STYLE_COLOR = -1;

    public record ColorOption(String id, int rgb, String translationKey) {
        public boolean isDefaultStyle() {
            return rgb == DEFAULT_STYLE_COLOR;
        }
    }

    public static final List<ColorOption> PRESETS = List.of(
        new ColorOption("default", DEFAULT_STYLE_COLOR, "color.eldenringcompass.default"),
        new ColorOption("gold",    0xD9B45A, "color.eldenringcompass.gold"),
        new ColorOption("crimson", 0xC94C4C, "color.eldenringcompass.crimson"),
        new ColorOption("azure",   0x5A9BD9, "color.eldenringcompass.azure"),
        new ColorOption("emerald", 0x56B870, "color.eldenringcompass.emerald"),
        new ColorOption("amber",   0xD98236, "color.eldenringcompass.amber"),
        new ColorOption("violet",  0x9B6FD9, "color.eldenringcompass.violet"),
        new ColorOption("teal",    0x45B5AA, "color.eldenringcompass.teal"),
        new ColorOption("silver",  0xB8C0CC, "color.eldenringcompass.silver")
    );

    public static final int DEFAULT_COLOR = DEFAULT_STYLE_COLOR;

    private WaypointPalette() {}

    public static int indexOf(int rgb) {
        if (rgb == DEFAULT_STYLE_COLOR) {
            return 0;
        }
        int masked = rgb & 0x00FFFFFF;
        for (int i = 0; i < PRESETS.size(); i++) {
            if (!PRESETS.get(i).isDefaultStyle() && PRESETS.get(i).rgb() == masked) {
                return i;
            }
        }
        return 0;
    }

    public static ColorOption next(int currentRgb) {
        int idx = indexOf(currentRgb);
        return PRESETS.get((idx + 1) % PRESETS.size());
    }

    public static ColorOption byRgb(int rgb) {
        return PRESETS.get(indexOf(rgb));
    }
}
