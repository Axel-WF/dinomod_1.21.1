package net.axelwf.dinomod.nest;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;
import net.axelwf.dinomod.registry.ModTags;
import net.axelwf.dinomod.spawning.SpawnPlaces;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The way of a turtle out of the sea, up a beach, and back in a curve.
 *
 * @param up from the edge of the water to where she stands when she digs, with one place for every block
 * @param back from there until the water carries her
 * @param nest the corner of her nest in the north-west
 * @param sea deep water in front of the beach, on the ground
 */
public record BeachRoute(List<Step> up, List<Step> back, BlockPos nest, BlockPos sea) {
    /** Columns that are tried on each stretch of beach. */
    private static final int LOOKS = 60;
    /** From the water to where she digs, in blocks. */
    private static final double NEAREST = 7.0;
    private static final double FURTHEST = 20.0;
    /** At least and at most how far out the sea carries her, in blocks, and how deep it is there. */
    private static final int OUT = 6;
    private static final int SHALLOWS = 24;
    private static final int DEEP = 4;
    /** From the middle of her body back to the middle of the nest, in blocks. */
    private static final double BEHIND = 3.5;
    /** Dry land in front of her, without a wall, in blocks. */
    private static final int HEADROOM = 4;
    /** The first is what she can climb with each block. She does not push her shell through a wall either. */
    private static final int STEP = 1;
    private static final int SIDE = 2;
    /** Blocks around the nest where nobody may have built anything, and how high. */
    private static final int LONELY = 5;
    private static final int LONELY_HEIGHT = 3;
    /** She wants it dark. */
    private static final int BRIGHTEST = 7;
    /** Turns of 45 degrees on her way back, and how many blocks she goes after each. Tried in this order. */
    private static final int[][][] CURVES = {{{1, 2}, {2, 3}, {3, 3}}, {{2, 3}, {3, 3}}, {{2, 4}, {3, 1}}};
    private static final int LONGEST_WAY = 40;
    private static final String UP_TAG = "Up";
    private static final String BACK_TAG = "Back";
    private static final String NEST_TAG = "Nest";
    private static final String SEA_TAG = "Sea";
    private static final String PLACES_TAG = "Places";
    private static final String WAYS_TAG = "Ways";

    /** @param way in the steps of {@link TurtleTrackBlock} */
    public record Step(BlockPos pos, int way) {
        public Vec3 middle() {
            return Vec3.atBottomCenterOf(pos);
        }
    }

    /**
     * Looks for one that begins on land in this square. Null if there is none.
     *
     * @param sea whether she lives in the water there
     */
    static @Nullable BeachRoute find(ServerLevel level, int west, int north, int size, RandomSource random, Predicate<BlockPos> sea) {
        for (int i = 0; i < LOOKS; i++) {
            int x = west + random.nextInt(size);
            int z = north + random.nextInt(size);
            BlockPos end = sand(level, x, z);
            if (end == null) {
                continue;
            }
            int first = random.nextInt(TurtleTrackBlock.WAYS);
            for (int turn = 0; turn < TurtleTrackBlock.WAYS; turn++) {
                BeachRoute route = from(level, end, (first + turn) % TurtleTrackBlock.WAYS, random.nextBoolean() ? 1 : -1, sea);
                if (route != null) {
                    return route;
                }
            }
        }
        return null;
    }

    /** @param up the way she comes, away from the water */
    private static @Nullable BeachRoute from(ServerLevel level, BlockPos end, int up, int side, Predicate<BlockPos> sea) {
        double block = up % 2 == 0 ? 1.0 : Mth.SQRT_OF_TWO;
        List<Step> way = new ArrayList<>();
        way.add(new Step(end, up));
        BlockPos water = toWater(level, end, up + 4, up, (int) (FURTHEST / block), way);
        if (water == null || way.size() * block < NEAREST) {
            return null;
        }
        BlockPos deep = deepWater(level, water, up + 4);
        if (deep == null || !sea.test(deep)) {
            return null;
        }
        BlockPos ahead = end;
        for (int i = 0; i < HEADROOM; i++) {
            ahead = ground(level, TurtleTrackBlock.step(ahead, up));
            if (ahead == null || ahead.getY() > end.getY() + STEP || isWet(level, ahead)) {
                return null;
            }
        }
        Vec3 behind = Vec3.atBottomCenterOf(end).subtract(new Vec3(TurtleTrackBlock.alongX(up), 0.0, TurtleTrackBlock.alongZ(up)).normalize().scale(BEHIND));
        BlockPos nest = new BlockPos((int) Math.round(behind.x) - 1, height(level, BlockPos.containing(behind)), (int) Math.round(behind.z) - 1);
        if (Math.abs(nest.getY() - end.getY()) > STEP || !TurtleNestBlock.fits(level, nest) || !isLonely(level, nest)) {
            return null;
        }
        for (int[][] curve : CURVES) {
            for (int turned = side; ; turned = -side) {
                List<Step> back = back(level, end, up, curve, turned);
                if (back != null) {
                    return new BeachRoute(List.copyOf(way.reversed()), List.copyOf(back), nest, deep);
                }
                if (turned != side) {
                    break;
                }
            }
        }
        return null;
    }

    private static @Nullable List<Step> back(ServerLevel level, BlockPos end, int up, int[][] curve, int side) {
        List<Step> back = new ArrayList<>();
        BlockPos place = end;
        for (int[] part : curve) {
            int way = Math.floorMod(up + side * part[0], TurtleTrackBlock.WAYS);
            for (int i = 0; i < part[1]; i++) {
                place = next(level, place, way);
                if (place == null || isWet(level, place)) {
                    return null;
                }
                back.add(new Step(place, way));
            }
        }
        int down = Math.floorMod(up + 4, TurtleTrackBlock.WAYS);
        BlockPos water = toWater(level, place, down, down, LONGEST_WAY, back);
        BlockPos deep = water == null ? null : deepWater(level, water, down);
        if (deep == null) {
            return null;
        }
        // On until she floats.
        for (BlockPos floor = water; !floor.equals(deep); floor = floor(level, TurtleTrackBlock.step(floor, down))) {
            back.add(new Step(floor, down));
        }
        back.add(new Step(deep, down));
        return back;
    }

    /** Goes straight on until the water, and adds every place on land. Null if the way is blocked or too long. */
    private static @Nullable BlockPos toWater(ServerLevel level, BlockPos from, int way, int written, int most, List<Step> places) {
        BlockPos place = from;
        for (int i = 0; i < most; i++) {
            BlockPos next = next(level, place, way);
            if (next == null) {
                return null;
            }
            if (isWet(level, next)) {
                return floor(level, next);
            }
            places.add(new Step(next, written));
            place = next;
        }
        return null;
    }

    /** The ground one block further, or the surface of the water there. Null if she would not get there. */
    private static @Nullable BlockPos next(ServerLevel level, BlockPos from, int way) {
        BlockPos next = ground(level, TurtleTrackBlock.step(from, way));
        if (next == null || Math.abs(next.getY() - from.getY()) > STEP) {
            return null;
        }
        if (isWet(level, next)) {
            return next;
        }
        if (!level.getBlockState(next.below()).is(ModTags.NATURAL)) {
            return null;
        }
        for (int side = -SIDE; side <= SIDE; side++) {
            BlockPos beside = beside(next, way, side);
            int y = height(level, beside);
            if (y > next.getY() + STEP || y > next.getY() - STEP && !level.getBlockState(beside.atY(y - 1)).is(ModTags.NATURAL)) {
                return null;
            }
        }
        return next;
    }

    /** Whether there is land next to her in the water. */
    private static boolean hasBank(ServerLevel level, BlockPos surface, int way) {
        for (int side = -SIDE; side <= SIDE; side++) {
            if (!isWet(level, beside(surface, way, side))) {
                return true;
            }
        }
        return false;
    }

    private static BlockPos beside(BlockPos place, int way, int blocks) {
        return place.offset(TurtleTrackBlock.alongX(way + 2) * blocks, 0, TurtleTrackBlock.alongZ(way + 2) * blocks);
    }

    /** The bottom of the first place where it is deep enough. */
    private static @Nullable BlockPos deepWater(ServerLevel level, BlockPos from, int way) {
        BlockPos place = from;
        for (int i = 0; i < SHALLOWS; i++) {
            BlockPos surface = ground(level, place);
            if (surface == null || !isWet(level, surface) || i > 0 && hasBank(level, surface, way)) {
                return null;
            }
            BlockPos floor = floor(level, place);
            if (i >= OUT && surface.getY() - floor.getY() >= DEEP) {
                return SpawnPlaces.isSea(level, floor.getX(), floor.getZ()) ? floor : null;
            }
            place = TurtleTrackBlock.step(floor, way);
        }
        return null;
    }

    /** The place on top of sand, or null. */
    private static @Nullable BlockPos sand(ServerLevel level, int x, int z) {
        BlockPos place = ground(level, new BlockPos(x, 0, z));
        return place != null && level.getBlockState(place.below()).is(ModTags.TURTLES_NEST_IN) ? place : null;
    }

    private static int height(ServerLevel level, BlockPos column) {
        return level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column.getX(), column.getZ());
    }

    /** What is above everything one can stand on or swim in. Null where the land is not loaded. */
    private static @Nullable BlockPos ground(ServerLevel level, BlockPos column) {
        return level.hasChunk(SectionPos.blockToSectionCoord(column.getX()), SectionPos.blockToSectionCoord(column.getZ())) ? column.atY(height(level, column)) : null;
    }

    private static BlockPos floor(ServerLevel level, BlockPos column) {
        return column.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR, column.getX(), column.getZ()));
    }

    private static boolean isWet(ServerLevel level, BlockPos ground) {
        return !level.getFluidState(ground.below()).isEmpty();
    }

    /** Whether nobody has built anything there, and no lamp shines on it. */
    private static boolean isLonely(ServerLevel level, BlockPos nest) {
        if (level.getBrightness(LightLayer.BLOCK, nest) > BRIGHTEST || !level.hasChunksAt(nest.getX() - LONELY, nest.getZ() - LONELY, nest.getX() + LONELY, nest.getZ() + LONELY)) {
            return false;
        }
        for (BlockPos pos : BlockPos.betweenClosed(nest.offset(-LONELY, -1, -LONELY), nest.offset(LONELY, LONELY_HEIGHT, LONELY))) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && !state.is(ModTags.NATURAL)) {
                return false;
            }
        }
        return true;
    }

    public CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.put(UP_TAG, save(up));
        tag.put(BACK_TAG, save(back));
        tag.put(NEST_TAG, NbtUtils.writeBlockPos(nest));
        tag.put(SEA_TAG, NbtUtils.writeBlockPos(sea));
        return tag;
    }

    private static CompoundTag save(List<Step> steps) {
        CompoundTag tag = new CompoundTag();
        tag.putLongArray(PLACES_TAG, steps.stream().mapToLong(step -> step.pos().asLong()).toArray());
        tag.putIntArray(WAYS_TAG, steps.stream().mapToInt(Step::way).toArray());
        return tag;
    }

    /** Null if it is broken. */
    public static @Nullable BeachRoute load(CompoundTag tag) {
        BlockPos nest = NbtUtils.readBlockPos(tag, NEST_TAG).orElse(null);
        BlockPos sea = NbtUtils.readBlockPos(tag, SEA_TAG).orElse(null);
        List<Step> up = loadSteps(tag.getCompound(UP_TAG));
        List<Step> back = loadSteps(tag.getCompound(BACK_TAG));
        return nest == null || sea == null || up.isEmpty() || back.isEmpty() ? null : new BeachRoute(up, back, nest, sea);
    }

    private static List<Step> loadSteps(CompoundTag tag) {
        long[] places = tag.getLongArray(PLACES_TAG);
        int[] ways = tag.getIntArray(WAYS_TAG);
        List<Step> steps = new ArrayList<>();
        for (int i = 0; i < Math.min(places.length, ways.length); i++) {
            steps.add(new Step(BlockPos.of(places[i]), Math.floorMod(ways[i], TurtleTrackBlock.WAYS)));
        }
        return steps;
    }
}
