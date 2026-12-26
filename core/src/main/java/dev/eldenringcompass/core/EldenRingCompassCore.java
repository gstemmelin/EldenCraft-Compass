package dev.eldenringcompass.core;

import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.core.platform.PlatformPaths;
import java.util.Objects;

/**
 * Loader-independent entry point and constants for Elden Ring Compass.
 */
public final class EldenRingCompassCore {
    public static final String MOD_ID = "eldenringcompass";
    public static final String MOD_NAME = "Elden Ring Compass";

    private final PlatformPaths paths;
    private final ModLogger logger;

    public EldenRingCompassCore(PlatformPaths paths, ModLogger logger) {
        this.paths = Objects.requireNonNull(paths, "paths");
        this.logger = Objects.requireNonNull(logger, "logger");
    }

    public void initialize() {
        logger.info(MOD_NAME + " core initialized (config dir: " + paths.modConfigDir() + ")");
    }

    public PlatformPaths paths() {
        return paths;
    }

    public ModLogger logger() {
        return logger;
    }
}
