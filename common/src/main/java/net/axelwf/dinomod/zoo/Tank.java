package net.axelwf.dinomod.zoo;

import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A closed body of water that a player has built. Nothing marks it and no block belongs to it: whoever swims asks now and then what water it is
 * in. It is a tank when it has an end in every direction, nothing lets the water out, and enough of its walls did not grow like that, see
 * {@link ModTags#NATURAL_GROUND}. So a pond, a flooded cave or a lake under ice is none. A measurement counts for a while for everybody in
 * the same water, and one that runs far in any direction, like the open sea, is over after a few blocks.
 */
public final class Tank implements Grounds {
    /** What it cannot tell, because not all of the water is loaded. */
    public static final Tank UNKNOWN = new Tank(new LongOpenHashSet(), false, 0L);

    /** How long a measurement counts, in ticks. */
    private static final int FRESH = 200;
    /** The most water and the widest that a tank can be, in blocks. */
    private static final int MOST_WATER = 16384;
    private static final int WIDEST = 48;
    /** So many sides of blocks in its walls have to be built, and one in this many. */
    private static final int LEAST_BUILT = 8;
    private static final int BUILT_SHARE = 10;
    /** Places it looks at to find one away from the walls, or away from somebody. */
    private static final int TRIES = 8;

    private static final Map<ServerLevel, List<Tank>> MEASURED = new WeakHashMap<>();

    private final LongOpenHashSet water;
    /** The same as a list, to pick from. Null for water that is no tank. */
    private final long @Nullable [] cells;
    private final long measuredAt;

    private Tank(LongOpenHashSet water, boolean built, long measuredAt) {
        this.water = water;
        this.cells = built ? water.toLongArray() : null;
        this.measuredAt = measuredAt;
    }

    /** The tank with water at this place, null if there is none, or {@link #UNKNOWN}. */
    public static @Nullable Tank at(ServerLevel level, BlockPos pos) {
        if (!level.hasChunkAt(pos)) {
            return UNKNOWN;
        }
        if (!isWater(level.getBlockState(pos))) {
            return null;
        }
        long now = level.getGameTime();
        List<Tank> measured = MEASURED.computeIfAbsent(level, key -> new ArrayList<>());
        measured.removeIf(body -> now - body.measuredAt >= FRESH);
        long here = pos.asLong();
        for (Tank body : measured) {
            if (body.water.contains(here)) {
                return body.cells == null ? null : body;
            }
        }
        // Most water in the world runs far in some direction, which is found out much faster than by measuring it.
        BlockPos.MutableBlockPos cursor = new BlockPos.MutableBlockPos();
        for (Direction way : Direction.Plane.HORIZONTAL) {
            cursor.set(pos);
            for (int i = 0; ; i++) {
                if (i == WIDEST) {
                    return null;
                }
                if (!level.hasChunkAt(cursor.move(way))) {
                    return UNKNOWN;
                }
                if (!isWater(level.getBlockState(cursor))) {
                    break;
                }
            }
        }
        Tank body = measure(level, pos, now);
        if (body == UNKNOWN) {
            return UNKNOWN;
        }
        measured.add(body);
        return body.cells == null ? null : body;
    }

    private static Tank measure(ServerLevel level, BlockPos start, long now) {
        LongOpenHashSet water = new LongOpenHashSet();
        LongArrayFIFOQueue open = new LongArrayFIFOQueue();
        water.add(start.asLong());
        open.enqueue(start.asLong());
        BlockPos.MutableBlockPos from = new BlockPos.MutableBlockPos();
        BlockPos.MutableBlockPos next = new BlockPos.MutableBlockPos();
        int walls = 0;
        int built = 0;
        int minX = start.getX();
        int maxX = minX;
        int minZ = start.getZ();
        int maxZ = minZ;
        int top = start.getY();
        int lowestLeak = Integer.MAX_VALUE;
        while (!open.isEmpty()) {
            from.set(open.dequeueLong());
            for (Direction side : Direction.values()) {
                next.setWithOffset(from, side);
                if (water.contains(next.asLong())) {
                    continue;
                }
                if (!level.hasChunkAt(next)) {
                    return UNKNOWN;
                }
                BlockState state = level.getBlockState(next);
                if (isWater(state)) {
                    water.add(next.asLong());
                    open.enqueue(next.asLong());
                    minX = Math.min(minX, next.getX());
                    maxX = Math.max(maxX, next.getX());
                    minZ = Math.min(minZ, next.getZ());
                    maxZ = Math.max(maxZ, next.getZ());
                    top = Math.max(top, next.getY());
                    if (water.size() > MOST_WATER || maxX - minX >= WIDEST || maxZ - minZ >= WIDEST) {
                        return new Tank(water, false, now);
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
        return new Tank(water, lowestLeak >= top && built >= LEAST_BUILT && built * BUILT_SHARE >= walls, now);
    }

    private static boolean isWater(BlockState state) {
        return state.getFluidState().is(FluidTags.WATER);
    }

    @Override
    public boolean contains(Vec3 place) {
        return water.contains(BlockPos.asLong((int) Math.floor(place.x), (int) Math.floor(place.y), (int) Math.floor(place.z)));
    }

    /** Away from the walls, if there is room for that. */
    @Override
    public Vec3 randomPlace(RandomSource random) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 0; i < TRIES; i++) {
            pos.set(cells[random.nextInt(cells.length)]);
            if (water.contains(BlockPos.offset(pos.asLong(), 1, 0, 0)) && water.contains(BlockPos.offset(pos.asLong(), -1, 0, 0))
                && water.contains(BlockPos.offset(pos.asLong(), 0, 0, 1)) && water.contains(BlockPos.offset(pos.asLong(), 0, 0, -1))) {
                break;
            }
        }
        return Vec3.atCenterOf(pos);
    }

    /** A place in it far from there, for whoever wants to get away. */
    public Vec3 placeAwayFrom(Vec3 threat, RandomSource random) {
        Vec3 best = randomPlace(random);
        for (int i = 1; i < TRIES; i++) {
            Vec3 place = randomPlace(random);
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
