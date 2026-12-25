package net.axelwf.dinomod.world;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A tree of many blocks, put together in memory before any of it gets into the world. Places count from the middle of its foot. */
final class GiantTree {
    /** Leaves further away from a log than this would decay, counted from side to side. */
    private static final int LEAF_REACH = 6;
    /** How far its foot goes down where the ground falls away. */
    private static final int DEEPEST_ROOT = 10;
    /** How much higher one side of its foot may be than the other. */
    private static final int UNEVEN = 7;
    private static final int FOOT = 5;
    /** No other giant this close, in blocks. */
    private static final int APART = 12;
    /** Where other trunks are looked for: above their roots, and below all leaves. */
    private static final int TRUNK_HEIGHT = 6;
    private static final int TRUNKS_OF_SMALL_TREES = 4;
    private static final int UPDATE_FLAGS = 19;

    private final Long2ObjectMap<Direction.Axis> logs = new Long2ObjectOpenHashMap<>();
    /** How far each is from a log, or 0 as long as nobody knows. */
    private final Long2IntMap leaves = new Long2IntOpenHashMap();
    private final RandomSource random;

    GiantTree(RandomSource random) {
        this.random = random;
    }

    void log(double x, double y, double z, Direction.Axis axis) {
        if (y > -0.5) {
            logs.putIfAbsent(BlockPos.asLong((int) Math.round(x), (int) Math.round(y), (int) Math.round(z)), axis);
        }
    }

    /** One layer of the trunk. */
    void disc(int y, double radius) {
        int reach = Mth.ceil(radius);
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                if (x * x + z * z <= radius * radius) {
                    log(x, y, z, Direction.Axis.Y);
                }
            }
        }
    }

    /** @param bend how far its middle hangs above the straight line, or below it, in blocks */
    void branch(Vec3 from, Vec3 to, double bend) {
        Vec3 way = to.subtract(from);
        Direction.Axis axis = Direction.getNearest(way.x, way.y, way.z).getAxis();
        int steps = Math.max(Mth.ceil(Math.max(Math.abs(way.x), Math.max(Math.abs(way.y), Math.abs(way.z))) * 1.6), 1);
        for (int i = 0; i <= steps; i++) {
            double share = (double) i / steps;
            Vec3 point = from.add(way.scale(share));
            log(point.x, point.y + bend * 4.0 * share * (1.0 - share), point.z, axis);
        }
    }

    /** @param ragged how much of its edge is missing, from 0 to 1 */
    void cloud(Vec3 middle, double wide, double high, float ragged) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(middle.x - wide, middle.y - high, middle.z - wide), BlockPos.containing(middle.x + wide + 1.0, middle.y + high + 1.0, middle.z + wide + 1.0))) {
            double x = (pos.getX() - middle.x) / wide;
            double y = (pos.getY() - middle.y) / high;
            double z = (pos.getZ() - middle.z) / wide;
            if (x * x + y * y + z * z <= 1.0 - ragged * random.nextFloat()) {
                leaves.putIfAbsent(pos.asLong(), 0);
            }
        }
    }

    /** Finds out how far all leaves are from a log. Those that are too far away keep a 0. */
    private void connectLeaves() {
        LongArrayFIFOQueue open = new LongArrayFIFOQueue(logs.size() + leaves.size());
        logs.keySet().forEach(open::enqueue);
        while (!open.isEmpty()) {
            long pos = open.dequeueLong();
            int distance = logs.containsKey(pos) ? 1 : leaves.get(pos) + 1;
            if (distance > LEAF_REACH) {
                continue;
            }
            for (Direction direction : Direction.values()) {
                long next = BlockPos.offset(pos, direction);
                if (!logs.containsKey(next) && leaves.containsKey(next) && leaves.get(next) == 0) {
                    leaves.put(next, distance);
                    open.enqueue(next);
                }
            }
        }
    }

    /** Whether nothing stands where its trunk would be. */
    boolean fits(WorldGenLevel level, BlockPos foot) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        return logs.keySet().longStream().filter(place -> BlockPos.getY(place) > 0 && Math.max(Math.abs(BlockPos.getX(place)), Math.abs(BlockPos.getZ(place))) <= FOOT)
            .mapToObj(place -> level.getBlockState(move(pos, foot, place))).allMatch(state -> isFree(state) || state.is(BlockTags.DIRT));
    }

    /** @param overLogs whether it grows over small trees. In a new land they came first, but later that could be somebody's house */
    void place(WorldGenLevel level, BlockPos foot, BlockState log, BlockState leaf, boolean overLogs) {
        connectLeaves();
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (Long2IntMap.Entry entry : leaves.long2IntEntrySet()) {
            if (entry.getIntValue() > 0 && isFree(level.getBlockState(move(pos, foot, entry.getLongKey())))) {
                level.setBlock(pos, leaf.setValue(LeavesBlock.DISTANCE, entry.getIntValue()), UPDATE_FLAGS);
            }
        }
        for (Long2ObjectMap.Entry<Direction.Axis> entry : logs.long2ObjectEntrySet()) {
            BlockState there = level.getBlockState(move(pos, foot, entry.getLongKey()));
            if (isFree(there) || there.is(BlockTags.DIRT) || overLogs && there.is(BlockTags.LOGS)) {
                level.setBlock(pos, log.setValue(RotatedPillarBlock.AXIS, entry.getValue()), UPDATE_FLAGS);
            }
            if (BlockPos.getY(entry.getLongKey()) == 0) {
                for (int depth = 1; depth <= DEEPEST_ROOT && isFree(level.getBlockState(pos.move(Direction.DOWN))); depth++) {
                    level.setBlock(pos, log, UPDATE_FLAGS);
                }
            }
        }
    }

    private static BlockPos.MutableBlockPos move(BlockPos.MutableBlockPos pos, BlockPos foot, long place) {
        return pos.set(foot.getX() + BlockPos.getX(place), foot.getY() + BlockPos.getY(place), foot.getZ() + BlockPos.getZ(place));
    }

    static boolean isFree(BlockState state) {
        return state.isAir() || state.is(BlockTags.REPLACEABLE_BY_TREES);
    }

    /** Where its foot would be, or null if the ground is too steep, no soil, or another giant stands too close. */
    static @Nullable BlockPos findFoot(WorldGenLevel level, BlockPos origin, Heightmap.Types ground) {
        if (!level.getBlockState(origin.below()).is(BlockTags.DIRT) || !level.getFluidState(origin).isEmpty()) {
            return null;
        }
        int low = origin.getY();
        int high = low;
        int sum = low;
        for (int i = 0; i < 8; i++) {
            int height = level.getHeight(ground, origin.getX() + (int) Math.round(Math.cos(i * Math.PI / 4.0) * FOOT), origin.getZ() + (int) Math.round(Math.sin(i * Math.PI / 4.0) * FOOT));
            low = Math.min(low, height);
            high = Math.max(high, height);
            sum += height;
        }
        if (high - low > UNEVEN) {
            return null;
        }
        BlockPos foot = origin.atY(sum / 9);
        int trunks = 0;
        for (int x = -APART; x <= APART; x += 2) {
            for (int z = -APART; z <= APART; z += 2) {
                if (level.getBlockState(foot.offset(x, TRUNK_HEIGHT, z)).is(BlockTags.LOGS) && ++trunks > TRUNKS_OF_SMALL_TREES) {
                    return null;
                }
            }
        }
        return foot;
    }
}
