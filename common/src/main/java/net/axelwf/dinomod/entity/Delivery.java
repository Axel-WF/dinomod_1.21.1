package net.axelwf.dinomod.entity;

import java.util.List;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;

/** From mating to the young one, see {@link Breeding}. Only used on the server. */
public interface Delivery {
    /** How many young ones there will be. */
    int litter(RandomSource random);

    /** Starts with these. Returns false if there is no room for them, and then the pair tries again. */
    boolean begin(ServerLevel level, List<Child> children);

    /** Whether the mother still has to wait for them, and does not mate meanwhile. */
    default boolean isUnderway() {
        return false;
    }

    /** Lets time go by. Returns whether they are there now. */
    default boolean advance(ServerLevel level, int ticks) {
        return false;
    }

    /** @param share of the time, from 0 to 1 */
    default void skipTo(float share) {
    }

    /** Those that are on their way. */
    default List<DinosaurEgg> children() {
        return List.of();
    }

    /** From 0 to 1. */
    default float progress() {
        return 0.0F;
    }

    /** Until they are there, in minutes. */
    default float minutesLeft() {
        return 0.0F;
    }

    /** How the mother is while it is underway. */
    default Breeding.Status status() {
        return Breeding.Status.CARRYING;
    }

    default void save(CompoundTag tag) {
    }

    default void load(CompoundTag tag) {
    }

    /**
     * @param genes who it will be. The same as what is inside an egg
     * @param mutated whether one of its colors is new
     */
    record Child(DinosaurEgg genes, boolean mutated) {
    }
}
