package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.world.FallenTrunkFeature;
import net.axelwf.dinomod.world.RedwoodFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;

/** What grows and lies around in our land. How much of it is in {@code data/dinomod/worldgen/placed_feature}. */
public final class ModFeatures {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(DinoMod.MOD_ID, Registries.FEATURE);

    private ModFeatures() {
    }

    public static void register() {
        FEATURES.register("giant_redwood", RedwoodFeature::new);
        FEATURES.register("fallen_redwood", FallenTrunkFeature::new);
        FEATURES.register();
    }
}
