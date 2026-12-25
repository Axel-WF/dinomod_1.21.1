package net.axelwf.dinomod.animal.ai;

import net.axelwf.dinomod.animal.RemadeAnimal;
import net.axelwf.dinomod.animation.Move;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.phys.Vec3;

/** Trips over its own feet now and then while it walks, and more often when it runs. That hurts nobody. */
public final class StumbleGoal<T extends Animal & RemadeAnimal> extends MoveGoal<T> {
    /** Seconds of walking and of running until it happens, on average. */
    private static final int WALKING = 32;
    private static final int RUNNING = 12;
    /** It does not happen again for this long, in ticks. */
    private static final int PAUSE = 300;
    /** Blocks per tick, after what the ground takes. Slower than this it is not really walking, and faster it runs. */
    private static final double WALKING_SPEED = 0.015;
    private static final double RUNNING_SPEED = 0.05;
    /** Where its head lands, in blocks. */
    private static final double REACH = 1.2;

    private int next;

    public StumbleGoal(T animal, Move trip) {
        super(animal, trip, 1, 1, 1);
    }

    @Override
    public boolean canUse() {
        double speed = animal.getDeltaMovement().horizontalDistance();
        return speed > WALKING_SPEED && animal.tickCount >= next && animal.getRandom().nextInt(reducedTickDelay((speed > RUNNING_SPEED ? RUNNING : WALKING) * 20)) == 0
            && isFree() && hasRoom();
    }

    /** Whether there is flat ground in front of it, and no wall or cliff. */
    private boolean hasRoom() {
        BlockPos ahead = BlockPos.containing(animal.position().add(Vec3.directionFromRotation(0.0F, animal.yBodyRot).scale(REACH)));
        return animal.level().getBlockState(ahead).getCollisionShape(animal.level(), ahead).isEmpty() && animal.level().getFluidState(ahead).isEmpty()
            && animal.level().getBlockState(ahead.below()).isFaceSturdy(animal.level(), ahead.below(), Direction.UP);
    }

    @Override
    public void start() {
        super.start();
        animal.setDeltaMovement(0.0, animal.getDeltaMovement().y, 0.0);
        next = animal.tickCount + PAUSE;
    }
}
