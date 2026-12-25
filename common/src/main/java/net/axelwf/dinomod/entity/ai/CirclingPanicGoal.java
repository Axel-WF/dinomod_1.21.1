package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.PanicGoal;
import net.minecraft.world.phys.Vec3;

/** Runs in circles when it is hurt, which does not get it anywhere. When it burns it looks for water, like vanilla's animals. Takes the place of the {@link FleeGoal}. */
public final class CirclingPanicGoal extends PanicGoal {
    private static final double RADIUS = 2.5;
    /** From one place on the circle to the next, in radians. */
    private static final float STEP = 50.0F * Mth.DEG_TO_RAD;
    private static final double CLOSE = 1.0;
    /** How far the circle wanders off with every step, in blocks. */
    private static final double DRIFT = 0.4;
    private static final int LEAST_TICKS = 100;
    private static final int MOST_TICKS = 160;

    private final DinosaurEntity dinosaur;
    private Vec3 middle = Vec3.ZERO;
    private float angle;
    private float step;
    private int end;

    public CirclingPanicGoal(DinosaurEntity dinosaur, double speed) {
        super(dinosaur, speed);
        this.dinosaur = dinosaur;
    }

    @Override
    protected boolean shouldPanic() {
        return dinosaur.threat() != null || super.shouldPanic();
    }

    @Override
    protected boolean findRandomPosition() {
        // It is on the circle already, and runs on to where it looks.
        boolean right = mob.getRandom().nextBoolean();
        step = right ? STEP : -STEP;
        Vec3 side = Vec3.directionFromRotation(0.0F, mob.getYRot() + (right ? 90.0F : -90.0F));
        middle = mob.position().add(side.scale(RADIUS));
        angle = (float) Math.atan2(-side.z, -side.x);
        choosePlace();
        return true;
    }

    private void choosePlace() {
        angle += step;
        middle = middle.add((mob.getRandom().nextDouble() - 0.5) * 2.0 * DRIFT, 0.0, (mob.getRandom().nextDouble() - 0.5) * 2.0 * DRIFT);
        posX = middle.x + Math.cos(angle) * RADIUS;
        posY = mob.getY();
        posZ = middle.z + Math.sin(angle) * RADIUS;
    }

    @Override
    public void start() {
        dinosaur.stopIdling();
        super.start();
        end = mob.tickCount + mob.getRandom().nextIntBetweenInclusive(LEAST_TICKS, MOST_TICKS);
    }

    @Override
    public boolean canContinueToUse() {
        return mob.tickCount < end;
    }

    @Override
    public void tick() {
        if (mob.isOnFire() && !mob.getNavigation().isDone()) {
            return;
        }
        if (mob.getNavigation().isDone() || mob.position().subtract(posX, posY, posZ).horizontalDistanceSqr() < CLOSE * CLOSE) {
            choosePlace();
            if (!mob.getNavigation().moveTo(posX, posY, posZ, speedModifier)) {
                // Something is in the way, so the other way round.
                findRandomPosition();
            }
        }
    }

    @Override
    public void stop() {
        super.stop();
        mob.getNavigation().stop();
        if (mob.tickCount >= end) {
            // Otherwise it goes on once it is back on its feet.
            dinosaur.calmDown();
        }
    }
}
