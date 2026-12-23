package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

/** Where the mouth of a plant eater touches the ground, and how it gets it to a place. */
final class Mouth {
    /** How exactly it has to face the place, in degrees. */
    private static final float AIM = 8.0F;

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

    /** Turns towards this block, and returns whether it faces it. */
    boolean aimAt(BlockPos block) {
        return dinosaur.turnTowards(Vec3.atBottomCenterOf(block)) < AIM;
    }
}
