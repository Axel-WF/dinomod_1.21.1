package net.axelwf.dinomod.animation;

import net.minecraft.util.Mth;

/** Standing, walking and running. The legs follow the distance, so the feet do not slide. */
final class Gait {
    private static final float TICKS_PER_SECOND = 20.0F;
    /** Blocks per tick at which the walk fully replaces standing. */
    private static final float WALKING_SPEED = 0.04F;
    private static final float WALK_BLEND_SPEED = 0.25F;
    /** Where the walk turns into the run, from the walk's natural speed (0) to the run's (1). */
    private static final float RUN_FROM = 0.15F;
    private static final float RUN_TO = 0.65F;
    private static final float RUN_BLEND_SPEED = 0.15F;

    private final float walkStride;
    private final float runStride;
    private final float naturalWalk;
    private final float naturalRun;
    private float steps;
    private float stepsO;
    private float walk;
    private float walkO;
    private float run;
    private float runO;

    /** @param walkStride blocks one walk cycle covers
     *  @param runStride blocks one run cycle covers */
    Gait(AnimationSet animations, float walkStride, float runStride) {
        this.walkStride = walkStride;
        this.runStride = runStride;
        this.naturalWalk = walkStride / (animations.get("walk").length() * TICKS_PER_SECOND);
        this.naturalRun = runStride / (animations.get("run").length() * TICKS_PER_SECOND);
    }

    /** @param distance blocks walked this tick at scale 1, negative when backing up
     *  @param flying whether it is in the air. It stays in stride there, so it comes down running */
    void tick(float distance, boolean flying) {
        stepsO = steps;
        walkO = walk;
        runO = run;
        if (flying) {
            return;
        }
        float running = Mth.inverseLerp(Math.abs(distance), naturalWalk, naturalRun);
        run += (Mth.clamp((running - RUN_FROM) / (RUN_TO - RUN_FROM), 0.0F, 1.0F) - run) * RUN_BLEND_SPEED;
        steps += distance / Mth.lerp(run, walkStride, runStride);
        walk += (Math.min(Math.abs(distance) / WALKING_SPEED, 1.0F) - walk) * WALK_BLEND_SPEED;
    }

    /** From 0 for walking to 1 for running. */
    float running() {
        return run;
    }

    /** True on the tick a foot comes down. */
    boolean stepped() {
        return walk > 0.5F && Mth.floor(steps * 2.0F) != Mth.floor(stepsO * 2.0F);
    }

    /** @param time seconds, for breathing */
    void pose(Pose pose, AnimationSet set, double time, float partialTick) {
        float walking = Mth.lerp(partialTick, walkO, walk);
        Animation idle = set.get("idle");
        idle.add(pose, (float) (time % idle.length()), 1.0F - walking);
        // Both cycles start with the same foot landing, so they can be mixed at any point.
        float running = Mth.lerp(partialTick, runO, run);
        float cycle = Mth.frac(Mth.lerp(partialTick, stepsO, steps));
        Animation walkCycle = set.get("walk");
        walkCycle.add(pose, cycle * walkCycle.length(), walking * (1.0F - running));
        Animation runCycle = set.get("run");
        runCycle.add(pose, cycle * runCycle.length(), walking * running);
    }
}
