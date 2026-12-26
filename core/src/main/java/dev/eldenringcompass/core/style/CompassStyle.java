package dev.eldenringcompass.core.style;

import java.util.Objects;

/**
 * Complete visual theme definition for the compass bar.
 * Adding a new style only requires constructing a {@code CompassStyle}
 * and passing it to {@link StyleRegistry#register(CompassStyle)}.
 */
public record CompassStyle(
    String id,
    String translationKey,
    int backgroundColor,
    int backgroundHighlightColor,
    int borderColor,
    int borderAccentColor,
    int majorTextColor,
    int minorTextColor,
    int headingTextColor,
    int waypointLabelColor,
    int majorTickColor,
    int mediumTickColor,
    int minorTickColor,
    int reticleColor,
    int arrowColor,
    int badgeOutlineColor,
    OrnamentMode ornamentMode,
    IconColorMode iconColorMode
) {
    public CompassStyle(
        String id,
        String translationKey,
        int backgroundColor,
        int backgroundHighlightColor,
        int borderColor,
        int borderAccentColor,
        int majorTextColor,
        int minorTextColor,
        int headingTextColor,
        int waypointLabelColor,
        int majorTickColor,
        int mediumTickColor,
        int minorTickColor,
        int reticleColor,
        int arrowColor,
        int badgeOutlineColor,
        OrnamentMode ornamentMode
    ) {
        this(
            id, translationKey, backgroundColor, backgroundHighlightColor,
            borderColor, borderAccentColor, majorTextColor, minorTextColor,
            headingTextColor, waypointLabelColor, majorTickColor, mediumTickColor,
            minorTickColor, reticleColor, arrowColor, badgeOutlineColor,
            ornamentMode, IconColorMode.ORIGINAL
        );
    }

    public CompassStyle {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Style id cannot be blank");
        }
        translationKey = (translationKey == null || translationKey.isBlank())
            ? "style.eldenringcompass." + id
            : translationKey;
        ornamentMode = ornamentMode == null ? OrnamentMode.MINIMAL : ornamentMode;
        iconColorMode = iconColorMode == null ? IconColorMode.ORIGINAL : iconColorMode;
    }
}
