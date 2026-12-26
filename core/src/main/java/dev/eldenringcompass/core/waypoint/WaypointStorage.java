package dev.eldenringcompass.core.waypoint;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;
import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.core.platform.PlatformPaths;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.lang.reflect.Type;
import java.nio.charset.StandardCharsets;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.List;

/**
 * Persists waypoints as UTF-8 JSON files separated per world/server key.
 */
public final class WaypointStorage {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Type WAYPOINT_LIST_TYPE = new TypeToken<List<Waypoint>>() {}.getType();

    private final PlatformPaths paths;
    private final ModLogger logger;

    public WaypointStorage(PlatformPaths paths, ModLogger logger) {
        this.paths = paths;
        this.logger = logger;
    }

    public Path fileForWorld(String worldKey) {
        return paths.waypointsDir().resolve(sanitizeKey(worldKey) + ".json");
    }

    public List<Waypoint> load(String worldKey) {
        Path file = fileForWorld(worldKey);
        if (!Files.exists(file)) {
            return new ArrayList<>();
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            List<Waypoint> parsed = GSON.fromJson(reader, WAYPOINT_LIST_TYPE);
            return parsed == null ? new ArrayList<>() : new ArrayList<>(parsed);
        } catch (Exception e) {
            logger.error("Failed to load waypoints from " + file, e);
            return new ArrayList<>();
        }
    }

    public void save(String worldKey, List<Waypoint> waypoints) {
        Path file = fileForWorld(worldKey);
        try {
            Files.createDirectories(file.getParent());
            Path temp = file.resolveSibling(file.getFileName() + ".tmp");
            try (Writer writer = Files.newBufferedWriter(temp, StandardCharsets.UTF_8)) {
                GSON.toJson(waypoints, WAYPOINT_LIST_TYPE, writer);
            }
            try {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            logger.error("Failed to save waypoints to " + file, e);
        }
    }

    public static String sanitizeKey(String raw) {
        if (raw == null || raw.isBlank()) {
            return "unknown_world";
        }
        String sanitized = raw.toLowerCase()
            .replaceAll("[^a-z0-9._-]", "_")
            .replaceAll("_+", "_");
        if (sanitized.isBlank() || sanitized.equals(".") || sanitized.equals("..")) {
            return "unknown_world";
        }
        return sanitized;
    }
}
