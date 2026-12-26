package dev.eldenringcompass.neoforge.mc;

import dev.eldenringcompass.core.platform.WorldContext;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.world.level.storage.LevelResource;
import java.nio.file.Path;
import java.util.Optional;

/**
 * Resolves the active world/server key and dimension ID from Minecraft 26.2 client state.
 */
public final class FabricWorldContext implements WorldContext {
    private static final FabricWorldContext INSTANCE = new FabricWorldContext();

    private FabricWorldContext() {}

    public static FabricWorldContext get() {
        return INSTANCE;
    }

    @Override
    public boolean isInWorld() {
        Minecraft mc = Minecraft.getInstance();
        return mc.player != null && mc.level != null;
    }

    @Override
    public Optional<String> worldKey() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return Optional.empty();
        }
        IntegratedServer server = mc.getSingleplayerServer();
        if (server != null) {
            Path root = server.getWorldPath(LevelResource.ROOT);
            Path fileName = root.normalize().getFileName();
            String name = fileName != null ? fileName.toString() : "singleplayer";
            return Optional.of("sp_" + name);
        }
        ServerData data = mc.getCurrentServer();
        if (data != null && data.ip != null && !data.ip.isBlank()) {
            return Optional.of("mp_" + data.ip);
        }
        return Optional.of("unknown_world");
    }

    @Override
    public Optional<String> dimensionId() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) {
            return Optional.empty();
        }
        return Optional.of(mc.level.dimension().identifier().toString());
    }
}
