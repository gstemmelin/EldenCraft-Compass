package dev.eldenringcompass.core;

import dev.eldenringcompass.core.config.CompassSettings;
import dev.eldenringcompass.core.icon.IconRegistry;
import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.core.platform.PlatformPaths;
import dev.eldenringcompass.core.waypoint.WaypointManager;
import dev.eldenringcompass.core.waypoint.WaypointStorage;
import java.util.Objects;

/**
 * Loader-independent entry point and state container for Elden Ring Compass.
 */
public final class EldenRingCompassCore {
    public static final String MOD_ID = "eldenringcompass";
    public static final String MOD_NAME = "Elden Craft Compass";

    private final PlatformPaths paths;
    private final ModLogger logger;
    private final WaypointStorage waypointStorage;
    private final WaypointManager waypoints;
    private final IconRegistry icons;
    private CompassSettings settings;

    public EldenRingCompassCore(PlatformPaths paths, ModLogger logger) {
        this.paths = Objects.requireNonNull(paths, "paths");
        this.logger = Objects.requireNonNull(logger, "logger");
        this.waypointStorage = new WaypointStorage(paths, logger);
        this.waypoints = new WaypointManager(waypointStorage);
        this.icons = new IconRegistry();
        this.settings = new CompassSettings();
    }

    public void initialize() {
        this.settings = CompassSettings.load(paths, logger);
        logger.info(MOD_NAME + " core initialized (config dir: " + paths.modConfigDir() + ")");
    }

    public PlatformPaths paths() {
        return paths;
    }

    public ModLogger logger() {
        return logger;
    }

    public WaypointManager waypoints() {
        return waypoints;
    }

    public IconRegistry icons() {
        return icons;
    }

    public CompassSettings settings() {
        return settings;
    }

    public void saveSettings() {
        settings.save(paths, logger);
    }
}
