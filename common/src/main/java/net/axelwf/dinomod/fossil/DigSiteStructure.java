package net.axelwf.dinomod.fossil;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.nest.NestLand;
import net.axelwf.dinomod.nest.NestSpot;
import net.axelwf.dinomod.registry.ModStructures;
import net.axelwf.dinomod.world.Landmark;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.StructureType;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;

/**
 * A place where bones stick out of the ground, with something to brush. One file for each {@link DigLand} in {@code data/dinomod/worldgen/structure},
 * written by {@code world/dig_sites.py} in the tools folder. They look for a place like the nests do, and keep away from those.
 */
public final class DigSiteStructure extends Structure implements Landmark.Kind {
    public static final MapCodec<DigSiteStructure> CODEC = RecordCodecBuilder.mapCodec(site -> site.group(
        settingsCodec(site),
        DigLand.CODEC.fieldOf("land").forGetter(structure -> structure.land)
    ).apply(site, DigSiteStructure::new));
    /** How often it looks for another place when a nest could be next to the first one. */
    private static final int TRIES = 4;
    /** Between the middle of a site and the point of the grid of a nest, in blocks. The nest itself may be anywhere closer than that. */
    private static final int NEST_ROOM = NestLand.FARTHEST + 32;

    private final DigLand land;

    private DigSiteStructure(StructureSettings settings, DigLand land) {
        super(settings);
        this.land = land;
    }

    @Override
    public boolean isOutside() {
        return land != DigLand.CAVE;
    }

    @Override
    protected Optional<GenerationStub> findGenerationPoint(GenerationContext context) {
        NestLand around = new NestLand(context);
        for (int i = 0; i < TRIES; i++) {
            for (NestSpot spot : land.spots()) {
                NestSpot.Site site = spot.find(around, DigLand.RADIUS, context.random());
                if (site == null || !isRight(around.biome(site.home())) || isNearNest(context, site.nest())) {
                    continue;
                }
                BlockPos middle = isOutside() ? around.verify(site.nest()) : site.nest();
                if (middle != null) {
                    DigSitePiece piece = piece(around, middle, context.random());
                    return Optional.of(new GenerationStub(site.home(), pieces -> pieces.addPiece(piece)));
                }
            }
        }
        return Optional.empty();
    }

    /** Some biomes belong to several lands, like a snowy taiga. The first one gets them. */
    private boolean isRight(Holder<Biome> biome) {
        if (biome.is(DigLand.WITHOUT) && isOutside()) {
            return false;
        }
        for (DigLand other : DigLand.values()) {
            if (biome.is(other.biomes())) {
                return other == land;
            }
        }
        return land == DigLand.CAVE;
    }

    /** Whether there could be a nest there. Nobody knows that before both exist, but the points of their grid are known. */
    private boolean isNearNest(GenerationContext context, BlockPos place) {
        StructureSet nests = context.registryAccess().registryOrThrow(Registries.STRUCTURE_SET).get(ResourceKey.create(Registries.STRUCTURE_SET, DinoMod.id(isOutside() ? "nests" : "nests_in_caves")));
        if (nests == null || !(nests.placement() instanceof RandomSpreadStructurePlacement grid)) {
            return false;
        }
        ChunkPos chunk = new ChunkPos(place);
        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                BlockPos point = grid.getPotentialStructureChunk(context.seed(), chunk.x + x * grid.spacing(), chunk.z + z * grid.spacing()).getMiddleBlockPosition(0);
                if (Math.abs(point.getX() - place.getX()) < NEST_ROOM && Math.abs(point.getZ() - place.getZ()) < NEST_ROOM) {
                    return true;
                }
            }
        }
        return false;
    }

    /** It looks down the slope, or to the water. On flat ground to anywhere. */
    private DigSitePiece piece(NestLand around, BlockPos middle, RandomSource random) {
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        if (!isOutside()) {
            return new DigSitePiece(land, middle, way, 0.0F);
        }
        Direction down = way;
        int lowest = around.ground(middle).getY();
        for (int turn = 0; turn < 4; turn++) {
            int height = around.ground(middle.relative(way, DigSitePiece.REACH - 4)).getY();
            if (height < lowest) {
                lowest = height;
                down = way;
            }
            way = way.getClockWise();
        }
        int reach = (int) DigLand.RADIUS;
        float fall = (around.ground(middle.relative(down, -reach)).getY() - around.ground(middle.relative(down, reach)).getY()) / (2.0F * reach);
        return new DigSitePiece(land, middle, down, Math.clamp(fall, 0.0F, 1.0F));
    }

    @Override
    public StructureType<?> type() {
        return ModStructures.DIG_SITE.get();
    }
}
