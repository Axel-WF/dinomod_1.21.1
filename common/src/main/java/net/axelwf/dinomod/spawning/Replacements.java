package net.axelwf.dinomod.spawning;

import dev.architectury.hooks.level.biome.SpawnProperties;
import dev.architectury.registry.level.biome.BiomeModifications;
import dev.architectury.registry.level.entity.SpawnPlacementsRegistry;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.biome.MobSpawnSettings.SpawnerData;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Remade animals come where vanilla would put the ones whose place they take. While vanilla's own spawning is on they do that in vanilla's way:
 * every biome that lists the old animal lists the new one instead. When it is off, nobody reads those lists, and {@link DinosaurSpawner} brings
 * them by their {@link SpawnRule}. Old ones that exist already, or come from spawn eggs and commands, stay what they are.
 */
public final class Replacements {
    /** Animals need more light than this. */
    private static final int DARK = 8;
    private static final List<Replacement<?>> ALL = List.of(
        new Replacement<>(EntityType.CHICKEN, ModEntityTypes.DODO, 3, 5, List.of(Biomes.BEACH), 8));

    private Replacements() {
    }

    public static void register() {
        ALL.forEach(Replacements::register);
    }

    private static <T extends Animal> void register(Replacement<T> replacement) {
        SpawnPlacementsRegistry.register(replacement.animal(), SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Replacements::mayStand);
        BiomeModifications.replaceProperties((biome, properties) -> {
            SpawnProperties.Mutable spawns = properties.getSpawnProperties();
            List<SpawnerData> old = new ArrayList<>();
            spawns.removeSpawns((category, data) -> data.type == replacement.old() && old.add(data));
            old.forEach(data -> spawns.addSpawn(MobCategory.CREATURE, replacement.entry(data.getWeight().asInt())));
            if (biome.getKey().filter(key -> replacement.more().stream().anyMatch(more -> more.location().equals(key))).isPresent()) {
                spawns.addSpawn(MobCategory.CREATURE, replacement.entry(replacement.moreWeight()));
            }
        });
    }

    /** Vanilla's animals only stand on grass, and these also on beaches. */
    private static boolean mayStand(EntityType<? extends Animal> type, ServerLevelAccessor level, MobSpawnType reason, BlockPos pos, RandomSource random) {
        return level.getBlockState(pos.below()).is(ModTags.DINOSAURS_APPEAR_ON) && (MobSpawnType.ignoresLightRequirements(reason) || level.getRawBrightness(pos, 0) > DARK);
    }

    /** For everything that makes one of them without asking the biome, like zombies that want to ride one. */
    public static EntityType<?> insteadOf(EntityType<?> type, Level level) {
        if (level.dimension() == Level.OVERWORLD) {
            for (Replacement<?> replacement : ALL) {
                if (replacement.old() == type) {
                    return replacement.animal().get();
                }
            }
        }
        return type;
    }

    /**
     * @param old the one of vanilla
     * @param animal extends it, or whoever wanted to have the old one gets into trouble
     * @param least how many come together
     * @param more biomes where the old one does not live
     * @param moreWeight how common it is there, compared to the other animals
     */
    private record Replacement<T extends Animal>(EntityType<?> old, Supplier<EntityType<T>> animal, int least, int most, List<ResourceKey<Biome>> more, int moreWeight) {
        SpawnerData entry(int weight) {
            return new SpawnerData(animal.get(), weight, least, most);
        }
    }
}
