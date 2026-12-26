package dev.eldenringcompass.core.waypoint;

import dev.eldenringcompass.core.compass.CompassMath;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Manages active waypoints for the current world/server and projects them onto the compass bar.
 */
public final class WaypointManager {
    private final WaypointStorage storage;
    private final List<Waypoint> waypoints = new ArrayList<>();
    private String activeWorldKey;

    public WaypointManager(WaypointStorage storage) {
        this.storage = Objects.requireNonNull(storage, "storage");
    }

    public void syncWorld(String worldKey) {
        if (worldKey == null || worldKey.isBlank()) {
            activeWorldKey = null;
            waypoints.clear();
            return;
        }
        String normalized = WaypointStorage.sanitizeKey(worldKey);
        if (normalized.equals(activeWorldKey)) {
            return;
        }
        activeWorldKey = normalized;
        waypoints.clear();
        waypoints.addAll(storage.load(activeWorldKey));
    }

    public Optional<String> activeWorldKey() {
        return Optional.ofNullable(activeWorldKey);
    }

    public List<Waypoint> listForDimension(String dimension) {
        if (dimension == null || dimension.isBlank()) {
            return List.of();
        }
        List<Waypoint> result = new ArrayList<>();
        for (Waypoint wp : waypoints) {
            if (dimension.equals(wp.dimension())) {
                result.add(wp);
            }
        }
        return List.copyOf(result);
    }

    public Optional<Waypoint> findById(String id) {
        for (Waypoint wp : waypoints) {
            if (wp.id().equals(id)) {
                return Optional.of(wp);
            }
        }
        return Optional.empty();
    }

    public Waypoint add(Waypoint waypoint) {
        Objects.requireNonNull(waypoint, "waypoint");
        waypoints.add(waypoint);
        persistIfActive();
        return waypoint;
    }

    public boolean update(Waypoint updated) {
        Objects.requireNonNull(updated, "updated");
        for (int i = 0; i < waypoints.size(); i++) {
            if (waypoints.get(i).id().equals(updated.id())) {
                waypoints.set(i, updated);
                persistIfActive();
                return true;
            }
        }
        return false;
    }

    public boolean delete(String id) {
        boolean removed = waypoints.removeIf(wp -> wp.id().equals(id));
        if (removed) {
            persistIfActive();
        }
        return removed;
    }

    public boolean toggleVisibility(String id) {
        for (int i = 0; i < waypoints.size(); i++) {
            Waypoint wp = waypoints.get(i);
            if (wp.id().equals(id)) {
                waypoints.set(i, wp.withVisible(!wp.visible()));
                persistIfActive();
                return true;
            }
        }
        return false;
    }

    /**
     * Deletes any death waypoints located at the given block position in the active dimension
     * (matching exact block Y or walking immediately over it at Y + 1).
     * Manual waypoints are never deleted, even if they use the skull icon.
     */
    public int removeDeathWaypointsAtBlock(String dimension, int blockX, int blockY, int blockZ) {
        if (dimension == null || waypoints.isEmpty()) {
            return 0;
        }
        int before = waypoints.size();
        waypoints.removeIf(wp -> {
            if (!wp.deathWaypoint() || !dimension.equals(wp.dimension())) {
                return false;
            }
            int wx = (int) Math.floor(wp.x());
            int wy = (int) Math.floor(wp.y());
            int wz = (int) Math.floor(wp.z());
            return wx == blockX && wz == blockZ && (wy == blockY || wy + 1 == blockY);
        });
        int removed = before - waypoints.size();
        if (removed > 0) {
            persistIfActive();
        }
        return removed;
    }

    public String nextDefaultName(String dimension, String prefix) {
        int count = listForDimension(dimension).size() + 1;
        return prefix + " " + count;
    }

    /**
     * Projects visible waypoints in the active dimension onto the compass bar.
     * At most one waypoint (the closest to center within {@code focusAngleDegrees}) is marked focused.
     */
    public List<WaypointProjection> projectVisible(
        String dimension,
        double playerX,
        double playerY,
        double playerZ,
        double playerYaw,
        double barWidth,
        double fovDegrees,
        double fadeFraction,
        double elevationThreshold,
        double focusAngleDegrees
    ) {
        if (dimension == null || waypoints.isEmpty()) {
            return List.of();
        }

        double safeFov = Math.max(30.0, Math.min(360.0, fovDegrees));
        double halfFov = safeFov * 0.5;
        double halfWidth = Math.max(1.0, barWidth * 0.5);
        double threshold = Math.max(0.0, elevationThreshold);

        List<WaypointProjection> raw = new ArrayList<>();
        int bestFocusIndex = -1;
        double bestFocusDelta = Double.MAX_VALUE;

        for (Waypoint wp : waypoints) {
            if (!wp.visible() || !dimension.equals(wp.dimension())) {
                continue;
            }
            double dx = wp.x() - playerX;
            double dy = wp.y() - playerY;
            double dz = wp.z() - playerZ;
            double distance = CompassMath.horizontalDistance(dx, dz);

            double targetYaw = CompassMath.yawToOffset(dx, dz);
            double delta = CompassMath.wrapDegrees(targetYaw - playerYaw);
            if (Math.abs(delta) > halfFov) {
                continue;
            }

            float fade = CompassMath.edgeFadeFactor(delta / halfFov, fadeFraction);
            if (fade <= 0.0f) {
                continue;
            }

            float offsetX = (float) CompassMath.angleToOffset(delta, halfFov, halfWidth);
            ElevationDirection elevation = ElevationDirection.NONE;
            if (dy > threshold) {
                elevation = ElevationDirection.UP;
            } else if (dy < -threshold) {
                elevation = ElevationDirection.DOWN;
            }

            if (Math.abs(delta) <= focusAngleDegrees && Math.abs(delta) < bestFocusDelta) {
                bestFocusDelta = Math.abs(delta);
                bestFocusIndex = raw.size();
            }

            raw.add(new WaypointProjection(wp, offsetX, fade, distance, delta, elevation, false));
        }

        if (bestFocusIndex >= 0) {
            WaypointProjection p = raw.get(bestFocusIndex);
            raw.set(bestFocusIndex, new WaypointProjection(
                p.waypoint(), p.offsetX(), p.fade(), p.horizontalDistance(), p.deltaDegrees(), p.elevation(), true
            ));
        }

        // Draw farthest waypoints first so closer ones render cleanly on top
        raw.sort(Comparator.comparingDouble(WaypointProjection::horizontalDistance).reversed());
        return raw;
    }

    private void persistIfActive() {
        if (activeWorldKey != null) {
            storage.save(activeWorldKey, waypoints);
        }
    }
}
