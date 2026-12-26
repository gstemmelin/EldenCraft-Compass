package dev.eldenringcompass.fabric1211;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.mc1211.ClientTickHandler;
import dev.eldenringcompass.mc1211.CompassClientHolder;
import dev.eldenringcompass.mc1211.CompassHudRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.nio.file.Path;

public final class EldenCraftCompassFabric implements ClientModInitializer {
    private static final String CATEGORY = "key.category.eldenringcompass.general";

    @Override
    public void onInitializeClient() {
        Logger slf4j = LoggerFactory.getLogger(EldenRingCompassCore.MOD_ID);
        Path configDir = FabricLoader.getInstance().getConfigDir().resolve(EldenRingCompassCore.MOD_ID);
        ModLogger logger = new ModLogger() {
            @Override public void info(String m) { slf4j.info(m); }
            @Override public void warn(String m) { slf4j.warn(m); }
            @Override public void error(String m, Throwable t) { slf4j.error(m, t); }
        };
        EldenRingCompassCore core = new EldenRingCompassCore(() -> configDir, logger);
        core.initialize();
        CompassClientHolder.setCore(core);

        CompassHudRenderer hudRenderer = new CompassHudRenderer();
        HudRenderCallback.EVENT.register(hudRenderer::renderHud);

        KeyMapping openWaypointsKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.eldenringcompass.waypoints", InputConstants.Type.KEYSYM, InputConstants.KEY_B, CATEGORY)
        );
        KeyMapping quickWaypointKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.eldenringcompass.quick_waypoint", InputConstants.Type.KEYSYM, InputConstants.KEY_N, CATEGORY)
        );
        KeyMapping openConfigKey = KeyBindingHelper.registerKeyBinding(
            new KeyMapping("key.eldenringcompass.config", InputConstants.Type.KEYSYM, InputConstants.KEY_O, CATEGORY)
        );

        ClientTickEvents.END_CLIENT_TICK.register(
            mc -> ClientTickHandler.tick(mc, core, openWaypointsKey, quickWaypointKey, openConfigKey)
        );
    }
}
