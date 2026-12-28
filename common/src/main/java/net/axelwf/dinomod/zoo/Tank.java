package net.axelwf.dinomod.zoo;

import dev.architectury.event.events.common.TickEvent;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A closed body of water that a player has built. Nothing marks it and no block belongs to it: whoever swims asks now and then what water it is
 * in. It is a tank when it has an end in every direction, nothing lets the water out, and enough of its walls did not grow like that, see
 * {@link ModTags#NATURAL_GROUND}. So a pond, a flooded cave or a lake under ice is none. A measurement counts for a while for everybody in
 * the same water. A big one takes some ticks, so that nothing stutters.
 */
public final class Tank implements Grounds {
    /** What it cannot tell yet: it is still being measured, or not all of the water is loaded. */
    public static final Tank UNKNOWN = new Tank(new LongOpenHashSet(), State.TOO_BIG, 0L, BlockPos.ZERO, BlockPos.ZERO);

    public enum State {
        TANK,
        /** Water could run out of it. */
        LEAKS,
        TOO_BIG,
        /** Too little of its walls was built. */
        NATURAL
    }

    /** How long a measurement counts, in ticks. */
    private static final int FRESH = 200;
    /** The most water and the widest that a tank can be, in blocks. Enough for two of the biggest animals. */
    private static final int MOST_WATER = 131072;
    private static final int WIDEST = 96;
    /** So many blocks of water are measured in one tick at most, which takes about a millisecond. */
    private static final int PER_TICK = 2500;
    /** So many sides of blocks in its walls have to be built, and one in this many. */
    private static final int LEAST_BUILT = 8;
    private static final int BUILT_SHARE = 10;
    /** Places it looks at to find one away from the walls, or away from somebody. */
    private static final int TRIES = 16;
    /** One needs water with sides of this many times its own radius, and this much over its back. */
    private static final double ROOM = 4.0;
    private static final double OVER_ITS_BACK = 6.0;

    private static final Map<ServerLevel, List<Tank>> MEASURED = new WeakHashMap<>();
    /** At most one for each level at a time. */
    private static final Map<ServerLevel, Measuring> MEASURING = new WeakHashMap<>();

    private final LongOpenHashSet water;
    /** The same as a list, to pick from. Null for water that is no tank. */
    private final long @Nullable [] cells;
    private final State state;
    private final long measuredAt;
    private final BlockPos least;
    private final BlockPos most;

    private Tank(LongOpenHashSet water, State state, long measuredAt, BlockPos least, BlockPos most) {
        this.water = water;
        this.cells = state == State.TANK ? water.toLongArray() : null;
        this.state = state;
        this.measuredAt = measuredAt;
        this.least = least;
        this.most = most;
    }

    public static void register() {
        TickEvent.SERVER_LEVEL_POST.register(level -> {
            Measuring measuring = MEASURING.get(level);
            if (measuring != null) {
                Tank body = measuring.go(level);
                if (body != null) {
                    MEASURING.remove(level);
                    remember(level, body);
                }
            }
        });
    }

    /**
     * The tank with water at this place, null if there is none, or {@link #UNKNOWN}.
     *
     * @param lives whether whoever asks was in a tank there already
     */
    public static @Nullable Tank at(ServerLevel level, BlockPos pos, boolean lives) {
        Tank body = find(level, pos);
        if (body == null) {
            if (!level.hasChunkAt(pos) || !isWater(level.getBlockState(pos))) {
                return level.hasChunkAt(pos) ? null : UNKNOWN;
            }
            // Most water in the world runs far in some direction, or has nothing built around it, which is found out much faster than by measuring it.
            boolean built = lives;
            BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
            for (Direction way : Direction.Plane.HORIZONTAL) {
                cursor.set(pos);
                BlockState there = null;
                for (int i = 0; there == null; i++) {
                    if (i == WIDEST) {
                        return null;
                    }
                    if (!level.hasChunkAt(cursor.move(way))) {
                        return UNKNOWN;
                    }
                    BlockState next = level.getBlockState(cursor);
                    there = isWater(next) ? null : next;
                }
                built |= !there.isAir() && !there.is(ModTags.NATURAL_GROUND);
            }
            if (!built) {
                return null;
            }
            body = measure(level, pos);
        }
        return body == UNKNOWN || body.state == State.TANK ? body : null;
    }

    /** Whatever body of water is at this place, tank or not. Null without water there, or {@link #UNKNOWN}. */
    static @Nullable Tank look(ServerLevel level, BlockPos pos) {
        Tank body = find(level, pos);
        if (body != null) {
            return body;
        }
        if (!level.hasChunkAt(pos)) {
            return UNKNOWN;
        }
        return isWater(level.getBlockState(pos)) ? measure(level, pos) : null;
    }

    private static @Nullable Tank find(ServerLevel level, BlockPos pos) {
        List<Tank> measured = MEASURED.get(level);
        if (measured == null) {
            return null;
        }
        long now = level.getGameTime();
        measured.removeIf(body -> now - body.measuredAt >= FRESH);
        long here = pos.asLong();
        for (Tank body : measured) {
            if (body.water.contains(here)) {
                return body;
            }
        }
        return null;
    }

    private static Tank measure(ServerLevel level, BlockPos start) {
        if (MEASURING.containsKey(level)) {
            return UNKNOWN;
        }
        Measuring measuring = new Measuring(start);
        Tank body = measuring.go(level);
        if (body == null) {
            MEASURING.put(level, measuring);
            return UNKNOWN;
        }
        remember(level, body);
        return body;
    }

    private static void remember(ServerLevel level, Tank body) {
        if (body != UNKNOWN) {
            MEASURED.computeIfAbsent(level, key -> new ArrayList<>()).add(body);
        }
    }

    private static boolean isWater(BlockState state) {
        return state.getFluidState().is(FluidTags.WATER);
    }

    /** A flood through the water, a few blocks in each tick. */
    private static final class Measuring {
        private final LongOpenHashSet water = new LongOpenHashSet();
        private final LongArrayFIFOQueue open = new LongArrayFIFOQueue();
        private final BlockPos.MutableBlockPos from = new BlockPos.MutableBlockPos();
        private final BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        private int walls;
        private int built;
        private int minX;
        private int minY;
        private int minZ;
        private int maxX;
        private int maxY;
        private int maxZ;
        private int lowestLeak = Integer.MAX_VALUE;

        private Measuring(BlockPos start) {
            water.add(start.asLong());
            open.enqueue(start.asLong());
            minX = maxX = start.getX();
            minY = maxY = start.getY();
            minZ = maxZ = start.getZ();
        }

        /** Null while there is more to do. */
        private @Nullable Tank go(ServerLevel level) {
            LevelChunk chunk = null;
            for (int budget = PER_TICK; !open.isEmpty(); budget--) {
                if (budget == 0) {
                    return null;
                }
                from.set(open.dequeueLong());
                for (Direction side : Direction.values()) {
                    next.setWithOffset(from, side);
                    if (water.contains(next.asLong())) {
                        continue;
                    }
                    int x = SectionPos.blockToSectionCoord(next.getX());
                    int z = SectionPos.blockToSectionCoord(next.getZ());
                    if (chunk == null || chunk.getPos().x != x || chunk.getPos().z != z) {
                        chunk = level.getChunkSource().getChunkNow(x, z);
                        if (chunk == null) {
                            return UNKNOWN;
                        }
                    }
                    BlockState state = chunk.getBlockState(next);
                    if (isWater(state)) {
                        water.add(next.asLong());
                        open.enqueue(next.asLong());
                        minX = Math.min(minX, next.getX());
                        maxX = Math.max(maxX, next.getX());
                        minY = Math.min(minY, next.getY());
                        maxY = Math.max(maxY, next.getY());
                        minZ = Math.min(minZ, next.getZ());
                        maxZ = Math.max(maxZ, next.getZ());
                        if (water.size() > MOST_WATER || maxX - minX >= WIDEST || maxZ - minZ >= WIDEST) {
                            return finish(level, State.TOO_BIG);
                        }
                    } else if (!state.getCollisionShape(level, next).isEmpty()) {
                        walls++;
                        if (!state.is(ModTags.NATURAL_GROUND)) {
                            built++;
                        }
                    } else if (side != Direction.UP) {
                        lowestLeak = Math.min(lowestLeak, from.getY());
                    }
                }
            }
            // The highest layer may be half full.
            return finish(level, lowestLeak < maxY ? State.LEAKS : built >= LEAST_BUILT && built * BUILT_SHARE >= walls ? State.TANK : State.NATURAL);
        }

        private Tank finish(ServerLevel level, State state) {
            return new Tank(water, state, level.getGameTime(), new BlockPos(minX, minY, minZ), new BlockPos(maxX, maxY, maxZ));
        }
    }

    public State state() {
        return state;
    }

    /** In blocks of water. */
    public int size() {
        return water.size();
    }

    /** From wall to wall where that is longest, east to west and north to south. */
    public int width() {
        return most.getX() - least.getX() + 1;
    }

    public int length() {
        return most.getZ() - least.getZ() + 1;
    }

    public int depth() {
        return most.getY() - least.getY() + 1;
    }

    public boolean hasRoomFor(DinosaurEntity dinosaur) {
        return Math.min(width(), length()) >= dinosaur.bodyRadius() * ROOM && depth() >= dinosaur.getBbHeight() + OVER_ITS_BACK;
    }

    /** Halfway between its walls, at the floor. */
    public Vec3 middle() {
        return new Vec3((least.getX() + most.getX() + 1) / 2.0, least.getY(), (least.getZ() + most.getZ() + 1) / 2.0);
    }

    /** Which way, level with the water, and how far this has to move to be that far from the walls. With too little room it goes to the middle. */
    public Vec3 wayInside(AABB body, double margin) {
        return new Vec3(shift(body.minX - least.getX() - margin, most.getX() + 1 - margin - body.maxX), 0.0, shift(body.minZ - least.getZ() - margin, most.getZ() + 1 - margin - body.maxZ));
    }

    /** By the room left at the low and at the high end, negative where it reaches beyond. */
    private static double shift(double low, double high) {
        if (low >= 0.0 && high >= 0.0) {
            return 0.0;
        }
        return low + high < 0.0 ? (high - low) / 2.0 : low < 0.0 ? -low : high;
    }

    @Override
    public boolean contains(Vec3 place) {
        return water.contains(BlockPos.asLong(Mth.floor(place.x), Mth.floor(place.y), Mth.floor(place.z)));
    }

    @Override
    public Vec3 randomPlace(RandomSource random) {
        return randomPlace(random, 1);
    }

    /** So many blocks away from the walls, or the middle if there is no such place. */
    public Vec3 randomPlace(RandomSource random, int clearance) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < TRIES; i++) {
            pos.set(cells[random.nextInt(cells.length)]);
            long cell = pos.asLong();
            if (water.contains(BlockPos.offset(cell, clearance, 0, 0)) && water.contains(BlockPos.offset(cell, -clearance, 0, 0))
                && water.contains(BlockPos.offset(cell, 0, 0, clearance)) && water.contains(BlockPos.offset(cell, 0, 0, -clearance))) {
                return Vec3.atCenterOf(pos);
            }
        }
        return new Vec3((least.getX() + most.getX() + 1) / 2.0, pos.getY() + 0.5, (least.getZ() + most.getZ() + 1) / 2.0);
    }

    /** A place in it far from there, for whoever wants to get away. */
    public Vec3 placeAwayFrom(Vec3 threat, RandomSource random, int clearance) {
        Vec3 best = randomPlace(random, clearance);
        for (int i = 1; i < TRIES; i++) {
            Vec3 place = randomPlace(random, clearance);
            if (place.distanceToSqr(threat) > best.distanceToSqr(threat)) {
                best = place;
            }
        }
        return best;
    }

    @Override
    public boolean isConnected() {
        return true;
    }
}
