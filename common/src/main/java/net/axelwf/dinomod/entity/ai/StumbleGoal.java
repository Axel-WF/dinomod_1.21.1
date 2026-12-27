package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/** Trips over its own feet now and then while it walks, and more often when it runs. That hurts nobody. Needs the animation {@code trip}. */
public final class StumbleGoal extends Goal {
    /** Seconds of walking and of running until it happens, on average. */
    private static final int WALKING = 32;
    private static final int RUNNING = 12;
    /** It does not happen again for this long, in ticks. */
    private static final int PAUSE = 300;
    /** Compared to its normal walk. Slower than the first is not really walking, and faster than the second is running. */
    private static final double WALKS = 0.5;
    private static final double RUNS = 1.4;

    private final DinosaurEntity dinosaur;
    private final @Nullable GrowthStage until;
    private int next;

    public StumbleGoal(DinosaurEntity dinosaur) {
        this(dinosaur, null);
    }

    /** @param until the age from which on it knows how to walk, or null if it never does */
    public StumbleGoal(DinosaurEntity dinosaur, @Nullable GrowthStage until) {
        this.dinosaur = dinosaur;
        this.until = until;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        double pace = dinosaur.moved().horizontalDistance() / dinosaur.groundSpeed(1.0);
        return pace > WALKS && dinosaur.tickCount >= next && dinosaur.getRandom().nextInt(reducedTickDelay((pace > RUNS ? RUNNING : WALKING) * 20)) == 0
            && (until == null || !dinosaur.growth().hasReached(until)) && dinosaur.onGround() && !dinosaur.isInWater() && !dinosaur.isActing() && hasRoom();
    }

    /** Whether there is flat ground in front of it, and no wall or cliff. */
    private boolean hasRoom() {
        Level level = dinosaur.level();
        BlockPos ahead = BlockPos.containing(dinosaur.position().add(dinosaur.forward().scale(dinosaur.bodyRadius())));
        return level.getBlockState(ahead).getCollisionShape(level, ahead).isEmpty() && level.getFluidState(ahead).isEmpty()
            && level.getBlockState(ahead.below()).isFaceSturdy(level, ahead.below(), Direction.UP);
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.action() == DinosaurAction.TRIP;
    }

    @Override
    public void start() {
        dinosaur.getNavigation().stop();
        dinosaur.perform(DinosaurAction.TRIP);
        next = dinosaur.tickCount + PAUSE;
    }
}
