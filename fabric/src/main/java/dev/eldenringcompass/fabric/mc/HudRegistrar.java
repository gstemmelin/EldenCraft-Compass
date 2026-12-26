package dev.eldenringcompass.fabric.mc;

import dev.eldenringcompass.core.EldenRingCompassCore;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.resources.Identifier;

/**
 * Registers client HUD elements via Fabric's {@link HudElementRegistry}.
 */
public final class HudRegistrar {
    public static final Identifier COMPASS_HUD_ID =
        Identifier.fromNamespaceAndPath(EldenRingCompassCore.MOD_ID, "compass");

    private HudRegistrar() {}

    public static void register() {
        HudElementRegistry.attachElementBefore(
            VanillaHudElements.CHAT,
            COMPASS_HUD_ID,
            new CompassHudRenderer()
        );
    }
}
