package dev.eldenringcompass.core.config;

/**
 * Screen anchor points ensuring the compass HUD preserves its relative position
 * across resolution and GUI scale changes.
 */
public enum HudAnchor {
    TOP_LEFT("top_left", 0.0, 0.0),
    TOP_CENTER("top_center", 0.5, 0.0),
    TOP_RIGHT("top_right", 1.0, 0.0),
    MIDDLE_LEFT("middle_left", 0.0, 0.5),
    CENTER("center", 0.5, 0.5),
    MIDDLE_RIGHT("middle_right", 1.0, 0.5),
    BOTTOM_LEFT("bottom_left", 0.0, 1.0),
    BOTTOM_CENTER("bottom_center", 0.5, 1.0),
    BOTTOM_RIGHT("bottom_right", 1.0, 1.0);

    private final String id;
    private final double factorX;
    private final double factorY;
    private final String translationKey;

    HudAnchor(String id, double factorX, double factorY) {
        this.id = id;
        this.factorX = factorX;
        this.factorY = factorY;
        this.translationKey = "anchor.eldenringcompass." + id;
    }

    public String id() {
        return id;
    }

    public String translationKey() {
        return translationKey;
    }

    public int resolveX(int screenWidth, int elementWidth, int offsetX) {
        return (int) Math.round((screenWidth - elementWidth) * factorX) + offsetX;
    }

    public int resolveY(int screenHeight, int elementHeight, int offsetY) {
        return (int) Math.round((screenHeight - elementHeight) * factorY) + offsetY;
    }

    public int offsetXFromScreen(int screenWidth, int elementWidth, int screenX) {
        return screenX - (int) Math.round((screenWidth - elementWidth) * factorX);
    }

    public int offsetYFromScreen(int screenHeight, int elementHeight, int screenY) {
        return screenY - (int) Math.round((screenHeight - elementHeight) * factorY);
    }

    public HudAnchor next() {
        HudAnchor[] values = values();
        return values[(ordinal() + 1) % values.length];
    }
}
