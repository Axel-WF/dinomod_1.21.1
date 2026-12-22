package net.axelwf.dinomod.animation;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.minecraft.util.Mth;

/**
 * Decides what a dinosaur's body is doing and blends it into one pose. Runs on both sides:
 * the client draws the pose, and the server uses it to place hitboxes.
 */
public final class DinosaurAnimator {
    private static final float TICKS_PER_SECOND = 20.0F;
    private static final int FADE_IN_TICKS = 3;
    private static final int FADE_OUT_TICKS = 5;
    /** Blocks per tick at which the walk fully replaces standing. */
    private static final float WALKING_SPEED = 0.04F;
    /** Where the walk turns into the run, from the walk's natural speed (0) to the run's (1). */
    private static final float RUN_FROM = 0.15F;
    private static final float RUN_TO = 0.65F;
    private static final float RUN_BLEND_SPEED = 0.15F;
    /** How much an action keeps the dinosaur from looking around. While it can still walk, it keeps aiming sideways. */
    private static final float ACTION_FOCUS = 0.8F;

    private final AnimationSet animations;
    private final int[] neck;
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
    private float actionWeight;
    private float actionWeightO;
    private DinosaurAction action = DinosaurAction.NONE;
    private boolean acting;
    private int actionTicks;

    /** @param walkStride blocks one walk cycle covers
     *  @param runStride blocks one run cycle covers */
    public DinosaurAnimator(AnimationSet animations, int[] neck, float walkStride, float runStride) {
        this.animations = animations;
        this.neck = neck;
        this.walkStride = walkStride;
        this.runStride = runStride;
        this.naturalWalk = walkStride / (animations.get("walk").length() * TICKS_PER_SECOND);
        this.naturalRun = runStride / (animations.get("run").length() * TICKS_PER_SECOND);
    }

    /** Starts an action, or ends the current one when given {@link DinosaurAction#NONE}. */
    public void play(DinosaurAction next) {
        acting = next != DinosaurAction.NONE;
        if (acting) {
            action = next;
            actionTicks = 0;
        }
    }

    /** @param distance blocks walked this tick at normal size, negative when backing up */
    public void tick(float distance) {
        stepsO = steps;
        walkO = walk;
        actionWeightO = actionWeight;
        runO = run;
        float running = Mth.inverseLerp(Math.abs(distance), naturalWalk, naturalRun);
        run += (Mth.clamp((running - RUN_FROM) / (RUN_TO - RUN_FROM), 0.0F, 1.0F) - run) * RUN_BLEND_SPEED;
        steps += distance / Mth.lerp(run, walkStride, runStride);
        walk += (Math.min(Math.abs(distance) / WALKING_SPEED, 1.0F) - walk) * 0.25F;
        if (acting) {
            actionTicks++;
        }
        boolean ending = action != DinosaurAction.NONE && actionTicks >= animations.get(action.animation()).length() * TICKS_PER_SECOND - FADE_OUT_TICKS;
        actionWeight = acting && !ending
            ? Math.min(actionWeight + 1.0F / FADE_IN_TICKS, 1.0F)
            : Math.max(actionWeight - 1.0F / FADE_OUT_TICKS, 0.0F);
    }

    public int actionTicks() {
        return actionTicks;
    }

    /** From 0 for walking to 1 for running. */
    public float running() {
        return run;
    }

    /** True on the tick a foot comes down. */
    public boolean stepped() {
        return walk > 0.5F && Mth.floor(steps * 2.0F) != Mth.floor(stepsO * 2.0F);
    }

    /**
     * Overwrites the pose with the current one.
     *
     * @param set the animations to play, which the client may have reloaded
     * @param age ticks for breathing, equal on both sides
     * @param headYaw turn of the head from the body, in radians
     */
    public void pose(Pose pose, AnimationSet set, double age, float partialTick, float headYaw, float headPitch) {
        pose.clear();
        float walking = Mth.lerp(partialTick, walkO, walk);
        Animation idle = set.get("idle");
        idle.add(pose, (float) ((age + partialTick) / TICKS_PER_SECOND % idle.length()), 1.0F - walking);
        // Both cycles start with the same foot landing, so they can be mixed at any point.
        float running = Mth.lerp(partialTick, runO, run);
        float cycle = Mth.frac(Mth.lerp(partialTick, stepsO, steps));
        Animation walkCycle = set.get("walk");
        walkCycle.add(pose, cycle * walkCycle.length(), walking * (1.0F - running));
        Animation runCycle = set.get("run");
        runCycle.add(pose, cycle * runCycle.length(), walking * running);

        float weight = Mth.lerp(partialTick, actionWeightO, actionWeight);
        if (weight > 0.0F) {
            weight = weight * weight * (3.0F - 2.0F * weight);
            set.get(action.animation()).replace(pose, Math.max(actionTicks - 1 + partialTick, 0.0F) / TICKS_PER_SECOND, weight);
        }
        float pitch = headPitch * (1.0F - ACTION_FOCUS * weight) / neck.length;
        float yaw = headYaw * (action.isRooted() ? 1.0F - ACTION_FOCUS * weight : 1.0F) / neck.length;
        for (int bone : neck) {
            pose.rotate(bone, pitch, yaw, 0.0F);
        }
    }
}
