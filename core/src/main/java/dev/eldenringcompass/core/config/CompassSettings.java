package dev.eldenringcompass.core.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.core.platform.PlatformPaths;
import dev.eldenringcompass.core.style.StyleRegistry;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Persistent client settings for Elden Ring Compass.
 * Will be expanded in Stages 4 and 5 with styles, anchor, bounds, scale, and opacity.
 */
public final class CompassSettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "settings.json";

    public boolean showCompass = true;
    public boolean showHeadingDegrees = true;
    public boolean showTicks = true;
    public boolean showDistances = true;
    public boolean showNames = true;
    public boolean showArrows = true;
    public double elevationThreshold = 5.0;
    public double focusAngleDegrees = 8.0;
    public String styleId = StyleRegistry.DEFAULT_STYLE_ID;

    public static CompassSettings load(PlatformPaths paths, ModLogger logger) {
        Path file = paths.modConfigDir().resolve(FILE_NAME);
        if (!Files.exists(file)) {
            return new CompassSettings();
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            CompassSettings loaded = GSON.fromJson(reader, CompassSettings.class);
            if (loaded == null) {
                return new CompassSettings();
            }
            loaded.sanitize();
            return loaded;
        } catch (Exception e) {
            logger.error("Failed to load settings from " + file, e);
            return new CompassSettings();
        }
    }

    public void save(PlatformPaths paths, ModLogger logger) {
        sanitize();
        Path file = paths.modConfigDir().resolve(FILE_NAME);
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(this, writer);
            }
        } catch (IOException e) {
            logger.error("Failed to save settings to " + file, e);
        }
    }

    public void sanitize() {
        elevationThreshold = Math.max(1.0, Math.min(256.0, elevationThreshold));
        focusAngleDegrees = Math.max(2.0, Math.min(45.0, focusAngleDegrees));
        styleId = StyleRegistry.resolveId(styleId);
    }
}
