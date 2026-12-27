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
    /** It falls when it has gone down for this long, so that a step does not count. */
    private static final int MIN_FALL_TICKS = 3;
    /** How much an action keeps the dinosaur from looking around. While it can still walk, it keeps aiming sideways. */
    private static final float ACTION_FOCUS = 0.8F;
    /** The same for charging, which needs its horns pointing ahead. */
    private static final float CHARGE_FOCUS = 0.85F;
    /** How much faster it breathes right before waking up. */
    private static final float RESTLESS_BREATHING = 1.2F;
    private static final float GROGGY_BLEND_SPEED = 0.05F;
    private static final float LIFT_BLEND_SPEED = 1.0F / 6.0F;
    /** When the snout is back in the water in the animation of a leap, in seconds. Its highest point is in the middle. */
    private static final float SPLASH = 1.7F;
    /** A leap that takes longer than this has ended somewhere else, in ticks. */
    private static final int LONGEST_LEAP = 80;

    private final AnimationSet animations;
    /** Null for species without legs. */
    private final @Nullable Gait gait;
    /** Null for species with legs. */
    private final @Nullable Flopping flopping;
    /** Null for species without a jump animation. */
    private final @Nullable Airtime airtime;
    /** Whether it beats its wings while it falls, which only slows it down. */
    private final boolean flutters;
    private int fallTicks;
    private float fluttering;
    private float flutteringO;
    private final Swimming swimming;
    private final DragCycle drag = new DragCycle();
    /** Null for species that do not fly. */
    private final @Nullable WingBeats wings;
    private boolean flies;
    private float lifted;
    private float liftedO;
    /** The animation while it carries something. It keeps the last one until that has faded out. */
    private String carryPose = "carry";
    private float carrying;
    private float carryingO;
    private float perched;
    private float perchedO;
    private final int[] neck;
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
    /** How far the animation of a leap is, in seconds, and how fast it went up at first, in blocks per tick. */
    private float breach;
    private float breachO;
    private float launch;
    private boolean splashed;
    private float jumpSpeed = 1.0F;
    private int landingTicks;
    private float landing;

    /** @param walkStride blocks one walk cycle covers, or 0 if it has no legs
     *  @param runStride blocks one run cycle covers
     *  @param chargeStride blocks one charge cycle covers, or 0 if it never charges
     *  @param swimStride blocks one swimming cycle covers
     *  @param diveStride the same under water, or 0 if it does not dive
     *  @param flightSpeed blocks per tick it normally flies, or 0 if it does not
     *  @param stalkStride blocks one cycle of sneaking covers, or 0 if it never does that
     *  @param lurkStride the same in the water with nothing but its eyes out, or 0 */
    public DinosaurAnimator(AnimationSet animations, int[] neck, float walkStride, float runStride, float chargeStride, float swimStride, float diveStride, float flightSpeed, float stalkStride, float lurkStride) {
        this.animations = animations;
        this.gait = walkStride > 0.0F ? new Gait(animations, walkStride, runStride, chargeStride, stalkStride) : null;
        this.flopping = gait == null ? new Flopping() : null;
        this.airtime = animations.has("jump") ? new Airtime() : null;
        this.flutters = animations.has("flutter");
        this.swimming = new Swimming(swimStride, diveStride, lurkStride, animations.get("swim").length() * TICKS_PER_SECOND);
        this.wings = flightSpeed > 0.0F ? new WingBeats(animations, flightSpeed) : null;
        this.neck = neck;
    }

    /** Starts an action, or ends the current one when given {@link DinosaurAction#NONE}. */
    public void play(DinosaurAction next) {
        acting = next != DinosaurAction.NONE;
        if (acting) {
            action = next;
            actionTicks = next.firstTick();
            breach = 0.0F;
            breachO = 0.0F;
            launch = 0.0F;
            splashed = false;
        }
    }

    /** Skips fading into the current action, because it has been doing that for a while. */
    public void settle() {
        actionWeight = 1.0F;
        actionWeightO = 1.0F;
    }

    /** @param distance blocks walked this tick at scale 1, negative when backing up
     *  @param charging whether it runs with its head down
     *  @param stalking whether it sneaks up on something
     *  @param alive whether it still breathes
     *  @param torpor share of the maximum
     *  @param breath share of what it has in the water. Only for species that live there */
    public void tick(float distance, boolean charging, boolean stalking, boolean knockedOut, boolean alive, float torpor, float breath) {
        this.knockedOut = knockedOut;
        groggyO = groggy;
        groggy = Mth.approach(groggy, Torpor.grogginess(torpor), GROGGY_BLEND_SPEED);
        restless = Torpor.restlessness(torpor);
        breathsO = breaths;
        if (knockedOut && alive) {
            breaths += (1.0F + RESTLESS_BREATHING * restless) / (animations.get("sleep").length() * TICKS_PER_SECOND);
        }
        actionWeightO = actionWeight;
        if (gait != null) {
            gait.tick(distance, isFlying(), charging, stalking);
        } else {
            flopping.tick(breath);
        }
        if (acting) {
            actionTicks++;
        }
        boolean ending = action != DinosaurAction.NONE && !action.isEndless() && !action.leadsOn() && (action == DinosaurAction.BREACH ? breach * TICKS_PER_SECOND : actionTicks) >= animations.get(action.animation()).length() * TICKS_PER_SECOND - FADE_OUT_TICKS;
        actionWeight = acting && !ending
            ? Math.min(actionWeight + 1.0F / FADE_IN_TICKS, 1.0F)
            : Math.max(actionWeight - 1.0F / FADE_OUT_TICKS, 0.0F);
    }

    /**
     * Has to run before {@link #tick}.
     *
     * @param rise blocks it went up this tick
     * @param grounded whether it stands on something, or swims
     * @param jumpSpeed blocks per tick with which it leaves the ground when it jumps
     */
    public void tickAir(float rise, boolean grounded, float jumpSpeed) {
        if (flutters) {
            fallTicks = grounded || rise >= 0.0F ? 0 : fallTicks + 1;
            flutteringO = fluttering;
            fluttering = Mth.approach(fluttering, fallTicks >= MIN_FALL_TICKS ? 1.0F : 0.0F, 1.0F / FADE_IN_TICKS);
        }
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
     * A leap out of the water plays by the share of the flight that is over, so high and low ones both fit. Has to run before {@link #tick}.
     *
     * @param rise blocks it went up this tick
     * @param held whether the water or the ground has it
     */
    public void tickBreach(float rise, boolean held) {
        breachO = breach;
        if (!acting || action != DinosaurAction.BREACH) {
            return;
        }
        launch = Math.max(launch, rise);
        splashed |= held && rise <= 0.0F || actionTicks > LONGEST_LEAP;
        breach = splashed ? breach + 1.0F / TICKS_PER_SECOND : Math.max(breach, Mth.clamp(0.5F - 0.5F * rise / Math.max(launch, 1.0E-3F), 0.0F, 1.0F) * SPLASH);
    }

    public boolean isBreachOver() {
        return breach >= animations.get(DinosaurAction.BREACH.animation()).length();
    }

    /**
     * Has to run before {@link #tick}.
     *
     * @param distance blocks swum this tick at scale 1, negative when backing up
     * @param afloat whether the water carries it
     * @param pushing whether something is in its way
     * @param submersion from 0 at the surface to 1 under water
     * @param lurking whether only its eyes are out
     */
    public void tickWater(float distance, boolean afloat, boolean pushing, float submersion, boolean lurking) {
        swimming.tick(distance, afloat, pushing, submersion, lurking);
    }

    /**
     * Has to run after {@link #tick}.
     *
     * @param cycle share of one cycle it went backwards in this tick
     * @param dragging whether it pulls something with it
     */
    public void tickDragging(float cycle, boolean dragging) {
        drag.tick(cycle, dragging, acting && action.isRooted() && actionWeight == 1.0F);
    }

    /**
     * Has to run after {@link #tick}.
     *
     * @param speed blocks per tick along its way, for an adult
     * @param rise the same upwards
     */
    public void tickFlight(float speed, float rise, boolean airborne) {
        if (wings == null) {
            return;
        }
        // Wings fold and unfold only in the animations for that, so the switch waits until one of them covers the whole body.
        if (!acting || actionWeight == 1.0F) {
            flies = airborne;
        }
        liftedO = lifted;
        lifted = Mth.approach(lifted, flies ? 1.0F : 0.0F, LIFT_BLEND_SPEED);
        if (acting && action == DinosaurAction.TAKE_OFF) {
            wings.start();
        } else {
            wings.tick(speed, rise);
        }
    }

    /** Whether it sits on somebody's shoulder. */
    public void tickPerched(boolean perches) {
        perchedO = perched;
        perched = Mth.approach(perched, perches ? 1.0F : 0.0F, 1.0F / FADE_OUT_TICKS);
    }

    /** @param loaded whether a net hangs under it, so that it flies like somebody who carries a lot */
    public void tickLoad(boolean loaded) {
        if (wings != null) {
            wings.load(loaded);
        }
    }

    /** @param pose the animation for what it has in its claws, its trunk or its mouth, or null if that is nothing */
    public void tickCarrying(@Nullable String pose) {
        if (pose != null) {
            carryPose = pose;
        }
        carryingO = carrying;
        carrying = Mth.approach(carrying, pose != null ? 1.0F : 0.0F, 1.0F / FADE_OUT_TICKS);
    }

    /** True on the tick its wings come down in the air. */
    public boolean flapped() {
        return wings != null && flies && !knockedOut && wings.hasBeaten();
    }

    /** Whether its wings slow it down when it falls. That is up to its species, not to what it does right now. */
    public boolean flutters() {
        return flutters;
    }

    public boolean isSwimming() {
        return swimming.isSwimming();
    }

    /** How much of its body the ground carries, and not the water or its wings, from 0 to 1. */
    public float grounded(float partialTick) {
        return (1.0F - swimming.weight(partialTick)) * (1.0F - Mth.lerp(partialTick, liftedO, lifted));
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
        return gait == null ? 0.0F : gait.running();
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
        return gait != null && !isFlying() && gait.stepped();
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
        if (gait != null) {
            gait.pose(pose, set, (age + partialTick) / TICKS_PER_SECOND, partialTick);
        } else {
            flopping.pose(pose, set, (age + partialTick) / TICKS_PER_SECOND, partialTick);
        }
        if (flies) {
            wings.pose(pose, set, (age + partialTick) / TICKS_PER_SECOND, partialTick);
        }
        swimming.pose(pose, set, (age + partialTick) / TICKS_PER_SECOND, partialTick);
        drag.pose(pose, set, partialTick, swimming.weight(partialTick));
        if (perched + perchedO > 0.0F) {
            Animation shoulder = set.get("shoulder");
            shoulder.replace(pose, (float) ((age + partialTick) / TICKS_PER_SECOND % shoulder.length()), Mth.lerp(partialTick, perchedO, perched));
        }
        if (carrying + carryingO > 0.0F) {
            Animation carry = set.get(carryPose);
            carry.replace(pose, (float) ((age + partialTick) / TICKS_PER_SECOND % carry.length()), Mth.lerp(partialTick, carryingO, carrying));
        }
        Animation stagger = set.get("groggy");
        stagger.add(pose, (float) ((age + partialTick) / TICKS_PER_SECOND % stagger.length()), Mth.lerp(partialTick, groggyO, groggy));
        if (airtime != null) {
            addAirtime(pose, set, partialTick);
        }
        if (fluttering + flutteringO > 0.0F) {
            Animation flutter = set.get("flutter");
            flutter.replace(pose, (float) ((age + partialTick) / TICKS_PER_SECOND % flutter.length()), Mth.lerp(partialTick, flutteringO, fluttering));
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
            float time = action == DinosaurAction.BREACH ? Mth.lerp(partialTick, breachO, breach) : Math.max(actionTicks - 1 + partialTick, 0.0F) / TICKS_PER_SECOND;
            movement.replace(pose, action.isPose() ? 0.0F : action.isEndless() ? time % movement.length() : time, weight);
        }
        if (lying) {
            return;
        }
        float attention = 1.0F - (action.isInvoluntary() ? 1.0F : ACTION_FOCUS) * weight;
        float freedom = gait == null ? 1.0F : 1.0F - CHARGE_FOCUS * gait.charging(partialTick);
        turnHead(pose, headPitch * attention * freedom, headYaw * (action.isRooted() ? attention : 1.0F) * freedom);
    }

    private void turnHead(Pose pose, float pitch, float yaw) {
        for (int bone : neck) {
            pose.rotate(bone, pitch / neck.length, yaw / neck.length, 0.0F);
        }
    }

    /** Overwrites the pose with the one in the middle of an attack that starts from a stand. For whoever has to know before where that comes down. */
    public void poseForAttack(Pose pose, AnimationSet set, DinosaurAction attack, float tick, float headPitch) {
        pose.clear();
        set.get(attack.animation()).replace(pose, tick / TICKS_PER_SECOND, 1.0F);
        turnHead(pose, headPitch * (1.0F - ACTION_FOCUS), 0.0F);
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
