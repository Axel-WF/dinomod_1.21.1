package net.axelwf.dinomod.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A calm little swimmer only looks, thinks and steers every few ticks. In between it glides on the way it was going, which costs next to nothing. That
 * is what makes shoals possible. Its hit boxes glide along, and as soon as something happens to it, it lives in every tick again.
 */
final class Gliding {
    /** Whoever is bigger than this from its middle to its end when it is grown up does not do that, in blocks. */
    private static final float SMALL = 1.0F;
    /** Ticks from one thought to the next, for the closest player within these distances, in blocks, and for everybody else. */
    private static final double CLOSE = 10.0;
    private static final int CLOSE_PACE = 2;
    private static final double NEAR = 32.0;
    private static final int NEAR_PACE = 4;
    private static final int FAR_PACE = 6;

    private final DinosaurEntity dinosaur;
    /** Asked for in every tick, so it is only worked out once. */
    private @Nullable Boolean small;
    private int left;
    private int glided;
    private int span = 1;

    Gliding(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Whether its species lives in the water and is so small that hardly anybody notices any of this. */
    boolean isSmallSwimmer() {
        return isSmallInWater() && !dinosaur.crawls();
    }

    /** The same, or so small and walking on the bottom. */
    boolean isSmallInWater() {
        if (small == null) {
            small = dinosaur.diving().isAquatic() && dinosaur.grownRadius() < SMALL;
        }
        return small;
    }

    /** How many ticks have passed since it steered the last time. */
    int span() {
        return span;
    }

    /** Returns whether that was all it does in this tick. */
    boolean glide() {
        if (left > 0 && isPossible() && isFree(dinosaur.getDeltaMovement())) {
            left--;
            glided++;
            dinosaur.glide(dinosaur.getDeltaMovement());
            return true;
        }
        span = glided + 1;
        glided = 0;
        left = isPossible() ? pace() - 1 : 0;
        return false;
    }

    private boolean isPossible() {
        return !dinosaur.level().isClientSide && isSmallSwimmer() && dinosaur.isDiving() && dinosaur.isCalm() && !dinosaur.isActing() && !dinosaur.diving().isLeaping() && dinosaur.residing().roamsFreely();
    }

    private int pace() {
        double nearest = Double.MAX_VALUE;
        for (Player player : dinosaur.level().players()) {
            nearest = Math.min(nearest, player.distanceToSqr(dinosaur));
        }
        return nearest < CLOSE * CLOSE ? CLOSE_PACE : nearest < NEAR * NEAR ? NEAR_PACE : FAR_PACE;
    }

    /** Whether there is nothing but water right ahead, so that it can go there without looking for whatever it could run into. */
    boolean isFree(Vec3 step) {
        Vec3 nose = dinosaur.diving().center().add(step).add(dinosaur.forward().scale(dinosaur.bodyRadius()));
        BlockPos pos = BlockPos.containing(nose);
        BlockState state = dinosaur.level().getBlockState(pos);
        return state.getFluidState().is(FluidTags.WATER) && state.getCollisionShape(dinosaur.level(), pos).isEmpty();
    }
}
