package dev.eldenringcompass.neoforge1201;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.mc1201.ClientTickHandler;
import dev.eldenringcompass.mc1201.CompassClientHolder;
import dev.eldenringcompass.mc1201.CompassHudRenderer;
import dev.eldenringcompass.mc1201.ConfigScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.ConfigScreenHandler;
import net.minecraftforge.client.event.RegisterGuiOverlaysEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.gui.overlay.VanillaGuiOverlay;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.fml.loading.FMLPaths;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.nio.file.Path;

/**
 * Legacy NeoForge 1.20.1 (47.1.x Forge-compatible fork) entrypoint.
 */
@Mod(EldenRingCompassCore.MOD_ID)
public final class EldenCraftCompassNeoForgeLegacy {
    private static final String CATEGORY = "key.category.eldenringcompass.general";
    private final CompassHudRenderer hudRenderer = new CompassHudRenderer();
    private KeyMapping openWaypointsKey;
    private KeyMapping quickWaypointKey;
    private KeyMapping openConfigKey;

    @SuppressWarnings("removal")
    public EldenCraftCompassNeoForgeLegacy() {
        if (FMLEnvironment.dist != Dist.CLIENT) {
            return;
        }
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

        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(this::registerGuiOverlays);
        modBus.addListener(this::registerKeyMappings);
        MinecraftForge.EVENT_BUS.addListener(this::onClientTick);

        ModLoadingContext.get().registerExtensionPoint(
            ConfigScreenHandler.ConfigScreenFactory.class,
            () -> new ConfigScreenHandler.ConfigScreenFactory(
                (mc, parent) -> new ConfigScreen(parent, core)
            )
        );
    }

    private void registerGuiOverlays(RegisterGuiOverlaysEvent event) {
        event.registerBelow(
            VanillaGuiOverlay.CHAT_PANEL.id(),
            "compass",
            (gui, graphics, partialTick, width, height) -> hudRenderer.renderHud(graphics, partialTick)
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

    private void onClientTick(TickEvent.ClientTickEvent event) {
        if (event.phase != TickEvent.Phase.END) {
            return;
        }
        ClientTickHandler.tick(Minecraft.getInstance(), CompassClientHolder.core(), openWaypointsKey, quickWaypointKey, openConfigKey);
    }
}
