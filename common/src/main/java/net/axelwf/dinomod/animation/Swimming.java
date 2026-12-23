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
    /** Share of its natural speed at which the tail beats at least while it swims, even if something is in the way. */
    private static final float SLOWEST_BEAT = 0.3F;

    private final float stride;
    private final float naturalSpeed;
    private boolean swimming;
    private int doubt;
    private float weight;
    private float weightO;
    private float pace;
    private float paceO;
    private float beats;
    private float beatsO;

    /** @param stride blocks one beat to both sides covers
     *  @param length ticks one beat takes in the animation */
    Swimming(float stride, float length) {
        this.stride = stride;
        this.naturalSpeed = stride / length;
    }

    /** @param distance blocks swum this tick at scale 1, negative when backing up
     *  @param pushing whether it swims against something */
    void tick(float distance, boolean afloat, boolean pushing) {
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

    /** @param time seconds, for drifting */
    void pose(Pose pose, AnimationSet set, double time, float partialTick) {
        float swim = Mth.lerp(partialTick, weightO, weight);
        if (swim <= 0.0F) {
            return;
        }
        Animation drift = set.get("swim_idle");
        drift.replace(pose, (float) (time % drift.length()), swim);
        Animation stroke = set.get("swim");
        stroke.replace(pose, Mth.frac(Mth.lerp(partialTick, beatsO, beats)) * stroke.length(), swim * Mth.lerp(partialTick, paceO, pace));
    }
}
