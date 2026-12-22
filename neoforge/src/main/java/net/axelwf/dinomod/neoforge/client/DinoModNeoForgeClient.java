package net.axelwf.dinomod.neoforge.client;

import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.DinoModClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.fml.common.Mod;

/** Runs at construction: renderers are registered before client setup. */
@Mod(value = DinoMod.MOD_ID, dist = Dist.CLIENT)
public final class DinoModNeoForgeClient {
    public DinoModNeoForgeClient() {
        DinoModClient.init();
    }
}
