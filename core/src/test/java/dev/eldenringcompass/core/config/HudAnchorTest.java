package dev.eldenringcompass.core.config;

import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.core.platform.PlatformPaths;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HudAnchorTest {
    private static final ModLogger NOOP_LOGGER = new ModLogger() {
        @Override public void info(String message) {}
        @Override public void warn(String message) {}
        @Override public void error(String message, Throwable throwable) {}
    };

    @Test
    void keepsAnchorRelativeAcrossResolutions() {
        CompassSettings settings = new CompassSettings();
        settings.anchor = HudAnchor.TOP_CENTER;
        settings.offsetX = 0;
        settings.offsetY = 8;

        HudRect large = settings.resolveRect(1920, 1080);
        assertEquals((1920 - 260) / 2, large.x());
        assertEquals(8, large.y());

        HudRect small = settings.resolveRect(854, 480);
        assertEquals((854 - 260) / 2, small.x());
        assertEquals(8, small.y());

        settings.anchor = HudAnchor.BOTTOM_RIGHT;
        settings.offsetX = -10;
        settings.offsetY = -12;
        HudRect br = settings.resolveRect(1000, 600);
        assertEquals(1000 - 260 - 10, br.x());
        assertEquals(600 - 20 - 12, br.y());
    }

    @Test
    void clampsLayoutInsideSmallViewport() {
        CompassSettings settings = new CompassSettings();
        settings.anchor = HudAnchor.TOP_LEFT;
        settings.offsetX = 9999;
        settings.offsetY = 9999;
        HudRect rect = settings.resolveRect(400, 300);
        assertEquals(400 - 260, rect.x());
        assertEquals(300 - 20, rect.y());
        assertTrue(rect.contains(rect.x() + 10, rect.y() + 5));
    }

    @Test
    void persistsAndCopiesFullLayout(@TempDir Path tempDir) {
        PlatformPaths paths = () -> tempDir;
        CompassSettings settings = new CompassSettings();
        settings.anchor = HudAnchor.BOTTOM_CENTER;
        settings.width = 300;
        settings.height = 24;
        settings.scale = 1.25f;
        settings.opacity = 0.75f;
        settings.offsetX = 12;
        settings.offsetY = -20;
        settings.save(paths, NOOP_LOGGER);

        CompassSettings loaded = CompassSettings.load(paths, NOOP_LOGGER);
        assertEquals(HudAnchor.BOTTOM_CENTER, loaded.anchor);
        assertEquals(300, loaded.width);
        assertEquals(24, loaded.height);
        assertEquals(1.25f, loaded.scale, 1e-5f);
        assertEquals(0.75f, loaded.opacity, 1e-5f);

        CompassSettings snapshot = loaded.copy();
        loaded.resetHudLayout();
        assertEquals(HudAnchor.TOP_CENTER, loaded.anchor);
        assertEquals(HudAnchor.BOTTOM_CENTER, snapshot.anchor);
    }

    @Test
    void savingGeneralOptionsPreservesHudLayoutAndStyle() {
        CompassSettings staleConfigDraft = new CompassSettings();
        staleConfigDraft.showHeadingDegrees = false;

        CompassSettings liveSettings = new CompassSettings();
        liveSettings.width = 360;
        liveSettings.height = 28;
        liveSettings.scale = 1.4f;
        liveSettings.opacity = 0.8f;
        liveSettings.anchor = HudAnchor.BOTTOM_RIGHT;
        liveSettings.offsetX = -12;
        liveSettings.offsetY = -16;
        liveSettings.styleId = "dark";

        liveSettings.copyGeneralOptionsFrom(staleConfigDraft);

        assertEquals(false, liveSettings.showHeadingDegrees);
        assertEquals(360, liveSettings.width);
        assertEquals(28, liveSettings.height);
        assertEquals(1.4f, liveSettings.scale, 1e-5f);
        assertEquals(0.8f, liveSettings.opacity, 1e-5f);
        assertEquals(HudAnchor.BOTTOM_RIGHT, liveSettings.anchor);
        assertEquals(-12, liveSettings.offsetX);
        assertEquals(-16, liveSettings.offsetY);
        assertEquals("dark", liveSettings.styleId);
    }
}
