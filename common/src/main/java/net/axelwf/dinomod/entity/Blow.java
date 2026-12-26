package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.entity.hitbox.HitRegion;
import org.jetbrains.annotations.Nullable;

/**
 * An attack that hits everything in an area once, see {@link Striking}. Lengths are in blocks at scale 1.
 *
 * @param action its animation. A species may swing the same way at another moment, see {@code ticks}
 * @param ridden the same with somebody on its back, or null if it makes no difference
 * @param ticks when it hurts, or null if that is as usual for the action
 * @param reach where it hits
 * @param damage as a multiple of its attack damage
 * @param push how fast whoever it hits flies away, in blocks per tick
 * @param lift the same upwards
 * @param pause ticks until it can do this again, or 0
 */
public record Blow(DinosaurAction action, @Nullable DinosaurAction ridden, @Nullable Ticks ticks, Reach reach, float damage, float push, float lift, int pause) {
    public Blow(DinosaurAction action, @Nullable DinosaurAction ridden, @Nullable Ticks ticks, Reach reach, float damage, float push, float lift) {
        this(action, ridden, ticks, reach, damage, push, lift, 0);
    }

    public Blow(DinosaurAction action, Reach reach, float damage, float push, float lift) {
        this(action, null, null, reach, damage, push, lift);
    }

    public Blow(DinosaurAction action, Ticks ticks, Reach reach, float damage, float push, float lift) {
        this(action, null, ticks, reach, damage, push, lift);
    }

    boolean isDoneWith(DinosaurAction some) {
        return some == action || some == ridden;
    }

    public sealed interface Reach permits Arc, Ring, Sweep {
    }

    /** The first and the last tick of the animation in which it hurts. */
    public record Ticks(int first, int last) {
    }

    /**
     * From one side to the other, with its neck, its jaws or its tail. Whoever it passes flies to the side it swings to.
     *
     * @param area what it reaches, counted along its direction
     * @param angle degrees between where its body faces and that direction, positive to its right. 180 is behind it
     * @param toTheRight which way it swings, seen from the dinosaur
     */
    public record Arc(Mount.BiteArea area, float angle, boolean toTheRight) implements Reach {
        boolean behind() {
            return Math.abs(angle) > 90.0F;
        }
    }

    /**
     * All around its front feet, once they come down. Only for whoever is close to the ground.
     *
     * @param ahead from its center to the middle of the ring
     * @param full up to there it does all of its damage
     * @param far where it ends, with a third of that
     * @param height how far above the ground it still throws somebody over
     */
    public record Ring(float ahead, float full, float far, float height) implements Reach {
    }
    /**
     * Whatever this part of its body meets while the animation turns it around, measured from the animation. Whoever it meets flies along with it: the
     * smaller compared to itself, the farther.
     */
    public record Sweep(HitRegion region) implements Reach {
    }
}
