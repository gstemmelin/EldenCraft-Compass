package dev.eldenringcompass.core.compass;

/**
 * The 8 cardinal and intercardinal directions using Minecraft's yaw convention:
 * South (+Z) = 0, West (-X) = 90, North (-Z) = 180, East (+X) = 270.
 */
public enum CardinalDirection {
    N("n", 180.0, true),
    NE("ne", 225.0, false),
    E("e", 270.0, true),
    SE("se", 315.0, false),
    S("s", 0.0, true),
    SW("sw", 45.0, false),
    W("w", 90.0, true),
    NW("nw", 135.0, false);

    private final String id;
    private final double minecraftYaw;
    private final boolean major;
    private final String translationKey;

    CardinalDirection(String id, double minecraftYaw, boolean major) {
        this.id = id;
        this.minecraftYaw = minecraftYaw;
        this.major = major;
        this.translationKey = "direction.eldenringcompass." + id;
    }

    public String id() {
        return id;
    }

    public double minecraftYaw() {
        return minecraftYaw;
    }

    public boolean isMajor() {
        return major;
    }

    public String translationKey() {
        return translationKey;
    }
}
