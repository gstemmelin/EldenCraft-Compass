package dev.eldenringcompass.core;

import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.core.platform.PlatformPaths;
import org.junit.jupiter.api.Test;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EldenRingCompassCoreTest {
    @Test
    void initializesAndResolvesSubdirectories() {
        Path base = Path.of("config", EldenRingCompassCore.MOD_ID);
        List<String> messages = new ArrayList<>();

        PlatformPaths paths = () -> base;
        ModLogger logger = new ModLogger() {
            @Override
            public void info(String message) {
                messages.add(message);
            }

            @Override
            public void warn(String message) {}

            @Override
            public void error(String message, Throwable throwable) {}
        };

        EldenRingCompassCore core = new EldenRingCompassCore(paths, logger);
        core.initialize();

        assertEquals(base.resolve("icons"), core.paths().externalIconsDir());
        assertEquals(base.resolve("waypoints"), core.paths().waypointsDir());
        assertEquals(1, messages.size());
        assertTrue(messages.getFirst().contains(EldenRingCompassCore.MOD_NAME));
    }
}
