package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Where the mouth of a plant eater touches the ground, and how it gets it to a place. */
final class Mouth {
    /** How exactly it has to face the place, in degrees. */
    private static final float AIM = 8.0F;
    /** The same for {@link #lineUp}, and how exactly it has to stand in front of it, in blocks. */
    private static final float EXACT_AIM = 6.0F;
    private static final double PRECISION = 0.6;
    private static final double SPEED = 1.2;
    private static final float BACK_UP_SPEED = -0.5F;

    private final DinosaurEntity dinosaur;
    private final double distance;

    /** @param distance how far in front of its centre its mouth reaches the ground, in blocks at scale 1 */
    Mouth(DinosaurEntity dinosaur, double distance) {
        this.dinosaur = dinosaur;
        this.distance = distance;
    }

    double reach() {
        return distance * dinosaur.getScale();
    }

    /** That far away in this direction, at its own height. */
    Vec3 at(Vec3 direction, double distance) {
        return dinosaur.position().add(direction.scale(distance));
    }

    /** What it has in front of it right now. */
    Vec3 ahead() {
        return at(dinosaur.forward(), reach());
    }

    /** Walks to where it can reach this block. */
    void walkTo(BlockPos block) {
        Vec3 way = Vec3.atBottomCenterOf(block).subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        if (way.length() > reach() + 1.0) {
            Vec3 place = dinosaur.position().add(way.normalize().scale(way.length() - reach()));
            dinosaur.getNavigation().moveTo(place.x, block.getY(), place.z, 1.0);
        }
    }

    /** Steps closer to this block or back from it until it can reach it, and turns towards it. Has to be called every tick. Returns whether it stands right. */
    boolean lineUp(BlockPos block) {
        Vec3 place = Vec3.atBottomCenterOf(block);
        Vec3 way = place.subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        double missing = way.length() - reach();
        if (missing > PRECISION) {
            Vec3 closer = dinosaur.position().add(way.normalize().scale(missing));
            dinosaur.getMoveControl().setWantedPosition(closer.x, closer.y, closer.z, SPEED);
            return false;
        }
        float angle = dinosaur.turnTowards(place);
        if (missing < -PRECISION) {
            dinosaur.getMoveControl().strafe(BACK_UP_SPEED, 0.0F);
            return false;
        }
        return angle <= EXACT_AIM;
    }

    /** Turns towards this block, and returns whether it faces it. */
    boolean aimAt(BlockPos block) {
        return dinosaur.turnTowards(Vec3.atBottomCenterOf(block)) < AIM;
    }
}
