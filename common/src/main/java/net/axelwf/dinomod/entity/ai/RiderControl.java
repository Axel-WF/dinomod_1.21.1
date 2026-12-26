package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Mount;
import net.axelwf.dinomod.entity.Physique;
import net.axelwf.dinomod.mixin.LivingEntityAccessor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Turns the rider's keys into the movement of something heavy. The keys pick a direction from where the rider looks,
 * and the dinosaur walks a curve until it faces that way. Without keys it stands, so the rider can look and shoot around.
 */
public final class RiderControl {
    private static final float BACK_UP_SPEED = -0.8F;
    /** Share of the missing angle it turns per tick, so it straightens out gently. */
    private static final float TURN_EASING = 0.2F;
    /** Share of its turning speed it has left in the middle of a jump. */
    private static final float AIR_TURNING = 0.4F;
    /** Ticks into a lunge during which it still turns to where the rider looks, until the jaws come down. */
    private static final int AIM_TICKS = 8;

    /** How far ahead it looks for walls. */
    private static final double LOOK_TICKS = 2.0;

    private final DinosaurEntity dinosaur;
    private final Mount mount;
    private float speed;
    private float turn;

    public RiderControl(DinosaurEntity dinosaur, Mount mount) {
        this.dinosaur = dinosaur;
        this.mount = mount;
    }

    public void reset() {
        speed = 0.0F;
        turn = 0.0F;
    }

    /** Goes on at this speed, after something else has moved it. */
    public void resume(float speed) {
        this.speed = speed;
    }

    /** What to pass to {@code setSpeed}, negative when backing up. */
    public float speed() {
        return speed;
    }

    public void tick(Player rider) {
        if (dinosaur.charging().isActive()) {
            dinosaur.charging().steer(rider.getYRot(), rider.zza < 0.0F);
            speed = dinosaur.charging().input();
            turn = 0.0F;
            return;
        }
        Physique.Agility agility = dinosaur.physique().agility();
        float ahead = Math.signum(rider.zza);
        float side = Math.signum(rider.xxa);
        boolean walking = !dinosaur.isRooted() && !dinosaur.stations().isAnyoneAsleep() && (ahead != 0.0F || side != 0.0F);
        float heading = rider.getYRot();
        if (walking && ahead >= 0.0F) {
            heading -= (float) Mth.atan2(side, ahead) * Mth.RAD_TO_DEG;
        }
        float missing = walking || isAiming() ? Mth.wrapDegrees(heading - dinosaur.getYRot()) : 0.0F;
        float turnSpeed = agility.turnSpeed() * (dinosaur.canJump() && !dinosaur.onGround() ? AIR_TURNING : 1.0F);
        float wantedTurn = Mth.clamp(missing * TURN_EASING, -turnSpeed, turnSpeed);
        turn = isAiming() ? wantedTurn : Mth.approach(turn, wantedTurn, agility.turnAcceleration());
        dinosaur.setYRot(dinosaur.getYRot() + turn);

        float wanted = 0.0F;
        if (walking) {
            float pace = ahead < 0.0F ? BACK_UP_SPEED : dinosaur.riding().isSprinting() ? mount.runSpeed() : mount.walkSpeed();
            wanted = pace * (float) dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED) * dinosaur.vigor()
                * Math.max(Mth.cos(missing * Mth.DEG_TO_RAD), DinosaurMoveControl.MIN_SPEED_WHILE_TURNING);
        }
        if (wanted > 0.0F && dinosaur.elbowroom().runsIntoWall(dinosaur.getDeltaMovement().horizontalDistance() * LOOK_TICKS)) {
            wanted = 0.0F;
            speed = 0.0F;
        }
        speed = Mth.clamp(wanted, speed - agility.braking(), speed + agility.acceleration());
        if (((LivingEntityAccessor) rider).dinomod$isJumping()) {
            dinosaur.jump();
        }
    }

    /** Whether its action follows the rider's eyes. */
    private boolean isAiming() {
        DinosaurAction action = dinosaur.action();
        return action == DinosaurAction.ROAR || action.isRooted() && !action.isInvoluntary() && !action.isWhip() && action != DinosaurAction.LAND && action != DinosaurAction.PIN && !action.isRoll() && !dinosaur.striking().isAside() && dinosaur.actionTicks() < AIM_TICKS;
    }
}
