package dev.eldenringcompass.core.waypoint;

import dev.eldenringcompass.core.config.CompassSettings;
import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.core.platform.PlatformPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class WaypointManagerTest {
    private static final ModLogger NOOP_LOGGER = new ModLogger() {
        @Override public void info(String message) {}
        @Override public void warn(String message) {}
        @Override public void error(String message, Throwable throwable) {}
    };

    @Test
    void persistsWaypointsPerWorldAndFiltersByDimension(@TempDir Path tempDir) {
        PlatformPaths paths = () -> tempDir;
        WaypointStorage storage = new WaypointStorage(paths, NOOP_LOGGER);
        WaypointManager manager = new WaypointManager(storage);

        manager.syncWorld("sp_Mundo Prueba");
        Waypoint overworld = Waypoint.create("Árbol Áureo", 10, 70, -50, "minecraft:overworld", 0xD9B45A, "", true);
        Waypoint nether = Waypoint.create("Fortaleza", 5, 64, 5, "minecraft:the_nether", 0xC94C4C, "", true);
        manager.add(overworld);
        manager.add(nether);

        // Reload in a brand new manager to verify disk persistence
        WaypointManager reloaded = new WaypointManager(storage);
        reloaded.syncWorld("sp_Mundo Prueba");

        assertEquals(1, reloaded.listForDimension("minecraft:overworld").size());
        assertEquals("Árbol Áureo", reloaded.listForDimension("minecraft:overworld").getFirst().name());
        assertEquals("Á", reloaded.listForDimension("minecraft:overworld").getFirst().initial());
        assertEquals(1, reloaded.listForDimension("minecraft:the_nether").size());

        // Different world must be isolated
        reloaded.syncWorld("mp_play.example.com");
        assertTrue(reloaded.listForDimension("minecraft:overworld").isEmpty());
    }

    @Test
    void computesElevationArrowsAndFocusWithinAngle() {
        WaypointManager manager = new WaypointManager(new WaypointStorage(() -> Path.of("unused"), NOOP_LOGGER));
        manager.add(Waypoint.create("Alto", 0, 76, -40, "minecraft:overworld", 0xD9B45A, "", true));
        manager.add(Waypoint.create("Bajo", 40, 60, 0, "minecraft:overworld", 0x5A9BD9, "", true));
        manager.add(Waypoint.create("Nivel", -40, 74, 0, "minecraft:overworld", 0x56B870, "", true));
        manager.add(Waypoint.create("Oculto", 0, 70, -30, "minecraft:overworld", 0xC94C4C, "", false));

        // Player at (0, 70, 0) facing North (yaw 180)
        List<WaypointProjection> projections = manager.projectVisible(
            "minecraft:overworld",
            0, 70, 0,
            180.0,
            260.0,
            200.0,
            0.2,
            5.0,
            8.0
        );

        assertEquals(3, projections.size());

        WaypointProjection high = projections.stream().filter(p -> p.waypoint().name().equals("Alto")).findFirst().orElseThrow();
        assertEquals(ElevationDirection.UP, high.elevation());
        assertTrue(high.focused());
        assertEquals(40.0, high.horizontalDistance(), 1e-4);

        WaypointProjection low = projections.stream().filter(p -> p.waypoint().name().equals("Bajo")).findFirst().orElseThrow();
        assertEquals(ElevationDirection.DOWN, low.elevation());
        assertFalse(low.focused());
        assertTrue(low.offsetX() > 0.0f);

        WaypointProjection level = projections.stream().filter(p -> p.waypoint().name().equals("Nivel")).findFirst().orElseThrow();
        assertEquals(ElevationDirection.NONE, level.elevation());
        assertFalse(level.focused());
        assertTrue(level.offsetX() < 0.0f);
    }

    @Test
    void persistsShowHeadingDegreesSetting(@TempDir Path tempDir) {
        PlatformPaths paths = () -> tempDir;
        CompassSettings settings = new CompassSettings();
        assertTrue(settings.showHeadingDegrees);
        settings.showHeadingDegrees = false;
        settings.save(paths, NOOP_LOGGER);

        CompassSettings loaded = CompassSettings.load(paths, NOOP_LOGGER);
        assertFalse(loaded.showHeadingDegrees);
    }

    @Test
    void removesOnlyDeathWaypointsWhenSteppingOnDeathBlock() {
        WaypointManager manager = new WaypointManager(new WaypointStorage(() -> Path.of("unused"), NOOP_LOGGER));
        Waypoint death = Waypoint.createDeath("Muerte", 10, 64, -20, "minecraft:overworld");
        Waypoint manualSkull = Waypoint.create("Jefe", 10, 64, -20, "minecraft:overworld", 0xC94C4C, "skull", true);
        manager.add(death);
        manager.add(manualSkull);

        // Wrong position -> keeps both
        assertEquals(0, manager.removeDeathWaypointsAtBlock("minecraft:overworld", 11, 64, -20));
        assertEquals(2, manager.listForDimension("minecraft:overworld").size());

        // Exact block -> removes only death waypoint, preserves manual skull waypoint
        assertEquals(1, manager.removeDeathWaypointsAtBlock("minecraft:overworld", 10, 64, -20));
        List<Waypoint> remaining = manager.listForDimension("minecraft:overworld");
        assertEquals(1, remaining.size());
        assertEquals("Jefe", remaining.getFirst().name());
    }
}
