package dev.eldenringcompass.core.icon;

import java.util.Objects;

/**
 * Metadata for an automatically discovered waypoint PNG icon.
 */
public record WaypointIcon(String id, String displayName, IconSource source) {
    public WaypointIcon {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Icon id cannot be blank");
        }
        displayName = (displayName == null || displayName.isBlank()) ? IconRegistry.prettyName(id) : displayName;
        source = source == null ? IconSource.BUILTIN : source;
    }

    public String translationKey() {
        return "icon.eldenringcompass." + id;
    }
}
