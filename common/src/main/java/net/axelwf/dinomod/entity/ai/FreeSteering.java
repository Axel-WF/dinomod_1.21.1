package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.FreeMotion;
import net.minecraft.util.Mth;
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

    private final DinosaurEntity dinosaur;
    private final FreeMotion motion;
    private float speed;
    private float pitch;
    private float turn;

    public FreeSteering(DinosaurEntity dinosaur, FreeMotion motion) {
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

    /**
     * @param wantedYaw where to head
     * @param wantedPitch how far down, in degrees
     * @param wantedSpeed blocks per second
     * @param brake whether it slows down as hard as it can, instead of drifting
     * @return where it goes this tick, in blocks
     */
    public Vec3 steer(float wantedYaw, float wantedPitch, float wantedSpeed, boolean brake) {
        float turnSpeed = motion.turnSpeed() / TICKS_PER_SECOND * Math.min(1.0F, motion.speed() / Math.max(speed(), 1.0E-3F));
        float wantedTurn = Mth.clamp(Mth.wrapDegrees(wantedYaw - dinosaur.getYRot()) * TURN_EASING, -turnSpeed, turnSpeed);
        turn = Mth.approach(turn, wantedTurn, turnSpeed * TURN_ACCELERATION);
        dinosaur.setYRot(dinosaur.getYRot() + turn);
        dinosaur.yBodyRot = dinosaur.getYRot();
        pitch = Mth.approach(pitch, wantedPitch, motion.pitchSpeed() / TICKS_PER_SECOND);

        float climb = Math.max(-Mth.sin(pitch * Mth.DEG_TO_RAD), 0.0F);
        float wanted = wantedSpeed * (1.0F - CLIMB_COST * climb) / TICKS_PER_SECOND;
        float gain = motion.acceleration() / TICKS_PER_SECOND / TICKS_PER_SECOND;
        float loss = (brake ? motion.braking() : motion.drag() * (1.0F + CLIMB_DRAG * climb)) / TICKS_PER_SECOND / TICKS_PER_SECOND;
        speed = Mth.clamp(wanted, speed - loss, speed + gain);
        return Vec3.directionFromRotation(pitch, dinosaur.getYRot()).scale(speed);
    }
}
