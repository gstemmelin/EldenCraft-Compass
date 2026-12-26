package dev.eldenringcompass.fabric;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.fabric.platform.FabricLogger;
import dev.eldenringcompass.fabric.platform.FabricPaths;
import net.fabricmc.api.ClientModInitializer;

public final class EldenRingCompassClient implements ClientModInitializer {
    private static EldenRingCompassCore core;

    @Override
    public void onInitializeClient() {
        core = new EldenRingCompassCore(
            new FabricPaths(),
            new FabricLogger(EldenRingCompassCore.MOD_ID)
        );
        core.initialize();
    }

    public static EldenRingCompassCore core() {
        return core;
    }
}
