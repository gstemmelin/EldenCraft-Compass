package dev.eldenringcompass.core.waypoint;

import java.util.List;

/**
 * Built-in curated RGB preset colors for waypoints.
 */
public final class WaypointPalette {
    public record ColorOption(String id, int rgb, String translationKey) {}

    public static final List<ColorOption> PRESETS = List.of(
        new ColorOption("gold",    0xD9B45A, "color.eldenringcompass.gold"),
        new ColorOption("crimson", 0xC94C4C, "color.eldenringcompass.crimson"),
        new ColorOption("azure",   0x5A9BD9, "color.eldenringcompass.azure"),
        new ColorOption("emerald", 0x56B870, "color.eldenringcompass.emerald"),
        new ColorOption("amber",   0xD98236, "color.eldenringcompass.amber"),
        new ColorOption("violet",  0x9B6FD9, "color.eldenringcompass.violet"),
        new ColorOption("teal",    0x45B5AA, "color.eldenringcompass.teal"),
        new ColorOption("silver",  0xB8C0CC, "color.eldenringcompass.silver")
    );

    public static final int DEFAULT_COLOR = PRESETS.getFirst().rgb();

    private WaypointPalette() {}

    public static int indexOf(int rgb) {
        int masked = rgb & 0x00FFFFFF;
        for (int i = 0; i < PRESETS.size(); i++) {
            if (PRESETS.get(i).rgb() == masked) {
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
