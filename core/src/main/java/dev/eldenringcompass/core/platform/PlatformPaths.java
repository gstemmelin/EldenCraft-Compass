package dev.eldenringcompass.core.platform;

import java.nio.file.Path;

/**
 * Loader-independent access to config and game directories.
 */
public interface PlatformPaths {
    /**
     * Root configuration directory for this mod (e.g. {@code <instance>/config/eldenringcompass}).
     */
    Path modConfigDir();

    /**
     * Directory where players can drop custom PNG waypoint icons without rebuilding.
     */
    default Path externalIconsDir() {
        return modConfigDir().resolve("icons");
    }

    /**
     * Directory where per-world / per-server waypoint files are stored.
     */
    default Path waypointsDir() {
        return modConfigDir().resolve("waypoints");
    }
}
