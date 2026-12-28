package net.axelwf.dinomod.zoo;

import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongList;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.WallBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The ground that the dinosaurs of one {@link PaddockStationBlockEntity} live on. It spreads from the station until something is in the way that is
 * too high even for giants, or goes down as deep. So it does not matter what a fence is made of. Gates count as closed all the time. When it gets to the
 * visitors in front of the station there is a hole, and that is easy to find if the pen has been closed before.
 */
public final class Pen implements Grounds {
    /** Highest that anybody jumps, in blocks. Giants step up one more, but not onto {@link ModTags#NOT_STEPPED_ON}. A leap at prey still gets onto those. */
    private static final int JUMP = 2;
    /** In which order it looks for the ground next to a place. */
    private static final int[] STEPS = {0, 1, -1, 2, -2, 3, -3};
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
    private static final double ROOM = 3.0;
    /** No column is that far away. */
    private static final long NOWHERE = Long.MIN_VALUE;
    private static final String COLUMNS_TAG = "Columns";
    private static final String GROUND_TAG = "Ground";
    private static final String START_TAG = "Start";
    private static final String TROUGHS_TAG = "Troughs";
    private static final String GATES_TAG = "Gates";

    /** The height of the feet in each column. */
    private final Long2IntOpenHashMap ground;
    private final LongList columns;
    private final List<BlockPos> troughs;
    private final List<BlockPos> gates;
    private final BlockPos start;
    private final boolean closed;
    /** Whether it is closed or has been. Then everybody stays on that ground. */
    private final boolean fenced;
    private final @Nullable Hole hole;

    private Pen(Long2IntOpenHashMap ground, List<BlockPos> troughs, List<BlockPos> gates, BlockPos start, boolean closed, boolean fenced, @Nullable Hole hole) {
        this.ground = ground;
        this.columns = new LongArrayList(ground.keySet());
        this.troughs = troughs;
        this.gates = gates;
        this.start = start;
        this.closed = closed;
        this.fenced = fenced;
        this.hole = hole;
    }

    /**
     * Null while a part of it is not loaded, or when there is no ground.
     *
     * @param behind the side of the station that the pen is on
     * @param distance how far from the station it goes when there never was a fence, in blocks
     * @param before what was here last time
     */
    static @Nullable Pen measure(ServerLevel level, BlockPos station, Direction behind, int distance, @Nullable Pen before) {
        long front = column(station.relative(behind, -1));
        BlockPos start = start(level, station, behind);
        Flood flood = start == null ? null : new Flood(level, start, front, station, Integer.MAX_VALUE);
        if (flood != null && flood.end == End.CLOSED) {
            return flood.close();
        }
        BlockPos inside = before == null || !before.fenced ? null : before.placeInside(level);
        if (inside != null) {
            // Whoever cut the fence right behind the station has moved the start out of the pen.
            Flood out = new Flood(level, inside, front, station, Integer.MAX_VALUE);
            if (out.end == End.CLOSED) {
                return out.close();
            }
            Hole hole = out.findHole(before.ground);
            return hole == null ? null : new Pen(before.ground, before.troughs, before.gates, before.start, false, true, hole);
        }
        if (flood == null || flood.end == End.UNLOADED) {
            return null;
        }
        Flood park = new Flood(level, start, NOWHERE, station, distance);
        return park.end == End.CLOSED ? new Pen(park.ground, park.troughs, park.gates, start, false, false, flood.findHole(null)) : null;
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
            // Also where only the base is left of it, or nothing between two posts.
            if (feet == NO_GROUND || hasFence(level, pos) || !fence && width(level, pos.atY(Math.min(feet, pos.getY())), behind.getClockWise()) != Integer.MAX_VALUE) {
                fence = true;
            } else if (fence) {
                return pos.atY(feet);
            } else if (nearest == null) {
                nearest = pos.atY(feet);
            }
        }
        return nearest;
    }

    /** Water right behind the station, behind glass or a wall: then it stands at a tank and not at a fence. Null without any. */
    static @Nullable BlockPos water(ServerLevel level, BlockPos station, Direction behind) {
        for (int i = 1; i <= BEHIND + 1; i++) {
            BlockPos pos = station.relative(behind, i);
            if (!level.isLoaded(pos) || hasFence(level, pos)) {
                return null;
            }
            // A step down as well, for a pool in the ground.
            for (int up = 1; up >= -1; up--) {
                if (level.getFluidState(pos.above(up)).is(FluidTags.WATER)) {
                    return pos.above(up);
                }
            }
        }
        return null;
    }

    private static boolean hasFence(ServerLevel level, BlockPos pos) {
        for (int up = -1; up <= JUMP; up++) {
            if (isFence(level.getBlockState(pos.above(up)))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isFence(BlockState state) {
        return isGate(state) || state.getBlock() instanceof CrossCollisionBlock || state.getBlock() instanceof WallBlock || state.getBlock() instanceof SteelCableBlock;
    }

    /** Where it started last time, or any other ground that is still there. */
    private @Nullable BlockPos placeInside(ServerLevel level) {
        if (level.isLoaded(start) && step(level, start.getX(), start.getZ(), start.getY()) != NO_GROUND) {
            return start.atY(step(level, start.getX(), start.getZ(), start.getY()));
        }
        for (long column : columns) {
            BlockPos pos = new BlockPos(ChunkPos.getX(column), ground.get(column), ChunkPos.getZ(column));
            int feet = level.isLoaded(pos) ? step(level, pos.getX(), pos.getZ(), pos.getY()) : NO_GROUND;
            if (feet != NO_GROUND) {
                return pos.atY(feet);
            }
        }
        return null;
    }

    private static long column(BlockPos pos) {
        return ChunkPos.asLong(pos.getX(), pos.getZ());
    }

    private static boolean isTrough(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof FeedingTroughBlock;
    }

    /** Where the feet are after a step into this column from that height, or {@link #NO_GROUND} if something is in the way. */
    private static int step(ServerLevel level, int x, int z, int from) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, from, z);
        for (int step : STEPS) {
            if (isFree(level, pos.setY(from + step)) && isGround(level, pos.setY(from + step - 1))
                && (step <= JUMP || !level.getBlockState(pos).is(ModTags.NOT_STEPPED_ON))) {
                return from + step;
            }
        }
        return NO_GROUND;
    }

    static boolean isFree(ServerLevel level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.isAir() || state.getFluidState().isEmpty() && !isSolid(level, pos, state);
    }

    static boolean isGround(ServerLevel level, BlockPos pos) {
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
            if (step(level, pos.getX(), pos.getZ(), feet.getY()) == NO_GROUND && !level.getBlockState(pos).is(BlockTags.LOGS)) {
                return i;
            }
        }
        return Integer.MAX_VALUE;
    }

    private static double horizontal(BlockPos from, long column) {
        return Mth.length(ChunkPos.getX(column) - from.getX(), ChunkPos.getZ(column) - from.getZ());
    }

    /** Of the gap that this place is in. */
    private static BlockPos middle(ServerLevel level, BlockPos feet) {
        Direction side = width(level, feet, Direction.EAST) <= width(level, feet, Direction.SOUTH) ? Direction.EAST : Direction.SOUTH;
        return width(level, feet, side) == Integer.MAX_VALUE ? feet
            : feet.relative(side, (distanceToFence(level, feet, side) - distanceToFence(level, feet, side.getOpposite())) / 2);
    }

    /** @param low whether one has to climb there, at least as high as a raptor jumps */
    private record Hole(BlockPos place, boolean low) {
    }

    private enum End {
        CLOSED,
        /** It got to the side of the visitors, or too far away. */
        OPEN,
        UNLOADED
    }

    /** Spreads over the ground from one place, until it cannot get any further. */
    private static final class Flood {
        private final ServerLevel level;
        private final BlockPos start;
        private final Long2IntOpenHashMap ground = new Long2IntOpenHashMap();
        private final Long2LongOpenHashMap from = new Long2LongOpenHashMap();
        private final List<BlockPos> troughs = new ArrayList<>();
        private final List<BlockPos> gates = new ArrayList<>();
        private final End end;
        private long last;

        /**
         * @param outside a column that is not in the pen
         * @param distance how far from the station it goes at most, in blocks
         */
        private Flood(ServerLevel level, BlockPos start, long outside, BlockPos station, int distance) {
            this.level = level;
            this.start = start;
            ground.defaultReturnValue(NO_GROUND);
            ground.put(column(start), start.getY());
            end = spread(outside, station, distance);
        }

        private End spread(long outside, BlockPos station, int distance) {
            LongArrayFIFOQueue open = new LongArrayFIFOQueue();
            open.enqueue(column(start));
            while (!open.isEmpty()) {
                last = open.dequeueLong();
                if (last == outside || ground.size() > MOST) {
                    return End.OPEN;
                }
                int y = ground.get(last);
                for (Direction side : Direction.Plane.HORIZONTAL) {
                    int x = ChunkPos.getX(last) + side.getStepX();
                    int z = ChunkPos.getZ(last) + side.getStepZ();
                    long next = ChunkPos.asLong(x, z);
                    if (ground.containsKey(next) || horizontal(station, next) > distance) {
                        continue;
                    }
                    if (!level.hasChunk(x >> 4, z >> 4)) {
                        return End.UNLOADED;
                    }
                    int feet = step(level, x, z, y);
                    if (feet != y || isTrough(level, new BlockPos(x, y - 1, z))) {
                        look(x, y, z);
                    }
                    if (feet != NO_GROUND) {
                        ground.put(next, feet);
                        from.put(next, last);
                        open.enqueue(next);
                    }
                }
            }
            return End.CLOSED;
        }

        /** For troughs and gates. A trough may have a hopper on it, or be a part of the fence. */
        private void look(int x, int y, int z) {
            for (int step : STEPS) {
                BlockPos pos = new BlockPos(x, y + step, z);
                if (isTrough(level, pos) && !troughs.contains(pos)) {
                    troughs.add(pos);
                } else if (step == 0 && isGate(level.getBlockState(pos)) && !gates.contains(pos)) {
                    gates.add(pos);
                }
            }
        }

        private Pen close() {
            return new Pen(ground, troughs, gates, start, true, true, null);
        }

        /**
         * On the shortest way out. Null if there is nothing like that.
         *
         * @param before the ground while the pen was closed: it is open where one leaves that. Without it, it is where the way climbs over a fence,
         *     or where it is narrowest
         */
        private @Nullable Hole findHole(@Nullable Long2IntOpenHashMap before) {
            Hole hole = null;
            int least = Integer.MAX_VALUE;
            for (long column = last; column != column(start); column = from.get(column)) {
                BlockPos feet = new BlockPos(ChunkPos.getX(column), ground.get(column), ChunkPos.getZ(column));
                // From the ground in front of it, because one can climb higher from the sill of a window.
                BlockPos low = feet.atY(Math.min(feet.getY(), ground.get(from.get(column))));
                boolean climbs = feet.getY() - low.getY() >= JUMP;
                if (before != null) {
                    hole = before.containsKey(column) ? hole : new Hole(middle(level, low).atY(feet.getY()), climbs);
                    continue;
                }
                int width = isFence(level.getBlockState(feet.below())) ? 0 : Math.min(width(level, low, Direction.EAST), width(level, low, Direction.SOUTH));
                if (width <= least && width != Integer.MAX_VALUE) {
                    least = width;
                    hole = new Hole(middle(level, low).atY(feet.getY()), climbs);
                }
            }
            return hole;
        }
    }

    // ---- what is in it

    /** Whether nobody gets out. */
    public boolean isClosed() {
        return closed;
    }

    /** Where somebody could get out, or null. */
    @Nullable BlockPos hole() {
        return hole == null ? null : hole.place();
    }

    /** Whether something is there, but giants step over it. */
    boolean isTooLow() {
        return hole != null && hole.low();
    }

    /** Whether it is closed, or was until somebody made a hole. */
    boolean isFenced() {
        return fenced;
    }

    /** Where one gets in right now: gates that are open, and the hole. */
    public List<BlockPos> entrances(Level level) {
        List<BlockPos> open = new ArrayList<>();
        for (BlockPos gate : gates) {
            if (level.isLoaded(gate) && isGate(level.getBlockState(gate)) && level.getBlockState(gate).getValue(BlockStateProperties.OPEN)) {
                open.add(gate);
            }
        }
        if (hole != null) {
            open.add(hole.place());
        }
        return open;
    }

    /** In blocks of ground. */
    int size() {
        return columns.size();
    }

    public List<BlockPos> troughs() {
        return troughs;
    }

    @Override
    public boolean contains(Vec3 place) {
        int feet = ground.get(ChunkPos.asLong(Mth.floor(place.x), Mth.floor(place.z)));
        return feet != NO_GROUND && place.y > feet - DEPTH && place.y < feet + HEIGHT;
    }

    /** An open one has room for everybody. */
    boolean hasRoomFor(DinosaurEntity dinosaur) {
        return !closed || size() >= Mth.square(dinosaur.bodyRadius() * ROOM);
    }

    CompoundTag save() {
        CompoundTag tag = new CompoundTag();
        tag.putLongArray(COLUMNS_TAG, columns.toLongArray());
        tag.putIntArray(GROUND_TAG, columns.longStream().mapToInt(ground::get).toArray());
        tag.putLong(START_TAG, start.asLong());
        tag.putLongArray(TROUGHS_TAG, troughs.stream().map(BlockPos::asLong).toList());
        tag.putLongArray(GATES_TAG, gates.stream().map(BlockPos::asLong).toList());
        return tag;
    }

    /** One that has a hole, which it does not know until it is measured. */
    static @Nullable Pen load(CompoundTag tag) {
        long[] columns = tag.getLongArray(COLUMNS_TAG);
        int[] heights = tag.getIntArray(GROUND_TAG);
        if (columns.length == 0 || columns.length != heights.length) {
            return null;
        }
        Long2IntOpenHashMap ground = new Long2IntOpenHashMap(columns, heights);
        ground.defaultReturnValue(NO_GROUND);
        return new Pen(ground, places(tag, TROUGHS_TAG), places(tag, GATES_TAG), BlockPos.of(tag.getLong(START_TAG)), false, true, null);
    }

    private static List<BlockPos> places(CompoundTag tag, String name) {
        return LongStream.of(tag.getLongArray(name)).mapToObj(BlockPos::of).toList();
    }

    @Override
    public boolean isConnected() {
        return true;
    }

    /** Always finds one. */
    @Override
    public Vec3 randomPlace(RandomSource random) {
        long column = columns.getLong(random.nextInt(columns.size()));
        return new Vec3(ChunkPos.getX(column) + 0.5, ground.get(column), ChunkPos.getZ(column) + 0.5);
    }
}
