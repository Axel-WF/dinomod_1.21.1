package net.axelwf.dinomod.zoo;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.ArrayList;
import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The ground that the dinosaurs of one {@link PaddockStationBlockEntity} live on. It spreads from the station until something is in the way that is at
 * least 3 blocks high, or goes down as deep. So it does not matter what a fence is made of. Gates count as closed all the time.
 */
public final class Pen {
    /** Highest step that anybody gets up by itself, in blocks. */
    private static final int CLIMB = 2;
    /** In which order it looks for the ground next to a place. */
    private static final int[] STEPS = {0, 1, -1, 2, -2};
    private static final int NO_GROUND = Integer.MIN_VALUE;
    /** Blocks of ground in the biggest one. That is 128 x 128. */
    private static final int MOST = 16384;
    /** How far behind the station the fence may be, in blocks. */
    private static final int BEHIND = 4;
    /** A gap in a fence does not go on for more than this many blocks to each side. Otherwise there is no fence. */
    private static final int GAP = 6;
    /** How far above and below the ground somebody still is in the pen. */
    private static final double HEIGHT = 24.0;
    private static final double DEPTH = 3.0;
    /** One needs a square with sides of this many times its own radius. */
    private static final double ROOM = 3.2;

    /** The height of the feet in each column. */
    private final Long2IntOpenHashMap ground;
    private final LongList columns;
    private final List<BlockPos> troughs;
    private final boolean closed;
    private final @Nullable BlockPos hole;

    private Pen(Long2IntOpenHashMap ground, List<BlockPos> troughs, boolean closed, @Nullable BlockPos hole) {
        this.ground = ground;
        this.columns = new LongArrayList(ground.keySet());
        this.troughs = troughs;
        this.closed = closed;
        this.hole = hole;
    }

    /**
     * Null while a part of it is not loaded, or when there is no ground.
     *
     * @param behind the side of the station that the pen is on
     * @param distance how far from the station it goes when nothing closes it, in blocks
     */
    static @Nullable Pen measure(ServerLevel level, BlockPos station, Direction behind, int distance) {
        BlockPos start = start(level, station, behind);
        if (start == null) {
            return null;
        }
        Long2IntOpenHashMap ground = new Long2IntOpenHashMap();
        ground.defaultReturnValue(NO_GROUND);
        Long2LongOpenHashMap from = new Long2LongOpenHashMap();
        LongArrayFIFOQueue open = new LongArrayFIFOQueue();
        List<BlockPos> troughs = new ArrayList<>();
        long first = ChunkPos.asLong(start.getX(), start.getZ());
        ground.put(first, start.getY());
        open.enqueue(first);
        long last = first;
        while (!open.isEmpty() && ground.size() <= MOST) {
            last = open.dequeueLong();
            int y = ground.get(last);
            for (Direction side : Direction.Plane.HORIZONTAL) {
                int x = ChunkPos.getX(last) + side.getStepX();
                int z = ChunkPos.getZ(last) + side.getStepZ();
                long next = ChunkPos.asLong(x, z);
                if (ground.containsKey(next)) {
                    continue;
                }
                if (!level.hasChunk(x >> 4, z >> 4)) {
                    return null;
                }
                int feet = step(level, x, z, y);
                if (feet != y || isTrough(level, new BlockPos(x, y - 1, z))) {
                    findTrough(level, x, z, y, troughs);
                }
                if (feet != NO_GROUND) {
                    ground.put(next, feet);
                    from.put(next, last);
                    open.enqueue(next);
                }
            }
        }
        if (ground.size() <= MOST) {
            return new Pen(ground, troughs, true, null);
        }
        BlockPos hole = findHole(level, ground, from, first, last);
        ground.long2IntEntrySet().removeIf(column -> horizontal(station, column.getLongKey()) > distance);
        troughs.removeIf(trough -> horizontal(station, ChunkPos.asLong(trough.getX(), trough.getZ())) > distance);
        return ground.isEmpty() ? null : new Pen(ground, troughs, false, hole);
    }

    /** The first ground behind the fence that the station stands at, or right behind the station if there is none. */
    private static @Nullable BlockPos start(ServerLevel level, BlockPos station, Direction behind) {
        BlockPos nearest = null;
        boolean fence = false;
        for (int i = 1; i <= BEHIND + 1; i++) {
            BlockPos pos = station.relative(behind, i);
            if (!level.isLoaded(pos)) {
                return null;
            }
            int feet = step(level, pos.getX(), pos.getZ(), station.getY());
            if (feet == NO_GROUND) {
                fence = true;
            } else if (fence) {
                return pos.atY(feet);
            } else if (nearest == null) {
                nearest = pos.atY(feet);
            }
        }
        return nearest;
    }

    /** There may be a hopper on it, and it may also be a part of the fence. */
    private static void findTrough(ServerLevel level, int x, int z, int y, List<BlockPos> troughs) {
        for (int step : STEPS) {
            BlockPos pos = new BlockPos(x, y + step, z);
            if (isTrough(level, pos) && !troughs.contains(pos)) {
                troughs.add(pos);
            }
        }
    }

    private static boolean isTrough(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof FeedingTroughBlock;
    }

    /** Where the feet are after a step into this column from that height, or {@link #NO_GROUND} if something is in the way. */
    private static int step(ServerLevel level, int x, int z, int from) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, from, z);
        for (int step : STEPS) {
            if (isFree(level, pos.setY(from + step)) && isGround(level, pos.setY(from + step - 1))) {
                return from + step;
            }
        }
        return NO_GROUND;
    }

    private static boolean isFree(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.getFluidState().isEmpty() && !isSolid(level, pos, state);
    }

    private static boolean isGround(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getFluidState().is(FluidTags.WATER) || isSolid(level, pos, state);
    }

    private static boolean isSolid(ServerLevel level, BlockPos pos, BlockState state) {
        return isGate(state) || !state.is(BlockTags.LEAVES) && !state.getCollisionShape(level, pos).isEmpty();
    }

    private static boolean isGate(BlockState state) {
        return state.getBlock() instanceof SteelGateBlock || state.getBlock() instanceof FenceGateBlock;
    }

    // ---- where it is open

    /** On the shortest way out: where that climbs over a fence, or where it is narrowest. Null if there is nothing like that. */
    private static @Nullable BlockPos findHole(ServerLevel level, Long2IntOpenHashMap ground, Long2LongOpenHashMap from, long first, long last) {
        BlockPos hole = null;
        int least = Integer.MAX_VALUE;
        for (long column = last; column != first; column = from.get(column)) {
            BlockPos feet = new BlockPos(ChunkPos.getX(column), ground.get(column), ChunkPos.getZ(column));
            // From the ground in front of it, because one can climb higher from the sill of a window.
            BlockPos low = feet.atY(Math.min(feet.getY(), ground.get(from.get(column))));
            Direction side = width(level, low, Direction.EAST) <= width(level, low, Direction.SOUTH) ? Direction.EAST : Direction.SOUTH;
            int width = width(level, low, side);
            BlockPos middle = width == Integer.MAX_VALUE ? feet : feet.relative(side, (distanceToFence(level, low, side) - distanceToFence(level, low, side.getOpposite())) / 2);
            BlockState below = level.getBlockState(feet.below());
            if (isGate(below) || below.getBlock() instanceof CrossCollisionBlock || below.getBlock() instanceof SteelCableBlock) {
                return middle;
            }
            if (width <= least && width != Integer.MAX_VALUE) {
                least = width;
                hole = middle;
            }
        }
        return hole;
    }

    /** Between the fence on one side of this place and that on the other. */
    private static int width(ServerLevel level, BlockPos feet, Direction side) {
        int one = distanceToFence(level, feet, side);
        int other = distanceToFence(level, feet, side.getOpposite());
        return one == Integer.MAX_VALUE || other == Integer.MAX_VALUE ? Integer.MAX_VALUE : one + other;
    }

    /** Trees do not count. */
    private static int distanceToFence(ServerLevel level, BlockPos feet, Direction side) {
        for (int i = 1; i <= GAP; i++) {
            BlockPos pos = feet.relative(side, i);
            if (!level.isLoaded(pos)) {
                break;
            }
            if (step(level, pos.getX(), pos.getZ(), feet.getY()) == NO_GROUND) {
                return level.getBlockState(pos).is(BlockTags.LOGS) ? Integer.MAX_VALUE : i;
            }
        }
        return Integer.MAX_VALUE;
    }

    private static double horizontal(BlockPos from, long column) {
        return Mth.length(ChunkPos.getX(column) - from.getX(), ChunkPos.getZ(column) - from.getZ());
    }

    // ---- what is in it

    /** Whether nobody gets out. */
    public boolean isClosed() {
        return closed;
    }

    /** Where somebody could get out, or null. */
    @Nullable BlockPos hole() {
        return hole;
    }

    /** In blocks of ground. */
    int size() {
        return columns.size();
    }

    public List<BlockPos> troughs() {
        return troughs;
    }

    public boolean contains(Vec3 place) {
        int feet = ground.get(ChunkPos.asLong(Mth.floor(place.x), Mth.floor(place.z)));
        return feet != NO_GROUND && place.y > feet - DEPTH && place.y < feet + HEIGHT;
    }

    /** An open one has room for everybody. */
    boolean hasRoomFor(DinosaurEntity dinosaur) {
        return !closed || size() >= Mth.square(dinosaur.bodyRadius() * ROOM);
    }

    /** Any place on its ground. */
    public Vec3 randomPlace(RandomSource random) {
        long column = columns.getLong(random.nextInt(columns.size()));
        return new Vec3(ChunkPos.getX(column) + 0.5, ground.get(column), ChunkPos.getZ(column) + 0.5);
    }
}
