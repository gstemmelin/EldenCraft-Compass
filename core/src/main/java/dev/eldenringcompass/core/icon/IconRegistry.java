package dev.eldenringcompass.core.icon;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;

/**
 * Loader-independent registry for automatically discovered waypoint icons.
 */
public final class IconRegistry {
    private final Map<String, WaypointIcon> icons = new LinkedHashMap<>();

    public void replaceAll(Collection<WaypointIcon> discovered) {
        icons.clear();
        List<WaypointIcon> sorted = new ArrayList<>(discovered);
        sorted.sort(Comparator.comparing(WaypointIcon::id));
        for (WaypointIcon icon : sorted) {
            icons.put(icon.id(), icon);
        }
    }

    public void register(WaypointIcon icon) {
        icons.put(icon.id(), icon);
    }

    public Optional<WaypointIcon> find(String id) {
        if (id == null || id.isBlank()) {
            return Optional.empty();
        }
        return Optional.ofNullable(icons.get(id));
    }

    public List<WaypointIcon> all() {
        return List.copyOf(icons.values());
    }

    public boolean isEmpty() {
        return icons.isEmpty();
    }

    /**
     * Converts a PNG filename (e.g. {@code Dark_Tower.png}) into a Minecraft-safe icon id ({@code dark_tower}).
     */
    public static String sanitizeIconId(String fileName) {
        if (fileName == null || fileName.isBlank()) {
            return "";
        }
        String base = fileName.trim();
        int slash = Math.max(base.lastIndexOf('/'), base.lastIndexOf('\\'));
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        if (base.toLowerCase(Locale.ROOT).endsWith(".png")) {
            base = base.substring(0, base.length() - 4);
        }
        String sanitized = base.toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9_]", "_")
            .replaceAll("_+", "_")
            .replaceAll("^_+|_+$", "");
        return sanitized;
    }

    /**
     * Formats an icon id into a readable English fallback name (e.g. {@code dark_tower} -> {@code Dark Tower}).
     */
    public static String prettyName(String id) {
        if (id == null || id.isBlank()) {
            return "";
        }
        String[] parts = id.split("_");
        StringBuilder sb = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!sb.isEmpty()) sb.append(' ');
            sb.append(Character.toUpperCase(part.charAt(0)));
            if (part.length() > 1) sb.append(part.substring(1));
        }
        return sb.toString();
    }
}
