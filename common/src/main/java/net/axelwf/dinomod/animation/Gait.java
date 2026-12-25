package net.axelwf.dinomod.animation;

import net.minecraft.util.Mth;

/** Standing, walking, running, charging and stalking. The legs follow the distance, so the feet do not slide. */
final class Gait {
    private static final float TICKS_PER_SECOND = 20.0F;
    /** Blocks per tick at which the walk fully replaces standing. */
    private static final float WALKING_SPEED = 0.04F;
    private static final float WALK_BLEND_SPEED = 0.25F;
    /** Where the walk turns into the run, from the walk's natural speed (0) to the run's (1). */
    private static final float RUN_FROM = 0.15F;
    private static final float RUN_TO = 0.65F;
    private static final float RUN_BLEND_SPEED = 0.15F;
    private static final float STALK_BLEND_SPEED = 0.2F;

    private final float walkStride;
    private final float runStride;
    private final float chargeStride;
    private final float stalkStride;
    private final float naturalWalk;
    private final float naturalRun;
    private float steps;
    private float stepsO;
    private float walk;
    private float walkO;
    private float run;
    private float runO;
    private float charge;
    private float chargeO;
    private float stalk;
    private float stalkO;

    /** @param walkStride blocks one walk cycle covers
     *  @param runStride blocks one run cycle covers
     *  @param chargeStride blocks one charge cycle covers, or 0 if it never charges
     *  @param stalkStride blocks one cycle of sneaking covers, or 0 if it never does that */
    Gait(AnimationSet animations, float walkStride, float runStride, float chargeStride, float stalkStride) {
        this.walkStride = walkStride;
        this.runStride = runStride;
        this.chargeStride = chargeStride;
        this.stalkStride = stalkStride;
        this.naturalWalk = walkStride / (animations.get("walk").length() * TICKS_PER_SECOND);
        this.naturalRun = runStride / (animations.get("run").length() * TICKS_PER_SECOND);
    }

    /** @param distance blocks walked this tick at scale 1, negative when backing up
     *  @param flying whether it is in the air. It stays in stride there, so it comes down running
     *  @param charging whether it runs with its head down
     *  @param stalking whether it sneaks up on something */
    void tick(float distance, boolean flying, boolean charging, boolean stalking) {
        stepsO = steps;
        walkO = walk;
        runO = run;
        chargeO = charge;
        stalkO = stalk;
        if (flying) {
            return;
        }
        float running = Mth.inverseLerp(Math.abs(distance), naturalWalk, naturalRun);
        run += (Mth.clamp((running - RUN_FROM) / (RUN_TO - RUN_FROM), 0.0F, 1.0F) - run) * RUN_BLEND_SPEED;
        // Gets its head down long before it is as fast as in the run.
        charge += ((charging ? Mth.clamp(running, 0.0F, 1.0F) : 0.0F) - charge) * RUN_BLEND_SPEED;
        stalk += ((stalking && stalkStride > 0.0F ? 1.0F : 0.0F) - stalk) * STALK_BLEND_SPEED;
        steps += distance / Mth.lerp(stalk, Mth.lerp(charge, Mth.lerp(run, walkStride, runStride), chargeStride), stalkStride);
        walk += (Math.min(Math.abs(distance) / WALKING_SPEED, 1.0F) - walk) * WALK_BLEND_SPEED;
    }

    /** From 0 for walking to 1 for running. */
    float running() {
        return run;
    }

    /** How much it has its head down to charge, from 0 to 1. */
    float charging(float partialTick) {
        return Mth.lerp(partialTick, chargeO, charge);
    }

    /** True on the tick a foot comes down. */
    boolean stepped() {
        return walk > 0.5F && Mth.floor(steps * 2.0F) != Mth.floor(stepsO * 2.0F);
    }

    /** @param time seconds, for breathing */
    void pose(Pose pose, AnimationSet set, double time, float partialTick) {
        float walking = Mth.lerp(partialTick, walkO, walk);
        float stalking = Mth.lerp(partialTick, stalkO, stalk);
        float upright = 1.0F - stalking;
        Animation idle = set.get("idle");
        idle.add(pose, (float) (time % idle.length()), (1.0F - walking) * upright);
        // All cycles start with the same foot landing, so they can be mixed at any point.
        float running = Mth.lerp(partialTick, runO, run);
        float charging = charging(partialTick);
        float cycle = Mth.frac(Mth.lerp(partialTick, stepsO, steps));
        Animation walkCycle = set.get("walk");
        walkCycle.add(pose, cycle * walkCycle.length(), walking * (1.0F - running) * (1.0F - charging) * upright);
        Animation runCycle = set.get("run");
        runCycle.add(pose, cycle * runCycle.length(), walking * running * (1.0F - charging) * upright);
        if (charging > 0.0F) {
            Animation chargeCycle = set.get("charge");
            chargeCycle.add(pose, cycle * chargeCycle.length(), walking * charging * upright);
        }
        if (stalking > 0.0F) {
            Animation stalkCycle = set.get("stalk");
            stalkCycle.add(pose, cycle * stalkCycle.length(), walking * stalking);
            Animation waiting = set.get("stalk_idle");
            waiting.add(pose, (float) (time % waiting.length()), (1.0F - walking) * stalking);
        }
    }
}
