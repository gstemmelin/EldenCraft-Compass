package dev.eldenringcompass.core.waypoint;

import java.util.Objects;
import java.util.UUID;

/**
 * Immutable waypoint definition scoped to a world/server and dimension.
 */
public record Waypoint(
    String id,
    String name,
    double x,
    double y,
    double z,
    String dimension,
    int color,
    String iconId,
    boolean visible,
    boolean deathWaypoint
) {
    public static final String DEATH_ICON_ID = "skull";
    public static final int DEATH_COLOR_RGB = WaypointPalette.DEFAULT_STYLE_COLOR;

    public Waypoint(
        String id,
        String name,
        double x,
        double y,
        double z,
        String dimension,
        int color,
        String iconId,
        boolean visible
    ) {
        this(id, name, x, y, z, dimension, color, iconId, visible, false);
    }

    public Waypoint {
        id = (id == null || id.isBlank()) ? UUID.randomUUID().toString() : id;
        name = (name == null || name.isBlank()) ? "Waypoint" : name.trim();
        dimension = (dimension == null || dimension.isBlank()) ? "minecraft:overworld" : dimension;
        color = (color == WaypointPalette.DEFAULT_STYLE_COLOR) ? WaypointPalette.DEFAULT_STYLE_COLOR : (color & 0x00FFFFFF);
        iconId = iconId == null ? "" : iconId.trim();
    }

    public boolean usesDefaultColor() {
        return color == WaypointPalette.DEFAULT_STYLE_COLOR;
    }

    public static Waypoint create(
        String name,
        double x,
        double y,
        double z,
        String dimension,
        int color,
        String iconId,
        boolean visible
    ) {
        return new Waypoint(UUID.randomUUID().toString(), name, x, y, z, dimension, color, iconId, visible, false);
    }

    public static Waypoint createDeath(String name, int blockX, int blockY, int blockZ, String dimension) {
        return new Waypoint(
            UUID.randomUUID().toString(),
            name,
            blockX,
            blockY,
            blockZ,
            dimension,
            DEATH_COLOR_RGB,
            DEATH_ICON_ID,
            true,
            true
        );
    }

    public Waypoint withVisible(boolean newVisible) {
        return new Waypoint(id, name, x, y, z, dimension, color, iconId, newVisible, deathWaypoint);
    }

    /**
     * Returns the uppercase first code point of the waypoint name, used as a fallback
     * marker until custom PNG icons are configured.
     */
    public String initial() {
        String trimmed = name.trim();
        if (trimmed.isEmpty()) {
            return "?";
        }
        int cp = trimmed.codePointAt(0);
        return new String(Character.toChars(Character.toUpperCase(cp)));
    }

    public int argbColor() {
        return usesDefaultColor() ? 0xFFD9B45A : (0xFF000000 | (color & 0x00FFFFFF));
    }

    /**
     * Resolves the ARGB color for badge/initial rendering, falling back to the active
     * compass style accent color when the waypoint uses {@code Default}.
     */
    public int resolveBadgeArgb(int styleFallbackArgb) {
        return usesDefaultColor() ? (0xFF000000 | (styleFallbackArgb & 0x00FFFFFF)) : (0xFF000000 | (color & 0x00FFFFFF));
    }

    public Waypoint updated(
        String newName,
        double newX,
        double newY,
        double newZ,
        int newColor,
        String newIconId,
        boolean newVisible
    ) {
        Objects.requireNonNull(newName, "newName");
        return new Waypoint(id, newName, newX, newY, newZ, dimension, newColor, newIconId, newVisible, deathWaypoint);
    }
}
