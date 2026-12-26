package dev.eldenringcompass.neoforge1211;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.mc1211.ClientTickHandler;
import dev.eldenringcompass.mc1211.CompassClientHolder;
import dev.eldenringcompass.mc1211.CompassHudRenderer;
import dev.eldenringcompass.mc1211.ConfigScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.loading.FMLPaths;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.nio.file.Path;

@Mod(value = EldenRingCompassCore.MOD_ID, dist = Dist.CLIENT)
public final class EldenCraftCompassNeoForge {
    private static final String CATEGORY = "key.category.eldenringcompass.general";
    private final CompassHudRenderer hudRenderer = new CompassHudRenderer();
    private KeyMapping openWaypointsKey;
    private KeyMapping quickWaypointKey;
    private KeyMapping openConfigKey;

    public EldenCraftCompassNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Logger slf4j = LoggerFactory.getLogger(EldenRingCompassCore.MOD_ID);
        Path configDir = FMLPaths.CONFIGDIR.get().resolve(EldenRingCompassCore.MOD_ID);
        ModLogger logger = new ModLogger() {
            @Override public void info(String m) { slf4j.info(m); }
            @Override public void warn(String m) { slf4j.warn(m); }
            @Override public void error(String m, Throwable t) { slf4j.error(m, t); }
        };
        EldenRingCompassCore core = new EldenRingCompassCore(() -> configDir, logger);
        core.initialize();
        CompassClientHolder.setCore(core);

        modEventBus.addListener(this::registerGuiLayers);
        modEventBus.addListener(this::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);

        modContainer.registerExtensionPoint(
            IConfigScreenFactory.class,
            (container, parent) -> new ConfigScreen(parent, core)
        );
    }

    private void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(
            VanillaGuiLayers.CHAT,
            ResourceLocation.fromNamespaceAndPath(EldenRingCompassCore.MOD_ID, "compass"),
            hudRenderer::renderHud
        );
    }

    private void registerKeyMappings(RegisterKeyMappingsEvent event) {
        openWaypointsKey = new KeyMapping("key.eldenringcompass.waypoints", InputConstants.Type.KEYSYM, InputConstants.KEY_B, CATEGORY);
        quickWaypointKey = new KeyMapping("key.eldenringcompass.quick_waypoint", InputConstants.Type.KEYSYM, InputConstants.KEY_N, CATEGORY);
        openConfigKey = new KeyMapping("key.eldenringcompass.config", InputConstants.Type.KEYSYM, InputConstants.KEY_O, CATEGORY);
        event.register(openWaypointsKey);
        event.register(quickWaypointKey);
        event.register(openConfigKey);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        ClientTickHandler.tick(Minecraft.getInstance(), CompassClientHolder.core(), openWaypointsKey, quickWaypointKey, openConfigKey);
    }
}
