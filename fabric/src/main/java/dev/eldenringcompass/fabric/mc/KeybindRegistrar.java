package dev.eldenringcompass.fabric.mc;

import com.mojang.blaze3d.platform.InputConstants;
import dev.eldenringcompass.core.EldenRingCompassCore;
import dev.eldenringcompass.core.waypoint.Waypoint;
import dev.eldenringcompass.core.waypoint.WaypointPalette;
import dev.eldenringcompass.fabric.EldenRingCompassClient;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

/**
 * Registers rebindable client key mappings using Minecraft's {@link InputConstants}
 * (no direct GLFW imports, ready for SDL3 in Minecraft 26.3+).
 */
public final class KeybindRegistrar {
    private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(
        Identifier.fromNamespaceAndPath(EldenRingCompassCore.MOD_ID, "general")
    );

    private static KeyMapping openWaypointsKey;
    private static KeyMapping quickWaypointKey;
    private static KeyMapping toggleDegreesKey;
    private static KeyMapping openConfigKey;

    private static boolean wasPlayerAlive = true;
    private static String suppressDeathDim = null;
    private static BlockPos suppressDeathPos = null;

    private KeybindRegistrar() {}

    public static void register() {
        openWaypointsKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.eldenringcompass.waypoints",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_B,
            CATEGORY
        ));

        quickWaypointKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.eldenringcompass.quick_waypoint",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_N,
            CATEGORY
        ));

        toggleDegreesKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.eldenringcompass.toggle_degrees",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_J,
            CATEGORY
        ));

        openConfigKey = KeyMappingHelper.registerKeyMapping(new KeyMapping(
            "key.eldenringcompass.config",
            InputConstants.Type.KEYSYM,
            InputConstants.KEY_O,
            CATEGORY
        ));

        ClientTickEvents.END_CLIENT_TICK.register(KeybindRegistrar::handleTick);
    }

    private static void handleTick(Minecraft mc) {
        EldenRingCompassCore core = EldenRingCompassClient.core();
        if (core == null) {
            return;
        }

        FabricWorldContext world = FabricWorldContext.get();
        if (!world.isInWorld()) {
            core.waypoints().syncWorld(null);
            wasPlayerAlive = true;
            suppressDeathDim = null;
            suppressDeathPos = null;
            // Drain pending clicks so they do not fire upon joining a world
            while (openWaypointsKey.consumeClick()) {}
            while (quickWaypointKey.consumeClick()) {}
            while (toggleDegreesKey.consumeClick()) {}
            while (openConfigKey.consumeClick()) {}
            return;
        }

        world.worldKey().ifPresent(key -> core.waypoints().syncWorld(key));
        handleDeathWaypointLifecycle(mc, core);

        while (openWaypointsKey.consumeClick()) {
            mc.gui.setScreen(new WaypointListScreen(mc.gui.screen(), core));
        }

        while (quickWaypointKey.consumeClick()) {
            openQuickWaypointScreen(mc, core);
        }

        while (toggleDegreesKey.consumeClick()) {
            boolean next = !core.settings().showHeadingDegrees;
            core.settings().showHeadingDegrees = next;
            core.saveSettings();
            if (mc.player != null) {
                Component msg = Component.translatable(
                    next ? "msg.eldenringcompass.degrees_on" : "msg.eldenringcompass.degrees_off"
                );
                mc.player.sendOverlayMessage(msg);
            }
        }

        while (openConfigKey.consumeClick()) {
            mc.gui.setScreen(new ConfigScreen(mc.gui.screen(), core));
        }
    }

    private static void handleDeathWaypointLifecycle(Minecraft mc, EldenRingCompassCore core) {
        if (mc.player == null || mc.level == null) {
            return;
        }
        String dimension = mc.level.dimension().identifier().toString();
        boolean isAlive = !mc.player.isDeadOrDying() && mc.player.getHealth() > 0.0f;

        if (!isAlive) {
            if (wasPlayerAlive && core.settings().deathWaypointEnabled) {
                BlockPos deathPos = mc.player.blockPosition();
                String name = Component.translatable("waypoint.eldenringcompass.death_name").getString();
                Waypoint deathWp = Waypoint.createDeath(
                    name,
                    deathPos.getX(),
                    deathPos.getY(),
                    deathPos.getZ(),
                    dimension
                );
                core.waypoints().add(deathWp);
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
                // Wait until the player moves away once before auto-clearing (e.g. if respawned on the same block)
                return;
            }
            suppressDeathDim = null;
            suppressDeathPos = null;
        }

        int removed = core.waypoints().removeDeathWaypointsAtBlock(
            dimension,
            playerPos.getX(),
            playerPos.getY(),
            playerPos.getZ()
        );
        if (removed > 0) {
            mc.player.sendOverlayMessage(Component.translatable("msg.eldenringcompass.death_wp_removed"));
        }
    }

    private static void openQuickWaypointScreen(Minecraft mc, EldenRingCompassCore core) {
        if (mc.player == null || mc.level == null) {
            return;
        }
        String dimension = mc.level.dimension().identifier().toString();
        BlockPos pos = mc.player.blockPosition();
        String defaultName = core.waypoints().nextDefaultName(
            dimension,
            Component.translatable("waypoint.eldenringcompass.default_prefix").getString()
        );
        Waypoint draft = Waypoint.create(
            defaultName,
            pos.getX(),
            pos.getY(),
            pos.getZ(),
            dimension,
            WaypointPalette.DEFAULT_COLOR,
            "",
            true
        );
        mc.gui.setScreen(new WaypointEditScreen(mc.gui.screen(), core, draft, true));
    }
}
