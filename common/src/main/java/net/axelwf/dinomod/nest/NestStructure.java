package net.axelwf.dinomod.nest;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.registry.ModStructures;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.levelgen.structure.StructureType;

/**
 * The wild nest of a species. One file each in {@code data/dinomod/worldgen/structure}, written by {@code world/nests.py} in the tools folder.
 * All of them share the grid in {@code worldgen/structure_set/nests}, so there is never one right next to another.
 */
public final class NestStructure extends Structure {
    public static final MapCodec<NestStructure> CODEC = RecordCodecBuilder.mapCodec(nest -> nest.group(
        settingsCodec(nest),
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().validate(type -> eggs(type) == null ? DataResult.error(() -> type + " lays no eggs") : DataResult.success(type))
            .fieldOf("species").forGetter(NestStructure::species),
        NestSpot.CODEC.fieldOf("spot").forGetter(structure -> structure.spot),
        ExtraCodecs.intRange(0, WildNest.MOST_OTHERS).fieldOf("fewest_others").forGetter(structure -> structure.fewest),
        ExtraCodecs.intRange(0, WildNest.MOST_OTHERS).fieldOf("most_others").forGetter(structure -> structure.most),
        Codec.floatRange(0.0F, 1.0F).optionalFieldOf("chance", 1.0F).forGetter(structure -> structure.chance)
    ).apply(nest, NestStructure::new));

    private final EntityType<?> species;
    private final NestSpot spot;
    private final int fewest;
    private final int most;
    private final float chance;

    /**
     * @param fewest how many live there at least, on top of the two parents
     * @param most the same at most
     * @param chance that there is one at all where it could be. The weight alone does not make a species rare where nobody else nests
     */
    private NestStructure(StructureSettings settings, EntityType<?> species, NestSpot spot, int fewest, int most, float chance) {
        super(settings);
        this.species = species;
        this.spot = spot;
        this.fewest = fewest;
        this.most = Math.max(most, fewest);
        this.chance = chance;
    }

    private static EggTraits eggs(EntityType<?> type) {
        DinosaurSpecies known = DinosaurSpecies.of(type);
        return known == null ? null : known.eggs();
    }

    public EntityType<?> species() {
        return species;
    }

    /**
     * Whether there is a nest on the surface close to this place in new land, or will be. For everything big that would grow over it.
     *
     * @param room from the middle of the nest, in blocks
     */
    public static boolean isNear(WorldGenLevel level, BlockPos place, int room) {
        if (!(level instanceof WorldGenRegion region)) {
            return false;
        }
        StructureManager structures = region.getLevel().structureManager().forWorldGenRegion(region);
        ChunkPos middle = new ChunkPos(place);
        for (int x = middle.x - 1; x <= middle.x + 1; x++) {
            for (int z = middle.z - 1; z <= middle.z + 1; z++) {
                for (StructureStart start : structures.startsForStructure(new ChunkPos(x, z), structure -> structure instanceof NestStructure nest && nest.spot.isOutside())) {
                    if (start.getPieces().getFirst() instanceof NestPiece piece && piece.nest().atY(place.getY()).closerThan(place, room)) {
                        return true;
                    }
                }
            }
        }
        return false;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        if (context.random().nextFloat() >= chance) {
            return Optional.empty();
        }
        NestLand land = new NestLand(context);
        EggTraits.Size size = eggs(species).size();
        NestSpot.Site site = spot.find(land, NestBlock.radius(size), context.random());
        BlockPos nest = site == null ? null : spot.isOutside() ? land.verify(site.nest()) : site.nest();
        if (nest == null) {
            return Optional.empty();
        }
        int family = 2 + context.random().nextIntBetweenInclusive(fewest, most);
        return Optional.of(new GenerationStub(site.home(), pieces -> pieces.addPiece(new NestPiece(species, spot, NestScenery.of(land.biome(site.home())), nest, family))));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.NEST.get();
    }
}
