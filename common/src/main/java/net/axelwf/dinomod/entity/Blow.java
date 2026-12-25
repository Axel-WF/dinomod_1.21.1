package net.axelwf.dinomod.entity;

import org.jetbrains.annotations.Nullable;

/**
 * An attack so big that it hits everything in an area, see {@link Striking}. Lengths are in blocks at scale 1.
 *
 * @param action its animation. The bite ticks of that are when it hurts
 * @param ridden the same with somebody on its back, or null if it makes no difference
 * @param reach where it hits
 * @param damage of an adult
 * @param push how fast whoever it hits flies away, in blocks per tick
 * @param lift the same upwards
 */
public record Blow(DinosaurAction action, @Nullable DinosaurAction ridden, Reach reach, float damage, float push, float lift) {
    public Blow(DinosaurAction action, Reach reach, float damage, float push, float lift) {
        this(action, null, reach, damage, push, lift);
    }

    boolean isDoneWith(DinosaurAction some) {
        return some == action || some == ridden;
    }

    public sealed interface Reach permits Arc, Ring {
    }

    /**
     * From one side to the other, with its neck or its tail. Whoever it passes flies to the side it swings to.
     *
     * @param area with distances counted backwards if it is behind
     * @param behind whether it hits what is behind it
     * @param toTheRight which way it swings, seen from the dinosaur
     */
    public record Arc(Mount.BiteArea area, boolean behind, boolean toTheRight) implements Reach {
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
}
