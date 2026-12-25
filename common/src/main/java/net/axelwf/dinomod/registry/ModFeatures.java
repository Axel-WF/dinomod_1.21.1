package net.axelwf.dinomod.registry;

import dev.architectury.registry.registries.DeferredRegister;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.world.FallenTrunkFeature;
import net.axelwf.dinomod.world.GiantTreeFeature;
import net.axelwf.dinomod.world.PoolFeature;
import net.axelwf.dinomod.world.SkeletonFeature;
import net.axelwf.dinomod.world.VolcanoFeature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.levelgen.feature.Feature;

/** What grows and lies around in our land. How much of it is in {@code data/dinomod/worldgen/placed_feature}. */
public final class ModFeatures {
    private static final DeferredRegister<Feature<?>> FEATURES = DeferredRegister.create(DinoMod.MOD_ID, Registries.FEATURE);

    private ModFeatures() {
    }

    public static void register() {
        FEATURES.register("giant_tree", GiantTreeFeature::new);
        FEATURES.register("fallen_trunk", FallenTrunkFeature::new);
        FEATURES.register("pool", PoolFeature::new);
        FEATURES.register("volcano", VolcanoFeature::new);
        FEATURES.register("skeleton", SkeletonFeature::new);
        FEATURES.register();
    }
}
