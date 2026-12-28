package net.axelwf.dinomod.world;

import dev.architectury.registry.level.biome.BiomeModifications;
import net.axelwf.dinomod.DinoMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BiomeTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.GenerationStep;
import net.minecraft.world.level.levelgen.placement.PlacedFeature;

/** Puts amber into the ground of every Overworld, also of other mods. There is more of it where forests stand. How much is in {@code data/dinomod/worldgen/placed_feature}. */
public final class AmberOre {
    private static final ResourceKey<PlacedFeature> ANYWHERE = ResourceKey.create(Registries.PLACED_FEATURE, DinoMod.id("amber_ore"));
    private static final ResourceKey<PlacedFeature> FOREST = ResourceKey.create(Registries.PLACED_FEATURE, DinoMod.id("amber_ore_forest"));
    private static final TagKey<Biome> HAS_MUCH = TagKey.create(Registries.BIOME, DinoMod.id("has_much_amber"));

    private AmberOre() {
    }

    public static void register() {
        BiomeModifications.addProperties(biome -> biome.hasTag(BiomeTags.IS_OVERWORLD), (biome, properties) -> properties.getGenerationProperties().addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, ANYWHERE));
        BiomeModifications.addProperties(biome -> biome.hasTag(HAS_MUCH), (biome, properties) -> properties.getGenerationProperties().addFeature(GenerationStep.Decoration.UNDERGROUND_ORES, FOREST));
    }
}
