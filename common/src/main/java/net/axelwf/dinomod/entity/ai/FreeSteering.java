package net.axelwf.dinomod.entity.ai;

import java.util.function.Supplier;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.FreeMotion;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/** Turns wishes into the way a heavy body really takes when no ground holds it: in curves, both sideways and up and down. */
public final class FreeSteering {
    private static final float TICKS_PER_SECOND = 20.0F;
    /** Share of the missing angle it turns per tick, so it straightens out gently. */
    private static final float TURN_EASING = 0.2F;
    /** Share of its turning speed by which that can change per tick. */
    private static final float TURN_ACCELERATION = 0.25F;
    /** Share of its normal speed it loses on the steepest way up. */
    private static final float CLIMB_COST = 0.35F;
    /** Times its drag, what a steep climb takes from it when it is faster than it can fly by itself. */
    private static final float CLIMB_DRAG = 3.0F;
    private static final float MAX_PITCH = 85.0F;
    /** Blocks per second under which braking turns into backing up. */
    private static final float ALMOST_STILL = 1.5F;
    /** How far a drugged one strays off its way, in degrees, and how fast. */
    private static final float WOBBLE = 14.0F;
    private static final float WOBBLE_SPEED = 0.13F;

    private final DinosaurEntity dinosaur;
    private final Supplier<FreeMotion> motion;
    private float speed;
    private float pitch;
    private float turn;

    /** @param motion how it moves at its age */
    public FreeSteering(DinosaurEntity dinosaur, Supplier<FreeMotion> motion) {
        this.dinosaur = dinosaur;
        this.motion = motion;
    }

    /** Goes on from how it already moves, in blocks per tick. */
    public void start(Vec3 velocity) {
        speed = (float) velocity.length();
        pitch = speed < 1.0E-3F ? 0.0F : pitchOf(velocity);
        turn = 0.0F;
    }

    /** Degrees of a way up or down. Like everywhere in the game, down is positive. */
    public static float pitchOf(Vec3 way) {
        return (float) -(Mth.atan2(way.y, way.horizontalDistance()) * Mth.RAD_TO_DEG);
    }

    /** Degrees of the direction a way leads to. */
    public static float yawOf(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    /** Blocks per second along its way, negative when backing up. */
    public float speed() {
        return speed * TICKS_PER_SECOND;
    }

    /** Degrees its way leads down. */
    public float pitch() {
        return pitch;
    }

    /** Something took part of its speed. */
    public void slow(float share) {
        speed *= share;
    }

    /** Runs into something above or below it, which leaves only the level part of its speed. */
    public void level() {
        speed *= Mth.cos(pitch * Mth.DEG_TO_RAD);
        pitch = 0.0F;
    }

    /** What its rider's keys ask for: forward goes where the rider looks, up and down as well. */
    public Course ride(Player rider) {
        FreeMotion motion = this.motion.get();
        float ahead = Math.signum(rider.zza);
        float side = Math.signum(rider.xxa);
        if (ahead < 0.0F) {
            return new Course(rider.getYRot(), 0.0F, speed() > ALMOST_STILL ? 0.0F : -motion.backSpeed(), true);
        }
        if (ahead == 0.0F && side == 0.0F) {
            return new Course(dinosaur.getYRot(), 0.0F, 0.0F, false);
        }
        float yaw = rider.getYRot() - (float) Mth.atan2(side, ahead) * Mth.RAD_TO_DEG;
        float pitch = ahead > 0.0F ? Mth.clamp(rider.getXRot(), -MAX_PITCH, MAX_PITCH) : 0.0F;
        return new Course(yaw, pitch, ahead > 0.0F && dinosaur.riding().isSprinting() ? motion.sprintSpeed() : motion.speed(), false);
    }

    /** Follows a course as well as it can right now, and returns where it goes this tick, in blocks. */
    public Vec3 follow(Course course) {
        float yaw = course.yaw();
        float pitch = course.pitch();
        float groggy = dinosaur.grogginess();
        if (groggy > 0.0F) {
            float sway = dinosaur.tickCount * WOBBLE_SPEED;
            yaw += Mth.sin(sway) * WOBBLE * groggy;
            pitch += Mth.sin(sway * 1.7F) * WOBBLE * groggy;
        }
        return steer(yaw, pitch, course.speed() * dinosaur.vigor(), course.brake());
    }

    private Vec3 steer(float wantedYaw, float wantedPitch, float wantedSpeed, boolean brake) {
        FreeMotion motion = this.motion.get();
        // Whoever only steers now and then makes up for the ticks in between.
        int ticks = dinosaur.ticksOfGliding();
        float turnSpeed = motion.turnSpeed() / TICKS_PER_SECOND * Math.min(1.0F, motion.speed() / Math.max(speed(), 1.0E-3F)) * ticks;
        float wantedTurn = Mth.clamp(Mth.wrapDegrees(wantedYaw - dinosaur.getYRot()) * Math.min(TURN_EASING * ticks, 1.0F), -turnSpeed, turnSpeed);
        turn = Mth.approach(turn, wantedTurn, turnSpeed * TURN_ACCELERATION * ticks);
        dinosaur.setYRot(dinosaur.getYRot() + turn);
        dinosaur.yBodyRot = dinosaur.getYRot();
        pitch = Mth.approach(pitch, wantedPitch, motion.pitchSpeed() / TICKS_PER_SECOND * ticks);

        float climb = Math.max(-Mth.sin(pitch * Mth.DEG_TO_RAD), 0.0F);
        float wanted = wantedSpeed * (1.0F - CLIMB_COST * climb) / TICKS_PER_SECOND;
        float gain = motion.acceleration() / TICKS_PER_SECOND / TICKS_PER_SECOND * ticks;
        float loss = (brake ? motion.braking() : motion.drag() * (1.0F + CLIMB_DRAG * climb)) / TICKS_PER_SECOND / TICKS_PER_SECOND * ticks;
        speed = Mth.clamp(wanted, speed - loss, speed + gain);
        return Vec3.directionFromRotation(pitch, dinosaur.getYRot()).scale(speed);
    }
}
