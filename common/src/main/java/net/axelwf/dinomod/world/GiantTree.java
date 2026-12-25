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
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** A tree of many blocks, put together in memory before any of it gets into the world. Places count from the middle of its foot. */
public final class GiantTree {
    /** Leaves further away from a log than this would decay, counted from side to side. */
    private static final int LEAF_REACH = 6;
    /** How far its foot goes down where the ground falls away. */
    private static final int DEEPEST_ROOT = 10;
    /** How much higher one side of its foot may be than the other. */
    private static final int UNEVEN = 7;
    private static final int FOOT = 5;
    /** Where other trunks are looked for: above their roots, and below all leaves. */
    private static final int TRUNK_HEIGHT = 5;
    /** Whoever needs more room than this has a crown so wide that no trunk may be missed. For all others every second block will do, which overlooks some thin ones. */
    private static final int LOOSE = 16;
    /** Only a limb that ends this close to the middle has upright logs. That is how a falling tree knows trunks from branches. */
    private static final int TRUNK_REACH = 3;
    private static final int UPDATE_FLAGS = 19;
    /** What has fallen down lies in drifts: how many, how wide at least and at most, and how full in the middle. */
    private static final int DRIFTS = 8;
    private static final int SMALLEST_DRIFT = 3;
    private static final int LARGEST_DRIFT = 5;
    private static final float DRIFT_DENSITY = 0.95F;
    /** New land only allows changes this close. */
    private static final int REACH = 16;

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
        disc(y, radius, 0.0, 0.0);
    }

    void disc(int y, double radius, double middleX, double middleZ) {
        for (int x = Mth.floor(middleX - radius); x <= Mth.ceil(middleX + radius); x++) {
            for (int z = Mth.floor(middleZ - radius); z <= Mth.ceil(middleZ + radius); z++) {
                if (Mth.square(x - middleX) + Mth.square(z - middleZ) <= radius * radius) {
                    log(x, y, z, Direction.Axis.Y);
                }
            }
        }
    }

    /** @param bend how far its middle hangs above the straight line, or below it, in blocks */
    void branch(Vec3 from, Vec3 to, double bend) {
        limb(from, to, 0.0, bend);
    }

    /** A thick branch. */
    void limb(Vec3 from, Vec3 to, double radius, double bend) {
        Vec3 way = to.subtract(from);
        boolean steep = Math.abs(way.y) > Math.max(Math.abs(way.x), Math.abs(way.z)) && to.horizontalDistance() <= TRUNK_REACH;
        Direction.Axis axis = steep ? Direction.Axis.Y : Math.abs(way.x) > Math.abs(way.z) ? Direction.Axis.X : Direction.Axis.Z;
        int steps = Math.max(Mth.ceil(Math.max(Math.abs(way.x), Math.max(Math.abs(way.y), Math.abs(way.z))) * 1.6), 1);
        int reach = Mth.floor(radius);
        for (int i = 0; i <= steps; i++) {
            Vec3 point = along(from, to, bend, (double) i / steps);
            for (BlockPos near : BlockPos.betweenClosed(-reach, -reach, -reach, reach, reach, reach)) {
                if (near.distSqr(BlockPos.ZERO) <= radius * radius) {
                    log(point.x + near.getX(), point.y + near.getY(), point.z + near.getZ(), axis);
                }
            }
        }
    }

    /** @param share how far along a limb, from 0 to 1 */
    static Vec3 along(Vec3 from, Vec3 to, double bend, double share) {
        return from.lerp(to, share).add(0.0, bend * 4.0 * share * (1.0 - share), 0.0);
    }

    /**
     * Long leaves around the end of a small trunk, with gaps between them: four straight ones with hanging tips, and four across.
     *
     * @param arms how long the wood in the straight ones is, in blocks, so that their tips are not too far away from it
     */
    void crown(BlockPos middle, int arms, int straight, int across) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            for (int out = 1; out <= straight; out++) {
                BlockPos pos = middle.relative(side, out);
                if (out <= arms) {
                    log(pos.getX(), pos.getY(), pos.getZ(), side.getAxis());
                } else {
                    leaf(pos);
                }
            }
            BlockPos tip = middle.relative(side, straight).below();
            leaf(tip);
            leaf(tip.relative(side));
            BlockPos pos = middle;
            for (int out = 1; out <= across; out++) {
                pos = pos.relative(side);
                leaf(pos);
                pos = pos.relative(side.getClockWise());
                leaf(pos);
            }
        }
        leaf(middle.above());
    }

    private void leaf(BlockPos pos) {
        leaves.putIfAbsent(pos.asLong(), 0);
    }

    /** Leaves that hang down. */
    void hang(Vec3 from, int length) {
        for (int i = 0; i < length; i++) {
            leaves.putIfAbsent(BlockPos.asLong((int) Math.round(from.x), (int) Math.round(from.y) - i, (int) Math.round(from.z)), 0);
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
                level.setBlock(pos, log.trySetValue(RotatedPillarBlock.AXIS, entry.getValue()), UPDATE_FLAGS);
            }
            if (BlockPos.getY(entry.getLongKey()) == 0) {
                for (int depth = 1; depth <= DEEPEST_ROOT && isFree(level.getBlockState(pos.move(Direction.DOWN))); depth++) {
                    level.setBlock(pos, log, UPDATE_FLAGS);
                }
            }
        }
    }

    /** Covers the ground below it in drifts, with open ground between them. */
    void scatter(WorldGenLevel level, BlockPos foot, BlockStateProvider litter) {
        int crown = leaves.keySet().longStream().mapToInt(place -> Math.max(Math.abs(BlockPos.getX(place)), Math.abs(BlockPos.getZ(place)))).max().orElse(0);
        for (int i = 0; i < DRIFTS; i++) {
            int wide = Mth.nextInt(random, SMALLEST_DRIFT, LARGEST_DRIFT);
            double angle = random.nextDouble() * Math.PI * 2.0;
            double out = random.nextDouble() * Math.min(crown, REACH - wide);
            BlockPos middle = foot.offset((int) Math.round(Math.cos(angle) * out), 0, (int) Math.round(Math.sin(angle) * out));
            for (BlockPos column : BlockPos.betweenClosed(middle.offset(-wide, 0, -wide), middle.offset(wide, 0, wide))) {
                double share = Mth.lengthSquared(column.getX() - middle.getX(), column.getZ() - middle.getZ()) / (wide * wide);
                if (random.nextFloat() >= DRIFT_DENSITY * (1.0 - share)) {
                    continue;
                }
                BlockPos pos = column.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, column.getX(), column.getZ()));
                BlockState state = litter.getState(random, pos);
                if (level.isEmptyBlock(pos) && state.canSurvive(level, pos)) {
                    level.setBlock(pos, state, UPDATE_FLAGS);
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

    /**
     * Where its foot would be, or null if the ground is too steep, or another giant stands too close.
     *
     * @param apart how much room it needs to other giants, in blocks
     * @param deepestWater how deep the water may be that it stands in
     */
    static @Nullable BlockPos findFoot(WorldGenLevel level, BlockPos origin, Heightmap.Types ground, int apart, int deepestWater) {
        if (!level.getFluidState(origin.above(deepestWater)).isEmpty()) {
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
        int step = apart > LOOSE ? 1 : 2;
        for (int x = -apart; x <= apart; x += step) {
            for (int z = -apart; z <= apart; z += step) {
                if (isThick(level, foot.offset(x, TRUNK_HEIGHT, z))) {
                    return null;
                }
            }
        }
        return foot;
    }

    /** Whether this is a log with logs on all eight sides. Only giants have that, and no wall or tree of vanilla. */
    public static boolean isThick(BlockGetter level, BlockPos log) {
        if (!level.getBlockState(log).is(BlockTags.OVERWORLD_NATURAL_LOGS)) {
            return false;
        }
        for (BlockPos pos : BlockPos.betweenClosed(log.offset(-1, 0, -1), log.offset(1, 0, 1))) {
            if (!level.getBlockState(pos).is(BlockTags.OVERWORLD_NATURAL_LOGS)) {
                return false;
            }
        }
        return true;
    }
}
