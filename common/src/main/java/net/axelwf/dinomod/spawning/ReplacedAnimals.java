package net.axelwf.dinomod.spawning;

import dev.architectury.registry.level.biome.BiomeModifications;
import java.util.Set;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/**
 * Vanilla animals of which we have a better one, like the dodo for the chicken. They no longer appear by themselves in the Overworld, also not
 * while vanilla's mobs are on. Ours come from the {@link DinosaurSpawner} like everybody else. Those that exist already, and those from spawn
 * eggs, commands and breeding, stay what they are.
 */
public final class ReplacedAnimals {
    private static final Set<EntityType<?>> ALL = Set.of(EntityType.CHICKEN, EntityType.COW, EntityType.PIG, EntityType.SHEEP, EntityType.RABBIT,
        EntityType.COD, EntityType.SALMON, EntityType.TROPICAL_FISH, EntityType.PUFFERFISH);

    private ReplacedAnimals() {
    }

    public static void register() {
        BiomeModifications.replaceProperties(biome -> biome.hasTag(BiomeTags.IS_OVERWORLD),
            (biome, properties) -> properties.getSpawnProperties().removeSpawns((category, spawn) -> ALL.contains(spawn.type)));
    }

    /** For vanilla code that makes one without asking the biome. */
    public static boolean contains(EntityType<?> type, Level level) {
        return level.dimension() == Level.OVERWORLD && ALL.contains(type);
    }
}
