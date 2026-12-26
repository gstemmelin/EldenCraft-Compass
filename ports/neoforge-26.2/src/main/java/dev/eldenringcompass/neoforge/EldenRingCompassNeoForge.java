package dev.eldenringcompass.neoforge;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.platform.ModLogger;
import dev.eldenringcompass.core.platform.PlatformPaths;
import dev.eldenringcompass.core.waypoint.Waypoint;
import dev.eldenringcompass.core.waypoint.WaypointPalette;
import dev.eldenringcompass.neoforge.mc.CompassHudRenderer;
import dev.eldenringcompass.neoforge.mc.ConfigScreen;
import dev.eldenringcompass.neoforge.mc.FabricWorldContext;
import dev.eldenringcompass.neoforge.mc.WaypointEditScreen;
import dev.eldenringcompass.neoforge.mc.WaypointListScreen;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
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
public final class EldenRingCompassNeoForge {
    private static EldenRingCompassCore core;

    private static final KeyMapping.Category CATEGORY = new KeyMapping.Category(
        Identifier.fromNamespaceAndPath(EldenRingCompassCore.MOD_ID, "general")
    );
    private static KeyMapping openWaypointsKey;
    private static KeyMapping quickWaypointKey;
    private static KeyMapping openConfigKey;

    private static boolean wasPlayerAlive = true;
    private static String suppressDeathDim = null;
    private static BlockPos suppressDeathPos = null;

    public EldenRingCompassNeoForge(IEventBus modEventBus, ModContainer modContainer) {
        Logger slf4j = LoggerFactory.getLogger(EldenRingCompassCore.MOD_ID);
        Path configDir = FMLPaths.CONFIGDIR.get().resolve(EldenRingCompassCore.MOD_ID);

        PlatformPaths paths = () -> configDir;
        ModLogger logger = new ModLogger() {
            @Override public void info(String message) { slf4j.info(message); }
            @Override public void warn(String message) { slf4j.warn(message); }
            @Override public void error(String message, Throwable throwable) { slf4j.error(message, throwable); }
        };

        core = new EldenRingCompassCore(paths, logger);
        core.initialize();

        modEventBus.addListener(this::registerGuiLayers);
        modEventBus.addListener(this::registerKeyMappings);
        NeoForge.EVENT_BUS.addListener(this::onClientTick);

        modContainer.registerExtensionPoint(
            IConfigScreenFactory.class,
            (container, parent) -> new ConfigScreen(parent, core)
        );
    }

    public static EldenRingCompassCore core() {
        return core;
    }

    private void registerGuiLayers(RegisterGuiLayersEvent event) {
        event.registerBelow(
            VanillaGuiLayers.CHAT,
            Identifier.fromNamespaceAndPath(EldenRingCompassCore.MOD_ID, "compass"),
            new CompassHudRenderer()
        );
    }

    private void registerKeyMappings(RegisterKeyMappingsEvent event) {
        event.registerCategory(CATEGORY);
        openWaypointsKey = new KeyMapping("key.eldenringcompass.waypoints", InputConstants.Type.KEYSYM, InputConstants.KEY_B, CATEGORY);
        quickWaypointKey = new KeyMapping("key.eldenringcompass.quick_waypoint", InputConstants.Type.KEYSYM, InputConstants.KEY_N, CATEGORY);
        openConfigKey = new KeyMapping("key.eldenringcompass.config", InputConstants.Type.KEYSYM, InputConstants.KEY_O, CATEGORY);
        event.register(openWaypointsKey);
        event.register(quickWaypointKey);
        event.register(openConfigKey);
    }

    private void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc == null || core == null || openWaypointsKey == null) {
            return;
        }
        FabricWorldContext world = FabricWorldContext.get();
        if (!world.isInWorld()) {
            core.waypoints().syncWorld(null);
            wasPlayerAlive = true;
            suppressDeathDim = null;
            suppressDeathPos = null;
            while (openWaypointsKey.consumeClick()) {}
            while (quickWaypointKey.consumeClick()) {}
            while (openConfigKey.consumeClick()) {}
            return;
        }

        world.worldKey().ifPresent(key -> core.waypoints().syncWorld(key));
        handleDeathWaypointLifecycle(mc);

        while (openWaypointsKey.consumeClick()) {
            mc.gui.setScreen(new WaypointListScreen(mc.gui.screen(), core));
        }
        while (quickWaypointKey.consumeClick()) {
            if (mc.player != null && mc.level != null) {
                String dimension = mc.level.dimension().identifier().toString();
                BlockPos pos = mc.player.blockPosition();
                String defaultName = core.waypoints().nextDefaultName(
                    dimension,
                    Component.translatable("waypoint.eldenringcompass.default_prefix").getString()
                );
                Waypoint draft = Waypoint.create(defaultName, pos.getX(), pos.getY(), pos.getZ(), dimension, WaypointPalette.DEFAULT_COLOR, "", true);
                mc.gui.setScreen(new WaypointEditScreen(mc.gui.screen(), core, draft, true));
            }
        }
        while (openConfigKey.consumeClick()) {
            mc.gui.setScreen(new ConfigScreen(mc.gui.screen(), core));
        }
    }

    private void handleDeathWaypointLifecycle(Minecraft mc) {
        if (mc.player == null || mc.level == null) {
            return;
        }
        String dimension = mc.level.dimension().identifier().toString();
        boolean isAlive = !mc.player.isDeadOrDying() && mc.player.getHealth() > 0.0f;

        if (!isAlive) {
            if (wasPlayerAlive && core.settings().deathWaypointEnabled) {
                BlockPos deathPos = mc.player.blockPosition();
                String name = Component.translatable("waypoint.eldenringcompass.death_name").getString();
                core.waypoints().add(Waypoint.createDeath(name, deathPos.getX(), deathPos.getY(), deathPos.getZ(), dimension));
                suppressDeathDim = dimension;
                suppressDeathPos = deathPos;
            }
            wasPlayerAlive = false;
            return;
        }

        wasPlayerAlive = true;
        if (!core.settings().autoRemoveDeathWaypoint) {
            return;
        }

        BlockPos playerPos = mc.player.blockPosition();
        if (suppressDeathPos != null) {
            boolean sameBlock = dimension.equals(suppressDeathDim)
                && playerPos.getX() == suppressDeathPos.getX()
                && playerPos.getZ() == suppressDeathPos.getZ()
                && (playerPos.getY() == suppressDeathPos.getY() || playerPos.getY() == suppressDeathPos.getY() + 1);
            if (sameBlock) {
                return;
            }
            suppressDeathDim = null;
            suppressDeathPos = null;
        }

        int removed = core.waypoints().removeDeathWaypointsAtBlock(dimension, playerPos.getX(), playerPos.getY(), playerPos.getZ());
        if (removed > 0) {
            mc.player.sendOverlayMessage(Component.translatable("msg.eldenringcompass.death_wp_removed"));
        }
    }
}
