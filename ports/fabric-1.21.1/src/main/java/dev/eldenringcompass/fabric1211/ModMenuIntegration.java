package dev.eldenringcompass.fabric1211;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import dev.eldenringcompass.mc1211.CompassClientHolder;
import dev.eldenringcompass.mc1211.ConfigScreen;

public final class ModMenuIntegration implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new ConfigScreen(parent, CompassClientHolder.core());
    }
}
