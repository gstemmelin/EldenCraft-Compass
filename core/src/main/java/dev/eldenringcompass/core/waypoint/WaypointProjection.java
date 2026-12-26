package dev.eldenringcompass.core.waypoint;

/**
 * Computed screen projection of a waypoint onto the compass bar for a single frame.
 */
public record WaypointProjection(
    Waypoint waypoint,
    float offsetX,
    float fade,
    double horizontalDistance,
    double deltaDegrees,
    ElevationDirection elevation,
    boolean focused
) {}
