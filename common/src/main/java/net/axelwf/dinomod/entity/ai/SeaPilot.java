package net.axelwf.dinomod.entity.ai;

import java.util.ArrayDeque;
import java.util.Arrays;
import java.util.function.ToDoubleFunction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Gets a big swimmer going again that is stuck between shallows. {@link WayFinder} only looks along straight lines. This one searches a map of the
 * bottom around it for a way that is wide and deep enough for its whole body, but only while it does not get on.
 */
public final class SeaPilot {
    /** It is stuck when it gets no further than this in so many ticks, whatever it does there, in blocks. */
    private static final double PROGRESS = 2.0;
    private static final int STUCK_TICKS = 50;
    /** How long it follows the map at most, and how often it looks at it. */
    private static final int HELP_TICKS = 160;
    private static final int LOOK_INTERVAL = 10;
    /** The map: blocks per place, and how many places from its middle to the edge. */
    private static final int CELL = 2;
    private static final int RADIUS = 24;
    private static final int SIZE = 2 * RADIUS + 1;
    /** So many places around it can be the first one, because it may sit on a shallow that is no place itself. */
    private static final int START = 3;
    /** Blocks on the way that are worth one block closer to where it wants to be. */
    private static final double DETOUR = 0.05;
    private static final double SPARE = 0.5;
    /** This close to what it wants is good enough to not look at shallower water, in blocks. */
    private static final double CLOSE = 4.0;
    private static final int[][] STEPS = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}};

    private final DinosaurEntity dinosaur;
    private Vec3 last = Vec3.ZERO;
    private int movedAt;
    private int askedAt = -STUCK_TICKS;
    private int until;
    private int nextLook;
    private Vec3 next = Vec3.ZERO;
    private boolean arrived;

    /**
     * @param next as far as it can go straight on the way there
     * @param cost of the best place it gets to
     */
    private record Way(Vec3 next, double cost) {
    }

    public SeaPilot(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /**
     * For every tick in which it wants to get somewhere.
     *
     * @param cost how many blocks a place is away from what it wants
     * @return whether it steers it in this tick, because it was stuck
     */
    public boolean steer(ToDoubleFunction<Vec3> cost, float blocksPerSecond) {
        arrived = false;
        if (dinosaur.tickCount - askedAt >= STUCK_TICKS || dinosaur.position().subtract(last).horizontalDistance() > PROGRESS) {
            last = dinosaur.position();
            movedAt = dinosaur.tickCount;
        }
        askedAt = dinosaur.tickCount;
        if (dinosaur.tickCount >= until) {
            if (dinosaur.tickCount - movedAt < STUCK_TICKS) {
                return false;
            }
            movedAt = dinosaur.tickCount;
            until = dinosaur.tickCount + HELP_TICKS;
            nextLook = 0;
        }
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            // Where all of it can go under, or at least where it fits through at the surface.
            Way way = find(cost, dinosaur.getBbHeight() + SPARE);
            Way shallow = way != null && way.cost < CLOSE ? null : find(cost, dinosaur.swimDepth() - dinosaur.diving().belly() + SPARE);
            if (shallow != null && (way == null || shallow.cost < way.cost - CLOSE)) {
                way = shallow;
            }
            arrived = way != null && way.next.subtract(dinosaur.diving().center()).horizontalDistance() <= CELL;
            if (way == null || arrived) {
                until = 0;
                return false;
            }
            next = way.next;
        }
        dinosaur.diving().swimStraight(next, blocksPerSecond);
        return true;
    }

    /** Whether it was stuck and is now at the best place it can get to. */
    public boolean hasArrived() {
        return arrived;
    }

    /** The way to the best place it gets to, or null if there is no water like that around it. */
    private @Nullable Way find(ToDoubleFunction<Vec3> cost, double depth) {
        Vec3 center = dinosaur.diving().center();
        // 0 is unknown, 1 is water, 2 is too shallow.
        byte[] places = new byte[SIZE * SIZE];
        int[] from = new int[SIZE * SIZE];
        int[] steps = new int[SIZE * SIZE];
        Arrays.fill(from, -1);
        ArrayDeque<Integer> open = new ArrayDeque<>();
        for (int ring = 0; ring <= START && open.isEmpty(); ring++) {
            for (int x = -ring; x <= ring; x++) {
                for (int z = -ring; z <= ring; z++) {
                    int place = index(RADIUS + x, RADIUS + z);
                    if (Math.max(Math.abs(x), Math.abs(z)) == ring && isFree(places, place, center, depth)) {
                        from[place] = place;
                        open.add(place);
                    }
                }
            }
        }
        int best = -1;
        double lowest = Double.POSITIVE_INFINITY;
        while (!open.isEmpty()) {
            int place = open.poll();
            double here = cost.applyAsDouble(at(place, center)) + steps[place] * CELL * DETOUR;
            if (here < lowest) {
                lowest = here;
                best = place;
            }
            for (int[] step : STEPS) {
                int x = place % SIZE + step[0];
                int z = place / SIZE + step[1];
                if (x < 0 || z < 0 || x >= SIZE || z >= SIZE || from[index(x, z)] >= 0 || !isFree(places, index(x, z), center, depth)) {
                    continue;
                }
                from[index(x, z)] = place;
                steps[index(x, z)] = steps[place] + 1;
                open.add(index(x, z));
            }
        }
        if (best < 0) {
            return null;
        }
        int place = best;
        while (from[place] != place && !isStraight(places, place, center, depth)) {
            place = from[place];
        }
        return new Way(at(place, center), lowest);
    }

    private static int index(int x, int z) {
        return z * SIZE + x;
    }

    private static Vec3 at(int place, Vec3 center) {
        return center.add((place % SIZE - RADIUS) * CELL, 0.0, (place / SIZE - RADIUS) * CELL);
    }

    private boolean isStraight(byte[] places, int place, Vec3 center, double depth) {
        int x = place % SIZE - RADIUS;
        int z = place / SIZE - RADIUS;
        int length = Math.max(Math.abs(x), Math.abs(z));
        // The first ones may be the shallow it sits on.
        for (int i = Math.min(START, length); i <= length; i++) {
            if (!isFree(places, index(RADIUS + Math.round((float) x * i / length), RADIUS + Math.round((float) z * i / length)), center, depth)) {
                return false;
            }
        }
        return true;
    }

    /** Whether there is enough water below its whole width. */
    private boolean isFree(byte[] places, int place, Vec3 center, double depth) {
        if (places[place] == 0) {
            Vec3 there = at(place, center);
            double side = dinosaur.getBbWidth() / 2.0;
            boolean free = true;
            for (int i = 0; i < 9 && free; i++) {
                free = isDeep(Mth.floor(there.x + (i % 3 - 1) * side), Mth.floor(there.z + (i / 3 - 1) * side), depth);
            }
            places[place] = (byte) (free ? 1 : 2);
        }
        return places[place] == 1;
    }

    private boolean isDeep(int x, int z, double depth) {
        Level level = dinosaur.level();
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return false;
        }
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        return surface - level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) >= depth && level.getFluidState(new BlockPos(x, surface - 1, z)).is(FluidTags.WATER);
    }
}
