package net.axelwf.dinomod.entity;

import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * How a species lies in wait, see {@link Hiding}.
 *
 * @param ambush how close it lets prey come, or gets to it, in blocks
 * @param burrow how it digs itself in and waits for whoever comes. Null if it stays above the ground
 * @param stalk how it sneaks up on its target instead. Null if it digs itself in
 * @param lurk how it lies in the water instead of both. Null if it does not
 */
public record Hide(double ambush, @Nullable Burrow burrow, @Nullable Stalk stalk, @Nullable Lurk lurk) {
    public Hide(double ambush, @Nullable Burrow burrow, @Nullable Stalk stalk) {
        this(ambush, burrow, stalk, null);
    }

    /** Ticks its target has to look at it until it has seen through it. */
    int patience() {
        return stalk != null ? stalk.patience() : lurk != null ? lurk.patience() : Integer.MAX_VALUE;
    }

    /**
     * Under the ground, where it cannot move.
     *
     * @param ground what it can dig into
     * @param height how far what still shows reaches up, in blocks at scale 1
     */
    public record Burrow(TagKey<Block> ground, float height) {
    }

    /**
     * Above the ground, with the animations {@code stalk} and {@code stalk_idle}.
     *
     * @param patience ticks its target has to look at it until it has seen through it
     * @param stride blocks one cycle of {@code stalk} covers, at scale 1
     */
    public record Stalk(int patience, float stride) {
    }

    /**
     * At the surface, where only its eyes show, with the animations {@code lurk} and {@code lurk_swim}. It does this with and without a target.
     *
     * @param patience ticks its target has to look at it until it has seen through it
     * @param visible how close somebody has to be to see its eyes, in blocks
     * @param stride blocks one cycle of {@code lurk_swim} covers, at scale 1
     */
    public record Lurk(int patience, double visible, float stride) {
    }
}
