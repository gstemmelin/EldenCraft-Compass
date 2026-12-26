package dev.eldenringcompass.mc1201;

import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.waypoint.Waypoint;
import dev.eldenringcompass.core.waypoint.WaypointPalette;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/**
 * Shared client tick logic for all 1.21.1 loaders (keybind dispatch + death waypoint lifecycle).
 */
public final class ClientTickHandler {
    private static boolean wasPlayerAlive = true;
    private static String suppressDeathDim = null;
    private static BlockPos suppressDeathPos = null;

    private ClientTickHandler() {}

    public static void tick(
        Minecraft mc,
        EldenRingCompassCore core,
        KeyMapping openWaypointsKey,
        KeyMapping quickWaypointKey,
        KeyMapping openConfigKey
    ) {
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
        handleDeathWaypointLifecycle(mc, core);

        while (openWaypointsKey.consumeClick()) {
            mc.setScreen(new WaypointListScreen(mc.screen, core));
        }
        while (quickWaypointKey.consumeClick()) {
            if (mc.player != null && mc.level != null) {
                String dimension = mc.level.dimension().location().toString();
                BlockPos pos = mc.player.blockPosition();
                String defaultName = core.waypoints().nextDefaultName(
                    dimension,
                    Component.translatable("waypoint.eldenringcompass.default_prefix").getString()
                );
                Waypoint draft = Waypoint.create(
                    defaultName, pos.getX(), pos.getY(), pos.getZ(),
                    dimension, WaypointPalette.DEFAULT_COLOR, "", true
                );
                mc.setScreen(new WaypointEditScreen(mc.screen, core, draft, true));
            }
        }
        while (openConfigKey.consumeClick()) {
            mc.setScreen(new ConfigScreen(mc.screen, core));
        }
    }

    private static void handleDeathWaypointLifecycle(Minecraft mc, EldenRingCompassCore core) {
        if (mc.player == null || mc.level == null) {
            return;
        }
        String dimension = mc.level.dimension().location().toString();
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
            mc.player.displayClientMessage(Component.translatable("msg.eldenringcompass.death_wp_removed"), true);
        }
    }
}
