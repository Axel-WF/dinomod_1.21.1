package net.axelwf.dinomod.animation;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.Torpor;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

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
    /** How much faster it breathes right before waking up. */
    private static final float RESTLESS_BREATHING = 1.2F;
    private static final float GROGGY_BLEND_SPEED = 0.05F;

    private final AnimationSet animations;
    /** Null for species without a jump animation. */
    private final @Nullable Airtime airtime;
    private final Swimming swimming;
    /** Null for species that do not fly. */
    private final @Nullable WingBeats wings;
    private boolean flies;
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
    private float groggy;
    private float groggyO;
    private float restless;
    /** Sleeping breaths so far. */
    private double breaths;
    private double breathsO;
    private boolean knockedOut;
    private float actionWeight;
    private float actionWeightO;
    private DinosaurAction action = DinosaurAction.NONE;
    private boolean acting;
    private int actionTicks;
    private float jumpSpeed = 1.0F;
    private int landingTicks;
    private float landing;

    /** @param walkStride blocks one walk cycle covers
     *  @param runStride blocks one run cycle covers
     *  @param swimStride blocks one swimming cycle covers
     *  @param diveStride the same under water, or 0 if it does not dive
     *  @param flightSpeed blocks per tick it normally flies, or 0 if it does not */
    public DinosaurAnimator(AnimationSet animations, int[] neck, float walkStride, float runStride, float swimStride, float diveStride, float flightSpeed) {
        this.animations = animations;
        this.airtime = animations.has("jump") ? new Airtime() : null;
        this.swimming = new Swimming(swimStride, diveStride, animations.get("swim").length() * TICKS_PER_SECOND);
        this.wings = flightSpeed > 0.0F ? new WingBeats(animations, flightSpeed) : null;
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
            actionTicks = next.firstTick();
        }
    }

    /** @param distance blocks walked this tick at scale 1, negative when backing up
     *  @param torpor share of the maximum */
    public void tick(float distance, boolean knockedOut, float torpor) {
        this.knockedOut = knockedOut;
        groggyO = groggy;
        groggy = Mth.approach(groggy, Torpor.grogginess(torpor), GROGGY_BLEND_SPEED);
        restless = Torpor.restlessness(torpor);
        breathsO = breaths;
        if (knockedOut) {
            breaths += (1.0F + RESTLESS_BREATHING * restless) / (animations.get("sleep").length() * TICKS_PER_SECOND);
        }
        stepsO = steps;
        walkO = walk;
        actionWeightO = actionWeight;
        runO = run;
        // In the air it stays in stride, so it comes down running.
        if (!isFlying()) {
            stride(distance);
        }
        if (acting) {
            actionTicks++;
        }
        boolean ending = action != DinosaurAction.NONE && !action.isEndless() && actionTicks >= animations.get(action.animation()).length() * TICKS_PER_SECOND - FADE_OUT_TICKS;
        actionWeight = acting && !ending
            ? Math.min(actionWeight + 1.0F / FADE_IN_TICKS, 1.0F)
            : Math.max(actionWeight - 1.0F / FADE_OUT_TICKS, 0.0F);
    }

    private void stride(float distance) {
        float running = Mth.inverseLerp(Math.abs(distance), naturalWalk, naturalRun);
        run += (Mth.clamp((running - RUN_FROM) / (RUN_TO - RUN_FROM), 0.0F, 1.0F) - run) * RUN_BLEND_SPEED;
        steps += distance / Mth.lerp(run, walkStride, runStride);
        walk += (Math.min(Math.abs(distance) / WALKING_SPEED, 1.0F) - walk) * 0.25F;
    }

    /**
     * Has to run before {@link #tick}.
     *
     * @param rise blocks it went up this tick
     * @param grounded whether it stands on something, or swims
     * @param jumpSpeed blocks per tick with which it leaves the ground when it jumps
     */
    public void tickAir(float rise, boolean grounded, float jumpSpeed) {
        if (airtime == null) {
            return;
        }
        this.jumpSpeed = jumpSpeed;
        airtime.tick(rise, grounded);
        landingTicks++;
        if (airtime.hasLanded()) {
            landingTicks = 0;
            landing = Math.min(airtime.impact() / jumpSpeed, 1.0F);
        }
    }

    /**
     * Has to run before {@link #tick}.
     *
     * @param distance blocks swum this tick at scale 1, negative when backing up
     * @param afloat whether the water carries it
     * @param pushing whether something is in its way
     * @param submersion from 0 at the surface to 1 under water
     */
    public void tickWater(float distance, boolean afloat, boolean pushing, float submersion) {
        swimming.tick(distance, afloat, pushing, submersion);
    }

    /**
     * Has to run after {@link #tick}.
     *
     * @param speed blocks per tick along its way
     * @param rise blocks per tick upwards
     */
    public void tickFlight(float speed, float rise, boolean airborne) {
        if (wings == null) {
            return;
        }
        // Wings fold and unfold only in the animations for that, so the switch waits until one of them covers the whole body.
        if (!acting || actionWeight == 1.0F) {
            flies = airborne;
        }
        if (acting && action == DinosaurAction.TAKE_OFF) {
            wings.start();
        } else {
            wings.tick(speed, rise);
        }
    }

    /** True on the tick its wings come down in the air. */
    public boolean flapped() {
        return wings != null && flies && !knockedOut && wings.hasBeaten();
    }

    public boolean isSwimming() {
        return swimming.isSwimming();
    }

    /** True on the tick the tail starts a new beat in the water. */
    public boolean stroked() {
        return swimming.hasBeaten();
    }

    /** Whether it is in the middle of a jump or a fall, and not just on its way down a step. */
    private boolean isFlying() {
        return airtime != null && airtime.isFlying();
    }

    /** True on the tick it comes down from a jump or a fall. */
    public boolean landed() {
        return airtime != null && airtime.hasLanded();
    }

    public int actionTicks() {
        return actionTicks;
    }

    /** From 0 for walking to 1 for running. */
    public float running() {
        return run;
    }

    /** Falling and getting up start or end lying down. The switch happens under them, once they fully cover the body. */
    private boolean isLying() {
        boolean covered = actionTicks > FADE_IN_TICKS;
        if (acting && (action == DinosaurAction.FALL || action == DinosaurAction.CRASH)) {
            return covered;
        }
        return knockedOut && !(acting && action == DinosaurAction.TUMBLE) || acting && action == DinosaurAction.WAKE && !covered;
    }

    /** True on the tick a sleeping breath starts. */
    public boolean breathed() {
        return isLying() && Mth.floor(breaths) != Mth.floor(breathsO);
    }

    /** True on the tick a foot comes down. */
    public boolean stepped() {
        return walk > 0.5F && !isFlying() && Mth.floor(steps * 2.0F) != Mth.floor(stepsO * 2.0F);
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
        if (flies) {
            wings.pose(pose, set, (age + partialTick) / TICKS_PER_SECOND, partialTick);
        }
        swimming.pose(pose, set, (age + partialTick) / TICKS_PER_SECOND, partialTick);
        Animation stagger = set.get("groggy");
        stagger.add(pose, (float) ((age + partialTick) / TICKS_PER_SECOND % stagger.length()), Mth.lerp(partialTick, groggyO, groggy));
        if (airtime != null) {
            addAirtime(pose, set, partialTick);
        }

        boolean lying = isLying();
        if (lying) {
            Animation sleep = set.get("sleep");
            sleep.replace(pose, (float) Mth.frac(Mth.lerp(partialTick, breathsO, breaths)) * sleep.length(), 1.0F);
            Animation stir = set.get("stir");
            stir.add(pose, (float) ((age + partialTick) / TICKS_PER_SECOND % stir.length()), restless);
        }

        float weight = Mth.lerp(partialTick, actionWeightO, actionWeight);
        if (weight > 0.0F) {
            weight = weight * weight * (3.0F - 2.0F * weight);
            Animation movement = set.get(action.animation());
            float time = Math.max(actionTicks - 1 + partialTick, 0.0F) / TICKS_PER_SECOND;
            movement.replace(pose, action.isEndless() ? time % movement.length() : time, weight);
        }
        if (lying) {
            return;
        }
        float attention = 1.0F - (action.isInvoluntary() ? 1.0F : ACTION_FOCUS) * weight;
        float pitch = headPitch * attention / neck.length;
        float yaw = headYaw * (action.isRooted() ? attention : 1.0F) / neck.length;
        for (int bone : neck) {
            pose.rotate(bone, pitch, yaw, 0.0F);
        }
    }

    /** The jump animation is a scale from rising at full speed, over the highest point in its middle, to falling as fast. */
    private void addAirtime(Pose pose, AnimationSet set, float partialTick) {
        Animation jump = set.get("jump");
        float falling = Mth.clamp(0.5F - 0.5F * airtime.speed(partialTick) / jumpSpeed, 0.0F, 1.0F);
        jump.replace(pose, falling * jump.length(), airtime.weight(partialTick));
        float landed = (landingTicks + partialTick) / TICKS_PER_SECOND;
        Animation impact = set.get("jump_land");
        if (landed < impact.length()) {
            impact.add(pose, landed, landing);
        }
    }
}
