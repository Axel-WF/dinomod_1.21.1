package net.axelwf.dinomod.animation;

import net.minecraft.util.Mth;

/** Whether a body swims, how fast, and how far its tail has beaten. The beat follows the distance, like steps on land. */
final class Swimming {
    /** It has to float or stand for this many ticks, so that waves and the shore do not make it flicker. */
    private static final int SETTLE_TICKS = 4;
    private static final float BLEND_SPEED = 1.0F / 6.0F;
    /** Share of its natural speed at which it stops drifting and really swims. */
    private static final float FULL_PACE = 0.5F;
    private static final float PACE_BLEND_SPEED = 0.15F;
    private static final float MIN_WEIGHT = 1.0E-3F;
    /** Share of its natural speed at which the tail beats at least while it swims, even if something is in the way. */
    private static final float SLOWEST_BEAT = 0.3F;
    /** Share of the difference by which it blends per tick when it goes under or comes up. */
    private static final float DEPTH_EASING = 0.12F;

    private static final float LURK_BLEND_SPEED = 0.08F;

    private final float surfaceStride;
    private final float diveStride;
    private final float lurkStride;
    private final float ticks;
    private boolean started;
    private boolean swimming;
    private int doubt;
    private float weight;
    private float weightO;
    private float pace;
    private float paceO;
    private float beats;
    private float beatsO;
    private float depth;
    private float depthO;
    private float lurk;
    private float lurkO;

    /** @param surfaceStride blocks one beat to both sides covers at the surface
     *  @param diveStride the same under water, or 0 if it does not dive
     *  @param lurkStride the same with nothing but its eyes out, or 0 if it never does that
     *  @param ticks how long one beat takes in the first two animations */
    Swimming(float surfaceStride, float diveStride, float lurkStride, float ticks) {
        this.surfaceStride = surfaceStride;
        this.diveStride = diveStride;
        this.lurkStride = lurkStride;
        this.ticks = ticks;
    }

    /** @param distance blocks swum this tick at scale 1, negative when backing up
     *  @param pushing whether it swims against something
     *  @param submersion from 0 at the surface to 1 under water
     *  @param lurking whether only its eyes are out */
    void tick(float distance, boolean afloat, boolean pushing, float submersion, boolean lurking) {
        if (!started) {
            started = true;
            swimming = afloat;
            weight = afloat ? 1.0F : 0.0F;
            depth = submersion;
        }
        depthO = depth;
        depth += (submersion - depth) * DEPTH_EASING;
        lurkO = lurk;
        lurk = Mth.approach(lurk, lurking && lurkStride > 0.0F ? 1.0F : 0.0F, LURK_BLEND_SPEED);
        float stride = Mth.lerp(depth, lurk > 0.0F ? Mth.lerp(lurk, surfaceStride, lurkStride) : surfaceStride, diveStride);
        float naturalSpeed = stride / ticks;
        weightO = weight;
        paceO = pace;
        beatsO = beats;
        doubt = afloat == swimming ? 0 : doubt + 1;
        if (doubt > SETTLE_TICKS) {
            swimming = afloat;
            doubt = 0;
        }
        weight = Mth.approach(weight, swimming ? 1.0F : 0.0F, BLEND_SPEED);
        float wanted = pushing ? 1.0F : Math.min(Math.abs(distance) / (naturalSpeed * FULL_PACE), 1.0F);
        pace += (wanted - pace) * PACE_BLEND_SPEED;
        float slowest = pace * SLOWEST_BEAT * naturalSpeed;
        beats += (distance < -slowest ? distance : Math.max(distance, slowest)) / stride;
    }

    boolean isSwimming() {
        return swimming;
    }

    /** True on the tick the tail starts a new beat. */
    boolean hasBeaten() {
        return swimming && pace > 0.5F && Mth.floor(beats) != Mth.floor(beatsO);
    }

    /** How much the water carries it, from 0 to 1. */
    float weight(float partialTick) {
        return Mth.lerp(partialTick, weightO, weight);
    }

    /** @param time seconds, for drifting */
    void pose(Pose pose, AnimationSet set, double time, float partialTick) {
        float swim = weight(partialTick);
        if (swim <= 0.0F) {
            return;
        }
        float beat = Mth.frac(Mth.lerp(partialTick, beatsO, beats));
        float moving = Mth.lerp(partialTick, paceO, pace);
        float under = Mth.lerp(partialTick, depthO, depth);
        // Each animation covers part of the ones before it. Diving is the last one, so swimming gets its share of what that leaves.
        float dive = moving * under;
        play(pose, set.get("swim_idle"), time, swim);
        if (under > MIN_WEIGHT) {
            play(pose, set.get("dive_idle"), time, swim * under);
        }
        Animation stroke = set.get("swim");
        stroke.replace(pose, beat * stroke.length(), dive < 1.0F ? swim * (moving - dive) / (1.0F - dive) : 0.0F);
        if (under > MIN_WEIGHT) {
            Animation divingStroke = set.get("dive");
            divingStroke.replace(pose, beat * divingStroke.length(), swim * dive);
        }
        float lurking = Mth.lerp(partialTick, lurkO, lurk) * (1.0F - under) * swim;
        if (lurking > 0.0F) {
            play(pose, set.get("lurk"), time, lurking);
            Animation creeping = set.get("lurk_swim");
            creeping.replace(pose, beat * creeping.length(), lurking * moving);
        }
    }

    private static void play(Pose pose, Animation loop, double time, float weight) {
        loop.replace(pose, (float) (time % loop.length()), weight);
    }
}
