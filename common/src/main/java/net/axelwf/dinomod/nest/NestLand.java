package net.axelwf.dinomod.nest;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.QuartPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.NoiseColumn;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.DensityFunction;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.structure.Structure;
import org.jetbrains.annotations.Nullable;

/**
 * The land around a point of the grid, as the noise says it will be. Nothing of it exists yet.
 * <p>Vanilla can tell the height of a place, but it copies the whole formula of the terrain for each question. Here that would take 100 ms, so
 * this one asks the formula itself, and only at the corners of the cells in which vanilla computes the terrain. There the result is the same.
 */
public final class NestLand {
    /** How far a nest may be from its chunk. Vanilla only builds structures 8 chunks around where they start. */
    public static final int FARTHEST = 96;
    private static final int SIDES = 8;
    /** What there is around a nest that also has to be flat, in blocks. */
    private static final double MARGIN = 3.0;
    /** Between these heights it looks for caves, and that far below the surface. */
    private static final int LOWEST_CAVE = 0;
    private static final int HIGHEST_CAVE = 48;
    private static final int COVER = 14;
    private static final int HEADROOM = 4;
    /** Where the floor of a cave also has to be about as high, in blocks to each side. */
    private static final int CAVE_ROOM = 4;
    /** By how much the formula may be wrong for a place, in blocks. */
    private static final int ERROR = 3;
    /** No cave is as high as this, in blocks. */
    private static final int OPEN_SKY = 32;
    /** Width of a cell. */
    private static final int GRID = 4;

    private final Structure.GenerationContext context;
    private final BlockPos middle;
    private final Long2IntMap grounds = new Long2IntOpenHashMap();
    /** Positive where there is rock. Null in worlds without noise. */
    private final @Nullable DensityFunction density;
    private final int cellHeight;
    private int lastCell;

    public NestLand(Structure.GenerationContext context) {
        this.context = context;
        this.middle = context.chunkPos().getMiddleBlockPosition(0);
        this.density = context.chunkGenerator() instanceof NoiseBasedChunkGenerator ? context.randomState().router().finalDensity() : null;
        this.cellHeight = context.chunkGenerator() instanceof NoiseBasedChunkGenerator noise ? noise.generatorSettings().value().noiseSettings().getCellHeight() : 1;
        this.lastCell = Math.floorDiv(seaLevel(), cellHeight);
    }

    public int seaLevel() {
        return context.chunkGenerator().getSeaLevel();
    }

    /** At the height of the sea. */
    BlockPos random(RandomSource random, int distance) {
        return snap(middle.getX() + random.nextIntBetweenInclusive(-distance, distance), seaLevel(), middle.getZ() + random.nextIntBetweenInclusive(-distance, distance));
    }

    /** To the next corner of a cell. */
    private static BlockPos snap(int x, int y, int z) {
        return new BlockPos(Math.floorDiv(x + GRID / 2, GRID) * GRID, y, Math.floorDiv(z + GRID / 2, GRID) * GRID);
    }

    boolean isNear(BlockPos place) {
        return Math.abs(place.getX() - middle.getX()) <= FARTHEST && Math.abs(place.getZ() - middle.getZ()) <= FARTHEST;
    }

    public Holder<Biome> biome(BlockPos place) {
        return context.biomeSource().getNoiseBiome(QuartPos.fromBlock(place.getX()), QuartPos.fromBlock(place.getY()), QuartPos.fromBlock(place.getZ()), context.randomState().sampler());
    }

    boolean isRightBiome(BlockPos place) {
        return context.validBiome().test(biome(place));
    }

    /** Right above the ground, also under water, at the next corner of a cell. */
    public BlockPos ground(int x, int z) {
        BlockPos corner = snap(x, 0, z);
        return corner.atY(grounds.computeIfAbsent(ChunkPos.asLong(corner.getX(), corner.getZ()), place -> density == null ? exactGround(corner) : surface(density, corner.getX(), corner.getZ())));
    }

    private int exactGround(BlockPos place) {
        return context.chunkGenerator().getBaseHeight(place.getX(), place.getZ(), Heightmap.Types.OCEAN_FLOOR_WG, context.heightAccessor(), context.randomState());
    }

    /**
     * Looks for the highest rock, starting where that was at the last place. Air right above that is not enough, because it could be a cave:
     * there has to be a lot of it.
     */
    private int surface(DensityFunction density, int x, int z) {
        int lowest = Math.floorDiv(context.heightAccessor().getMinBuildHeight(), cellHeight);
        int highest = Math.floorDiv(context.heightAccessor().getMaxBuildHeight(), cellHeight);
        int cell = Math.max(lastCell, Math.floorDiv(seaLevel(), cellHeight));
        double rock = density(density, x, cell, z);
        double air = rock;
        int open = 0;
        for (int above = cell + 1; above <= highest && open * cellHeight < OPEN_SKY; above++) {
            double here = density(density, x, above, z);
            if (here > 0.0) {
                cell = above;
                rock = here;
                open = 0;
            } else {
                air = open == 0 ? here : air;
                open++;
            }
        }
        while (rock <= 0.0 && cell > lowest) {
            air = rock;
            cell--;
            rock = density(density, x, cell, z);
        }
        lastCell = cell;
        // In between, vanilla draws a straight line. The first block without rock is where that gets to 0.
        return rock <= 0.0 ? cell * cellHeight : cell * cellHeight + Math.min(Mth.ceil(rock / (rock - air) * cellHeight), cellHeight);
    }

    private double density(DensityFunction density, int x, int cell, int z) {
        return density.compute(new DensityFunction.SinglePointContext(x, cell * cellHeight, z));
    }

    /** Asks vanilla whether there is water up to the height of the sea. As slow as the exact height. */
    public boolean hasWater(int x, int z) {
        BlockPos place = snap(x, seaLevel() - 1, z);
        return column(place).getBlock(place.getY()).getFluidState().is(FluidTags.WATER);
    }

    private NoiseColumn column(BlockPos place) {
        return context.chunkGenerator().getBaseColumn(place.getX(), place.getZ(), context.heightAccessor(), context.randomState());
    }

    /** Asks vanilla for the exact height. Null if this is not the place it seemed to be. */
    public @Nullable BlockPos verify(BlockPos place) {
        int height = density == null ? place.getY() : exactGround(place);
        return Math.abs(height - place.getY()) <= ERROR ? place.atY(height) : null;
    }

    public BlockPos ground(BlockPos place) {
        return ground(place.getX(), place.getZ());
    }

    /** Whether the ground is lower than the sea. Usually that means water, but now and then such places stay dry, see {@link #hasWater}. */
    public boolean isWater(int x, int z) {
        return ground(x, z).getY() < seaLevel();
    }

    /** The same, but not a hole that leads into a cave. Those are also lower than the sea. */
    boolean isOpenWater(int x, int z) {
        return isWater(x, z) && isWater(x + GRID, z) && isWater(x - GRID, z) && isWater(x, z + GRID) && isWater(x, z - GRID);
    }

    /** By how many blocks the ground goes up and down below a nest. */
    int unevenness(BlockPos place, double radius) {
        int low = place.getY();
        int high = low;
        for (int side = 0; side < SIDES; side++) {
            int height = around(place, side, radius + MARGIN).getY();
            low = Math.min(low, height);
            high = Math.max(high, height);
        }
        return high - low;
    }

    boolean isDry(BlockPos place, double radius) {
        if (isWater(place.getX(), place.getZ())) {
            return false;
        }
        for (int side = 0; side < SIDES; side++) {
            BlockPos beside = around(place, side, radius);
            if (isWater(beside.getX(), beside.getZ())) {
                return false;
            }
        }
        return true;
    }

    private BlockPos around(BlockPos place, int side, double distance) {
        double angle = side * Math.TAU / SIDES;
        return ground(place.getX() + (int) Math.round(Math.cos(angle) * distance), place.getZ() + (int) Math.round(Math.sin(angle) * distance));
    }

    /** Any floor with room above it in this column, or null. */
    @Nullable BlockPos caveFloor(BlockPos place, RandomSource random) {
        if (density == null) {
            return null;
        }
        boolean[] rock = rocks(density, place.getX(), place.getZ());
        int highest = Math.min(ground(place).getY() - COVER, HIGHEST_CAVE);
        int floors = 0;
        BlockPos chosen = null;
        for (int y = LOWEST_CAVE + 1; y < highest; y++) {
            if (isFloor(rock, y) && random.nextInt(++floors) == 0) {
                chosen = place.atY(y);
            }
        }
        if (chosen == null) {
            return null;
        }
        for (int[] side : new int[][] {{CAVE_ROOM, 0}, {-CAVE_ROOM, 0}, {0, CAVE_ROOM}, {0, -CAVE_ROOM}}) {
            boolean[] beside = rocks(density, place.getX() + side[0], place.getZ() + side[1]);
            int y = chosen.getY();
            if (!isFloor(beside, y) && !isFloor(beside, y + 1) && !isFloor(beside, y - 1)) {
                return null;
            }
        }
        return isDryCave(chosen) ? chosen : null;
    }

    /** Whether there is rock, for every height from the lowest cave on. */
    private boolean[] rocks(DensityFunction density, int x, int z) {
        boolean[] rocks = new boolean[HIGHEST_CAVE + HEADROOM - LOWEST_CAVE];
        double below = 0.0;
        double above = 0.0;
        for (int i = 0; i < rocks.length; i++) {
            int y = LOWEST_CAVE + i;
            int cell = Math.floorDiv(y, cellHeight);
            if (i == 0 || y % cellHeight == 0) {
                below = i == 0 ? density(density, x, cell, z) : above;
                above = density(density, x, cell + 1, z);
            }
            rocks[i] = Mth.lerp((double) Math.floorMod(y, cellHeight) / cellHeight, below, above) > 0.0;
        }
        return rocks;
    }

    private static boolean isFloor(boolean[] rocks, int y) {
        int floor = y - LOWEST_CAVE;
        if (floor < 1 || floor + HEADROOM > rocks.length || !rocks[floor - 1]) {
            return false;
        }
        for (int up = 0; up < HEADROOM; up++) {
            if (rocks[floor + up]) {
                return false;
            }
        }
        return true;
    }

    /** Water and lava in caves are not part of the formula. */
    private boolean isDryCave(BlockPos place) {
        NoiseColumn column = column(place);
        return column.getBlock(place.getY() - 1).blocksMotion() && column.getBlock(place.getY()).isAir() && column.getBlock(place.getY() + 1).isAir();
    }
}
