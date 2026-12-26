package dev.eldenringcompass.core.platform;

import java.util.Optional;

/**
 * Snapshot of the active player/world context provided by the Minecraft adapter layer.
 */
public interface WorldContext {
    /**
     * Returns true when a player is loaded inside a world (singleplayer or multiplayer).
     */
    boolean isInWorld();

    /**
     * Returns a filesystem-safe identifier scoped to the current world or server,
     * e.g. {@code sp_<level_folder>} or {@code mp_<host_port>}.
     */
    Optional<String> worldKey();

    /**
     * Returns the current dimension identifier string (e.g. {@code minecraft:overworld}).
     */
    Optional<String> dimensionId();
}
