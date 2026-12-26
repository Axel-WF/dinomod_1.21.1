package net.axelwf.dinomod.nest;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What a species wants around its nest, or what belongs around a dig site. Each looks for the best place near a point of the grid, before that land exists. */
public enum NestSpot implements StringRepresentable {
    /** Flat, with nothing around it. */
    OPEN {
        @Override
        public @Nullable Site find(NestLand land, double radius, RandomSource random) {
            return findFlat(land, radius, random, 2);
        }
    },
    /** Behind a fallen trunk and bushes. */
    HIDDEN {
        @Override
        public @Nullable Site find(NestLand land, double radius, RandomSource random) {
            return findFlat(land, radius, random, 3);
        }
    },
    /** Next to boulders, or whatever else its biome has instead. */
    ROCKS {
        @Override
        public @Nullable Site find(NestLand land, double radius, RandomSource random) {
            return findFlat(land, radius, random, 3);
        }
    },
    /** Dry, and not steeper than one can walk. */
    SLOPE {
        @Override
        public @Nullable Site find(NestLand land, double radius, RandomSource random) {
            return findFlat(land, radius, random, STEEP);
        }
    },
    /** On the bottom of the sea. */
    SEABED {
        @Override
        public @Nullable Site find(NestLand land, double radius, RandomSource random) {
            for (int i = 0; i < TRIES; i++) {
                BlockPos place = land.random(random, SEARCH);
                if (!land.isRightBiome(place)) {
                    continue;
                }
                place = land.ground(place);
                if (place.getY() <= land.seaLevel() - SUNKEN && land.unevenness(place, radius) <= STEEP && land.hasWater(place.getX(), place.getZ())) {
                    return new Site(place, place);
                }
            }
            return null;
        }
    },
    /** Right above the water of a river or a swamp. */
    WATERSIDE {
        @Override
        public @Nullable Site find(NestLand land, double radius, RandomSource random) {
            int slowLooks = 0;
            for (int i = 0; i < TRIES; i++) {
                BlockPos start = land.random(random, SEARCH);
                if (!land.isRightBiome(start)) {
                    continue;
                }
                float first = random.nextFloat() * 360.0F;
                boolean wet = land.isWater(start.getX(), start.getZ());
                if (wet && !land.isOpenWater(start.getX(), start.getZ())) {
                    continue;
                }
                for (int side = 0; side < SIDES; side++) {
                    Vec3 way = Vec3.directionFromRotation(0.0F, first + side * 360.0F / SIDES);
                    // Where the water ends in this direction, or where it begins.
                    for (int distance = 4; distance <= BANK_SEARCH; distance += 4) {
                        if (land.isWater(start.getX() + Mth.floor(way.x * distance), start.getZ() + Mth.floor(way.z * distance)) == wet) {
                            continue;
                        }
                        if (!wet && !land.isOpenWater(start.getX() + Mth.floor(way.x * (distance + SHALLOWS)), start.getZ() + Mth.floor(way.z * (distance + SHALLOWS)))) {
                            break;
                        }
                        double nest = wet ? distance + radius + 1.0 : distance - radius - 3.0;
                        BlockPos place = land.ground(start.getX() + Mth.floor(way.x * nest), start.getZ() + Mth.floor(way.z * nest));
                        int above = place.getY() - land.seaLevel();
                        if (land.isNear(place) && above >= 0 && above <= HIGHEST_BANK && land.isDry(place, radius) && land.unevenness(place, radius) <= 3 && slowLooks++ < MOST_SLOW_LOOKS) {
                            int water = wet ? distance - 4 : distance;
                            if (land.hasWater(start.getX() + Mth.floor(way.x * water), start.getZ() + Mth.floor(way.z * water))) {
                                return new Site(place, start);
                            }
                        }
                        break;
                    }
                }
            }
            return null;
        }
    },
    /** The highest place around. */
    HIGH {
        @Override
        public @Nullable Site find(NestLand land, double radius, RandomSource random) {
            BlockPos best = null;
            for (int i = 0; i < CLIMBS; i++) {
                BlockPos place = land.random(random, SEARCH);
                if (!land.isRightBiome(place)) {
                    continue;
                }
                place = land.ground(place);
                for (int step = 16; step >= 4; step /= 2) {
                    BlockPos higher = place;
                    do {
                        place = higher;
                        for (int side = 0; side < SIDES; side++) {
                            Vec3 way = Vec3.directionFromRotation(0.0F, side * 360.0F / SIDES).scale(step);
                            BlockPos next = land.ground(place.getX() + (int) Math.round(way.x), place.getZ() + (int) Math.round(way.z));
                            higher = next.getY() > higher.getY() && land.isNear(next) ? next : higher;
                        }
                    } while (higher != place);
                }
                if (place.getY() >= land.seaLevel() + LOWEST_PEAK && (best == null || place.getY() > best.getY()) && land.isRightBiome(place) && land.unevenness(place, radius) <= LEDGE) {
                    best = place;
                }
            }
            return best == null ? null : new Site(best, best);
        }
    },
    /** At an edge that goes straight down. */
    CLIFF {
        @Override
        public @Nullable Site find(NestLand land, double radius, RandomSource random) {
            for (int i = 0; i < CLIFF_TRIES; i++) {
                BlockPos place = land.random(random, SEARCH);
                if (!land.isRightBiome(place) || land.isWater(place.getX(), place.getZ())) {
                    continue;
                }
                place = land.ground(place);
                for (int side = 0; side < SIDES; side++) {
                    Vec3 way = Vec3.directionFromRotation(0.0F, side * 360.0F / SIDES);
                    // Twice, because once could be a hole.
                    if (isBelow(land, place, way.scale(radius + EDGE)) && isBelow(land, place, way.scale(radius + EDGE * 2.0)) && land.unevenness(place, radius) <= LEDGE) {
                        return new Site(place, place);
                    }
                }
            }
            return null;
        }
    },
    /** On the floor of a cave. */
    CAVE {
        @Override
        public @Nullable Site find(NestLand land, double radius, RandomSource random) {
            for (int i = 0; i < CLIFF_TRIES; i++) {
                BlockPos place = land.caveFloor(land.random(random, SEARCH / 2), random);
                if (place != null && land.isRightBiome(place)) {
                    return new Site(place, place);
                }
            }
            return null;
        }
    };

    public static final Codec<NestSpot> CODEC = StringRepresentable.fromEnum(NestSpot::values);
    /** How far from its point of the grid it looks, in blocks. */
    static final int SEARCH = 72;
    private static final int TRIES = 24;
    /** By how many blocks a slope may go up and down. */
    private static final int STEEP = 6;
    /** How deep below the sea its bottom is at least. */
    private static final int SUNKEN = 6;
    private static final int CLIFF_TRIES = 48;
    private static final int CLIMBS = 10;
    private static final int SIDES = 8;
    /** Up to here it walks through a river to find its bank. */
    private static final int BANK_SEARCH = 72;
    private static final int HIGHEST_BANK = 3;
    private static final int MOST_SLOW_LOOKS = 4;
    /** How far past the bank it has to be open water. */
    private static final int SHALLOWS = 6;
    /** How far above the sea a high place is at least. */
    private static final int LOWEST_PEAK = 40;
    /** How uneven the rock may be on which a ledge gets built. */
    private static final int LEDGE = 6;
    /** How far next to the nest a cliff has to begin, and how deep it has to be. */
    private static final double EDGE = 6.0;
    private static final int DROP = 10;

    /** @param radius of the nest, in blocks */
    public abstract @Nullable Site find(NestLand land, double radius, RandomSource random);

    /** Whether the ground around it gets its shape from the nest. There is none in a cave. */
    public boolean isOutside() {
        return this != CAVE;
    }

    /** Whether it lies on bare rock high above everything. */
    boolean isLedge() {
        return this == HIGH || this == CLIFF;
    }

    private static boolean isBelow(NestLand land, BlockPos place, Vec3 way) {
        return place.getY() - land.ground(place.getX() + Mth.floor(way.x), place.getZ() + Mth.floor(way.z)).getY() >= DROP;
    }

    private static @Nullable Site findFlat(NestLand land, double radius, RandomSource random, int unevenness) {
        BlockPos best = null;
        int least = unevenness + 1;
        for (int i = 0; i < TRIES && least > 1; i++) {
            BlockPos place = land.random(random, SEARCH);
            if (!land.isRightBiome(place)) {
                continue;
            }
            place = land.ground(place);
            if (land.isDry(place, radius) && land.unevenness(place, radius) < least) {
                least = land.unevenness(place, radius);
                best = place;
            }
        }
        return best == null ? null : new Site(best, best);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /**
     * @param nest where its middle stands
     * @param home a place in the biome it belongs to. For a river that is not the bank
     */
    public record Site(BlockPos nest, BlockPos home) {
    }
}
