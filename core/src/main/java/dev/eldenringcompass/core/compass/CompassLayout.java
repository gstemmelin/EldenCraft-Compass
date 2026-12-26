package dev.eldenringcompass.core.compass;

import java.util.List;

/**
 * Immutable frame layout produced by {@link CompassLayoutCalculator} for rendering.
 */
public final class CompassLayout {
    public enum TickKind {
        MAJOR,   // Every 45 degrees (aligned with N, NE, E, SE, S, SW, W, NW)
        MEDIUM,  // Every 15 degrees
        MINOR    // Every 5 degrees
    }

    /**
     * @param direction cardinal or intercardinal direction
     * @param offsetX   horizontal pixel offset relative to bar center
     * @param fade      edge visibility factor in {@code [0, 1]}
     */
    public record CardinalMarker(CardinalDirection direction, float offsetX, float fade) {}

    /**
     * @param compassDegrees standard bearing in {@code [0, 360)} (North=0)
     * @param offsetX        horizontal pixel offset relative to bar center
     * @param fade           edge visibility factor in {@code [0, 1]}
     * @param kind           visual weight of the tick
     */
    public record TickMarker(int compassDegrees, float offsetX, float fade, TickKind kind) {}

    private final int headingDegrees;
    private final List<CardinalMarker> cardinals;
    private final List<TickMarker> ticks;

    public CompassLayout(int headingDegrees, List<CardinalMarker> cardinals, List<TickMarker> ticks) {
        this.headingDegrees = headingDegrees;
        this.cardinals = List.copyOf(cardinals);
        this.ticks = List.copyOf(ticks);
    }

    public int headingDegrees() {
        return headingDegrees;
    }

    public List<CardinalMarker> cardinals() {
        return cardinals;
    }

    public List<TickMarker> ticks() {
        return ticks;
    }
}
