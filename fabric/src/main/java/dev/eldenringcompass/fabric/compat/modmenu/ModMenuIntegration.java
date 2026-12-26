package dev.eldenringcompass.fabric.compat.modmenu;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.eldenringcompass.fabric.EldenRingCompassClient;
import dev.eldenringcompass.fabric.mc.ConfigScreen;

/**
 * Optional Mod Menu integration exposing the in-game configuration screen.
 */
public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new ConfigScreen(parent, EldenRingCompassClient.core());
    }
}
