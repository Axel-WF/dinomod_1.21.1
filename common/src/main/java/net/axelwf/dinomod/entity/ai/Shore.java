package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Where water is, for those that never go far from it. */
public final class Shore {
    private static final int DIRECTIONS = 8;
    private static final double STEP = 4.0;
    /** How far the search for deep water goes, in blocks. */
    private static final double RANGE = 28.0;
    private static final int WAYS = 16;
    /** What a turn by one degree and a missing block of depth are worth, in blocks of the way there. */
    private static final double TURN_COST = 0.06;
    private static final double DEPTH_COST = 3.0;
    /** The same when the other end of its body would still be over land. */
    private static final double NARROW_COST = 15.0;

    private Shore() {
    }

    /** Whether there is water within this many blocks of a place. */
    public static boolean isNear(Level level, Vec3 place, double distance) {
        if (isWet(level, place)) {
            return true;
        }
        for (double away = Math.min(STEP, distance); away <= distance; away += STEP) {
            for (int i = 0; i < DIRECTIONS; i++) {
                if (isWet(level, place.add(Vec3.directionFromRotation(0.0F, i * 360.0F / DIRECTIONS).scale(away)))) {
                    return true;
                }
            }
        }
        return false;
    }

    private static boolean isWet(Level level, Vec3 place) {
        Haunt.Spot spot = Haunt.spotAt(level, place.x, place.z);
        return spot != null && spot.depth() > 0;
    }

    /**
     * The best place to drag something to, going backwards: near, behind it, deep, and with water below its head as well. Null if there is none.
     *
     * @param depth least blocks of water
     * @param wanted blocks of water with which it would be happy
     * @param length how far in front of its middle its mouth is, in blocks
     */
    static @Nullable Vec3 findDeepWater(DinosaurEntity dinosaur, double depth, double wanted, double length) {
        DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
        Vec3 best = null;
        double cheapest = Double.POSITIVE_INFINITY;
        for (double away = 0.0; away <= RANGE; away += STEP) {
            for (int i = 0; i < (away == 0.0 ? 1 : WAYS); i++) {
                float turn = i * 360.0F / WAYS;
                Vec3 way = Vec3.directionFromRotation(0.0F, dinosaur.yBodyRot + 180.0F + turn);
                Vec3 place = dinosaur.position().add(way.scale(away));
                Haunt.Spot spot = Haunt.spotAt(dinosaur.level(), place.x, place.z);
                if (spot == null || spot.depth() < depth) {
                    continue;
                }
                Haunt.Spot head = Haunt.spotAt(dinosaur.level(), place.x - way.x * length, place.z - way.z * length);
                double cost = away + Mth.abs(Mth.wrapDegrees(turn)) * TURN_COST + Math.max(wanted - spot.depth(), 0.0) * DEPTH_COST + (head == null || head.depth() < 2 ? NARROW_COST : 0.0);
                if (cost < cheapest && (away == 0.0 || navigation.canWalkStraightTo(place))) {
                    cheapest = cost;
                    best = place;
                }
            }
        }
        return best;
    }
}
