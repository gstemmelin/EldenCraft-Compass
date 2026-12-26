package dev.eldenringcompass.core.config;

/**
 * Resolved screen-space bounding box of the compass bar after applying anchor, offset, and scale.
 */
public record HudRect(int x, int y, int width, int height) {
    public int right() {
        return x + width;
    }

    public int bottom() {
        return y + height;
    }

    public boolean contains(double px, double py) {
        return px >= x && px <= right() && py >= y && py <= bottom();
    }
}
