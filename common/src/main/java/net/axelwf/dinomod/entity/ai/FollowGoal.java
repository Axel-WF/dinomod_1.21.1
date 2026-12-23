package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.FollowOwnerGoal;
import net.minecraft.world.phys.Vec3;

/** Walks after its owner, around trees if it can and through them once it is stuck. */
public final class FollowGoal extends FollowOwnerGoal {
    /** It is stuck when it does not get this many blocks further in that many ticks. */
    private static final double PROGRESS = 2.0;
    private static final int PATIENCE = 60;
    private static final int PUSH_TICKS = 100;
    /** Without a path it stops and starts all the time. Only a longer break means that it had arrived. */
    private static final int BREAK_TICKS = 20;

    private final DinosaurEntity dinosaur;
    private Vec3 lastPlace = Vec3.ZERO;
    private int lastProgress;
    private int lastTick;

    public FollowGoal(DinosaurEntity dinosaur, double speed, float startDistance, float stopDistance) {
        super(dinosaur, speed, startDistance, stopDistance);
        this.dinosaur = dinosaur;
    }

    @Override
    public void tick() {
        super.tick();
        int now = dinosaur.tickCount;
        if (now - lastTick > BREAK_TICKS || dinosaur.position().distanceTo(lastPlace) > PROGRESS) {
            lastPlace = dinosaur.position();
            lastProgress = now;
        } else if (now - lastProgress > PATIENCE) {
            dinosaur.trees().pushThrough(PUSH_TICKS);
            lastProgress = now;
        }
        lastTick = now;
    }
}
