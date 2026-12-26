package dev.eldenringcompass.core.style;

import dev.eldenringcompass.core.config.CompassSettings;
import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.core.platform.PlatformPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class StyleRegistryTest {
    private static final ModLogger NOOP_LOGGER = new ModLogger() {
        @Override public void info(String message) {}
        @Override public void warn(String message) {}
        @Override public void error(String message, Throwable throwable) {}
    };

    @Test
    void containsBuiltInStylesAndFallsBackSafely() {
        assertTrue(StyleRegistry.contains(StyleRegistry.GRAY_ID));
        assertTrue(StyleRegistry.contains(StyleRegistry.GOLD_ID));
        assertTrue(StyleRegistry.contains(StyleRegistry.DARK_ID));

        assertEquals(OrnamentMode.VANILLA, StyleRegistry.get("gray").ornamentMode());
        assertEquals(OrnamentMode.ORNATE, StyleRegistry.get("gold").ornamentMode());
        assertEquals(OrnamentMode.MINIMAL, StyleRegistry.get("dark").ornamentMode());

        // Unknown IDs fall back to default (gold)
        assertEquals(StyleRegistry.DEFAULT_STYLE_ID, StyleRegistry.resolveId("nonexistent"));
    }

    @Test
    void supportsRegisteringCustomStyles() {
        CompassStyle custom = new CompassStyle(
            "test_crimson",
            null,
            0x88200808, 0x22FF5555, 0xCCAA3333, 0x88FF7777,
            0xFFFFE0E0, 0xFFCC9999, 0xFFFFDDDD, 0xFFFFFFFF,
            0xFFDD6666, 0x99AA4444, 0x55773333, 0xFFFFAAAA,
            0xFFFFE0E0, 0xDD120505, OrnamentMode.ORNATE
        );
        StyleRegistry.register(custom);
        assertSame(custom, StyleRegistry.get("test_crimson"));
        assertEquals("style.eldenringcompass.test_crimson", custom.translationKey());
    }

    @Test
    void persistsSelectedStyle(@TempDir Path tempDir) {
        PlatformPaths paths = () -> tempDir;
        CompassSettings settings = new CompassSettings();
        settings.styleId = StyleRegistry.DARK_ID;
        settings.save(paths, NOOP_LOGGER);

        CompassSettings loaded = CompassSettings.load(paths, NOOP_LOGGER);
        assertEquals(StyleRegistry.DARK_ID, loaded.styleId);
    }
}
