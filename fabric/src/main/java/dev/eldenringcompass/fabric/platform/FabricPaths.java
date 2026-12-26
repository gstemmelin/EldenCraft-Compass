package dev.eldenringcompass.fabric.platform;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.platform.PlatformPaths;
import net.fabricmc.loader.api.FabricLoader;
import java.nio.file.Path;

public final class FabricPaths implements PlatformPaths {
    private final Path modConfigDir;

    public FabricPaths() {
        this.modConfigDir = FabricLoader.getInstance()
            .getConfigDir()
            .resolve(EldenRingCompassCore.MOD_ID);
    }

    @Override
    public Path modConfigDir() {
        return modConfigDir;
    }
}
