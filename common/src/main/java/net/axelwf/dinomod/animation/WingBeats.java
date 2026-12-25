package net.axelwf.dinomod.animation;

import net.minecraft.util.Mth;

/** What the wings do in the air: hovering, beating, gliding or diving, whatever fits how fast and how steep it flies. */
final class WingBeats {
    private static final float TICKS_PER_SECOND = 20.0F;
    /** Shares of its normal speed between which hovering turns into flying. */
    private static final float HOVER_UNTIL = 0.15F;
    private static final float FLY_FROM = 0.6F;
    private static final float HOVER_EASING = 0.12F;
    /** Steepness of its way, as the sine of the angle. Steeper up takes work, a bit down is enough to glide. */
    private static final float WORK_FROM = 0.08F;
    private static final float GLIDE_FROM = -0.12F;
    /** It dives when it is this many times faster than normal and falls this steeply. */
    private static final float DIVE_SPEED = 1.2F;
    private static final float DIVE_FROM = -0.42F;
    /** Faster than this many times its normal speed, it keeps beating. */
    private static final float HURRY = 1.15F;
    /** Level flight is a few beats, then a glide. */
    private static final int BEATING_TICKS = 38;
    private static final int GLIDING_TICKS = 70;
    private static final float WORK_BLEND = 1.0F / 9.0F;
    private static final float DIVE_BLEND = 1.0F / 7.0F;
    /** How much faster the wings beat when it works hard. */
    private static final float HARD_WORK = 0.3F;
    /** Where in the cycle the wings come down. */
    private static final float DOWNSTROKE = 0.25F;

    private final float normalSpeed;
    private final float beatTicks;
    private final float hoverTicks;
    private float hover = 1.0F;
    private float hoverO = 1.0F;
    private float work = 1.0F;
    private float workO = 1.0F;
    private float dive;
    private float diveO;
    private float beats;
    private float beatsO;
    private int rhythm;
    private boolean loaded;
    private float load;
    private float loadO;

    /** @param normalSpeed blocks per tick */
    WingBeats(AnimationSet animations, float normalSpeed) {
        this.normalSpeed = normalSpeed;
        this.beatTicks = animations.get("fly").length() * TICKS_PER_SECOND;
        this.hoverTicks = animations.get("hover").length() * TICKS_PER_SECOND;
    }

    /** It just left the ground, at the start of a beat. */
    void start() {
        hover = hoverO = 0.0F;
        work = workO = 1.0F;
        dive = diveO = 0.0F;
        beats = beatsO = 0.0F;
        rhythm = 0;
    }

    /** @param loaded whether it carries something heavy. Only species with {@code fly_carry} and {@code hover_carry} fly differently then */
    void load(boolean loaded) {
        this.loaded = loaded;
    }

    /** @param speed blocks per tick along its way
     *  @param rise blocks per tick upwards */
    void tick(float speed, float rise) {
        hoverO = hover;
        workO = work;
        diveO = dive;
        loadO = load;
        load = Mth.approach(load, loaded ? 1.0F : 0.0F, WORK_BLEND);
        beatsO = beats;
        float pace = speed / normalSpeed;
        float steepness = speed < 1.0E-3F ? 0.0F : rise / speed;
        hover += (1.0F - Mth.clamp((pace - HOVER_UNTIL) / (FLY_FROM - HOVER_UNTIL), 0.0F, 1.0F) - hover) * HOVER_EASING;
        boolean diving = pace > DIVE_SPEED && steepness < DIVE_FROM;
        dive = Mth.approach(dive, diving ? 1.0F : 0.0F, DIVE_BLEND);
        rhythm = (rhythm + 1) % (BEATING_TICKS + GLIDING_TICKS);
        boolean hard = steepness > WORK_FROM || pace > HURRY && steepness > GLIDE_FROM;
        boolean working = hard || steepness > GLIDE_FROM && rhythm < BEATING_TICKS;
        if (hard) {
            rhythm = 0;
        }
        work = Mth.approach(work, working ? 1.0F : 0.0F, WORK_BLEND);
        float effort = 1.0F + HARD_WORK * Mth.clamp(Math.max(steepness * 1.5F, pace - 1.0F), 0.0F, 1.0F);
        beats += effort / Mth.lerp(hover, beatTicks, hoverTicks);
    }

    /** True on the tick the wings come down. */
    boolean hasBeaten() {
        return Math.max(work, hover) * (1.0F - dive) > 0.5F && Mth.floor(beats - DOWNSTROKE) != Mth.floor(beatsO - DOWNSTROKE);
    }

    /** Replaces the whole pose.
     *
     *  @param time seconds, for gliding */
    void pose(Pose pose, AnimationSet set, double time, float partialTick) {
        float beat = Mth.frac(Mth.lerp(partialTick, beatsO, beats));
        Animation fly = set.get("fly");
        fly.replace(pose, beat * fly.length(), 1.0F);
        float strain = smooth(Mth.lerp(partialTick, loadO, load));
        if (strain > 0.0F && set.has("fly_carry")) {
            Animation effort = set.get("fly_carry");
            effort.replace(pose, beat * effort.length(), strain);
        }
        // Small ones never stop beating their wings.
        if (set.has("glide")) {
            Animation glide = set.get("glide");
            glide.replace(pose, (float) (time % glide.length()), smooth(1.0F - Mth.lerp(partialTick, workO, work)));
        }
        // Both cycles start with the wings in the same place, so they can be mixed at any point.
        Animation hovering = set.get("hover");
        hovering.replace(pose, beat * hovering.length(), smooth(Mth.lerp(partialTick, hoverO, hover)));
        if (strain > 0.0F && set.has("hover_carry")) {
            Animation effort = set.get("hover_carry");
            effort.replace(pose, beat * effort.length(), smooth(Mth.lerp(partialTick, hoverO, hover)) * strain);
        }
        if (set.has("dive")) {
            Animation diving = set.get("dive");
            diving.replace(pose, (float) (time % diving.length()), smooth(Mth.lerp(partialTick, diveO, dive)));
        }
    }

    private static float smooth(float weight) {
        return weight * weight * (3.0F - 2.0F * weight);
    }
}
