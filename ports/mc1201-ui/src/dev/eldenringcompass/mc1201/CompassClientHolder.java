package dev.eldenringcompass.mc1201;

import dev.eldenringcompass.core.EldenRingCompassCore;

/**
 * Shared client holder populated by whichever 1.21.1 loader entrypoint starts first.
 */
public final class CompassClientHolder {
    private static EldenRingCompassCore core;

    private CompassClientHolder() {}

    public static void setCore(EldenRingCompassCore instance) {
        core = instance;
    }

    public static EldenRingCompassCore core() {
        return core;
    }
}
