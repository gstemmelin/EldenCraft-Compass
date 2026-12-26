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
 * Persistent client settings for Elden Ring Compass: visibility toggles,
 * style selection, anchor-based HUD layout, scale, and opacity.
 */
public final class CompassSettings {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String FILE_NAME = "settings.json";

    public static final int DEFAULT_OFFSET_X = 0;
    public static final int DEFAULT_OFFSET_Y = 8;
    public static final int DEFAULT_WIDTH = 260;
    public static final int DEFAULT_HEIGHT = 20;
    public static final float DEFAULT_SCALE = 1.0f;
    public static final float DEFAULT_OPACITY = 1.0f;
    public static final double DEFAULT_ELEVATION_THRESHOLD = 5.0;
    public static final double DEFAULT_FOCUS_ANGLE = 8.0;

    public static final int MIN_WIDTH = 100;
    public static final int MAX_WIDTH = 600;
    public static final int MIN_HEIGHT = 12;
    public static final int MAX_HEIGHT = 48;
    public static final float MIN_SCALE = 0.5f;
    public static final float MAX_SCALE = 2.5f;
    public static final float MIN_OPACITY = 0.15f;
    public static final float MAX_OPACITY = 1.0f;

    // Visibility toggles
    public boolean showCompass = true;
    public boolean showHeadingDegrees = true;
    public boolean showTicks = true;
    public boolean showDistances = true;
    public boolean showNames = true;
    public boolean showArrows = true;

    // Waypoint behavior
    public double elevationThreshold = DEFAULT_ELEVATION_THRESHOLD;
    public double focusAngleDegrees = DEFAULT_FOCUS_ANGLE;
    public boolean deathWaypointEnabled = true;
    public boolean autoRemoveDeathWaypoint = true;

    // Visual style
    public String styleId = StyleRegistry.DEFAULT_STYLE_ID;

    // Anchor-based HUD geometry
    public HudAnchor anchor = HudAnchor.TOP_CENTER;
    public int offsetX = DEFAULT_OFFSET_X;
    public int offsetY = DEFAULT_OFFSET_Y;
    public int width = DEFAULT_WIDTH;
    public int height = DEFAULT_HEIGHT;
    public float scale = DEFAULT_SCALE;
    public float opacity = DEFAULT_OPACITY;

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
        elevationThreshold = clampDouble(elevationThreshold, 1.0, 256.0, DEFAULT_ELEVATION_THRESHOLD);
        focusAngleDegrees = clampDouble(focusAngleDegrees, 2.0, 45.0, DEFAULT_FOCUS_ANGLE);
        styleId = StyleRegistry.resolveId(styleId);
        if (anchor == null) {
            anchor = HudAnchor.TOP_CENTER;
        }
        width = clampInt(width, MIN_WIDTH, MAX_WIDTH);
        height = clampInt(height, MIN_HEIGHT, MAX_HEIGHT);
        scale = clampFloat(scale, MIN_SCALE, MAX_SCALE, DEFAULT_SCALE);
        opacity = clampFloat(opacity, MIN_OPACITY, MAX_OPACITY, DEFAULT_OPACITY);
    }

    public CompassSettings copy() {
        CompassSettings copy = new CompassSettings();
        copy.copyFrom(this);
        return copy;
    }

    public void copyFrom(CompassSettings other) {
        copyGeneralOptionsFrom(other);
        this.styleId = other.styleId;
        copyLayoutFrom(other);
        sanitize();
    }

    /**
     * Copies only general display/behavior toggles so saving them cannot clobber
     * layout or style edits made in child screens.
     */
    public void copyGeneralOptionsFrom(CompassSettings other) {
        this.showCompass = other.showCompass;
        this.showHeadingDegrees = other.showHeadingDegrees;
        this.showTicks = other.showTicks;
        this.showDistances = other.showDistances;
        this.showNames = other.showNames;
        this.showArrows = other.showArrows;
        this.elevationThreshold = other.elevationThreshold;
        this.focusAngleDegrees = other.focusAngleDegrees;
        this.deathWaypointEnabled = other.deathWaypointEnabled;
        this.autoRemoveDeathWaypoint = other.autoRemoveDeathWaypoint;
        sanitize();
    }

    /**
     * Copies only HUD anchor, position, size, scale, and opacity fields.
     */
    public void copyLayoutFrom(CompassSettings other) {
        this.anchor = other.anchor;
        this.offsetX = other.offsetX;
        this.offsetY = other.offsetY;
        this.width = other.width;
        this.height = other.height;
        this.scale = other.scale;
        this.opacity = other.opacity;
        sanitize();
    }

    public void resetHudLayout() {
        this.anchor = HudAnchor.TOP_CENTER;
        this.offsetX = DEFAULT_OFFSET_X;
        this.offsetY = DEFAULT_OFFSET_Y;
        this.width = DEFAULT_WIDTH;
        this.height = DEFAULT_HEIGHT;
        this.scale = DEFAULT_SCALE;
        this.opacity = DEFAULT_OPACITY;
    }

    public void resetAll() {
        copyFrom(new CompassSettings());
    }

    public int scaledWidth() {
        return Math.max(1, Math.round(width * scale));
    }

    public int scaledHeight() {
        return Math.max(1, Math.round(height * scale));
    }

    /**
     * Resolves the compass bar's screen rectangle while clamping it inside the viewport
     * so it can never be lost off-screen after changing resolution or GUI scale.
     */
    public HudRect resolveRect(int screenWidth, int screenHeight) {
        sanitize();
        int sw = scaledWidth();
        int sh = scaledHeight();
        int rawX = anchor.resolveX(screenWidth, sw, offsetX);
        int rawY = anchor.resolveY(screenHeight, sh, offsetY);

        int maxX = Math.max(0, screenWidth - sw);
        int maxY = Math.max(0, screenHeight - sh);
        int clampedX = clampInt(rawX, 0, maxX);
        int clampedY = clampInt(rawY, 0, maxY);
        return new HudRect(clampedX, clampedY, sw, sh);
    }

    public void setScreenPosition(int screenWidth, int screenHeight, int screenX, int screenY) {
        int sw = scaledWidth();
        int sh = scaledHeight();
        int maxX = Math.max(0, screenWidth - sw);
        int maxY = Math.max(0, screenHeight - sh);
        int clampedX = clampInt(screenX, 0, maxX);
        int clampedY = clampInt(screenY, 0, maxY);
        this.offsetX = anchor.offsetXFromScreen(screenWidth, sw, clampedX);
        this.offsetY = anchor.offsetYFromScreen(screenHeight, sh, clampedY);
    }

    private static int clampInt(int value, int min, int max) {
        return Math.max(min, Math.min(max, value));
    }

    private static float clampFloat(float value, float min, float max, float fallback) {
        if (!Float.isFinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }

    private static double clampDouble(double value, double min, double max, double fallback) {
        if (!Double.isFinite(value)) {
            return fallback;
        }
        return Math.max(min, Math.min(max, value));
    }
}
