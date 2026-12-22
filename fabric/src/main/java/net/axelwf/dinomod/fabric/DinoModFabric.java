package net.axelwf.dinomod.fabric;

import net.axelwf.dinomod.DinoMod;
import net.fabricmc.api.ModInitializer;

public final class DinoModFabric implements ModInitializer {
    @Override
    public void onInitialize() {
        DinoMod.init();
    }
}
