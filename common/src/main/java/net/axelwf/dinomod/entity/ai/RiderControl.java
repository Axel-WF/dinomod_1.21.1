package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Mount;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;

/**
 * Turns the rider's keys into the movement of something heavy. The keys pick a direction from where the rider looks,
 * and the dinosaur walks a curve until it faces that way. Without keys it stands, so the rider can look and shoot around.
 */
public final class RiderControl {
    private static final float BACK_UP_SPEED = -0.8F;
    /** Degrees per tick it can change how fast it turns by. */
    private static final float TURN_ACCELERATION = 1.5F;
    /** Share of the missing angle it turns per tick, so it straightens out gently. */
    private static final float TURN_EASING = 0.2F;
    /** Ticks into a lunge during which it still turns to where the rider looks, until the jaws come down. */
    private static final int AIM_TICKS = 8;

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

    /** What to pass to {@code setSpeed}, negative when backing up. */
    public float speed() {
        return speed;
    }

    public void tick(Player rider) {
        float ahead = Math.signum(rider.zza);
        float side = Math.signum(rider.xxa);
        boolean walking = !dinosaur.isRooted() && (ahead != 0.0F || side != 0.0F);
        float heading = rider.getYRot();
        if (walking && ahead >= 0.0F) {
            heading -= (float) Mth.atan2(side, ahead) * Mth.RAD_TO_DEG;
        }
        float missing = walking || isAiming() ? Mth.wrapDegrees(heading - dinosaur.getYRot()) : 0.0F;
        float wantedTurn = Mth.clamp(missing * TURN_EASING, -DinosaurEntity.TURN_SPEED, DinosaurEntity.TURN_SPEED);
        turn = isAiming() ? wantedTurn : Mth.approach(turn, wantedTurn, TURN_ACCELERATION);
        dinosaur.setYRot(dinosaur.getYRot() + turn);

        float wanted = 0.0F;
        if (walking) {
            float pace = ahead < 0.0F ? BACK_UP_SPEED : rider.isSprinting() ? mount.runSpeed() : mount.walkSpeed();
            wanted = pace * (float) dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED) * dinosaur.vigor()
                * Math.max(Mth.cos(missing * Mth.DEG_TO_RAD), DinosaurMoveControl.MIN_SPEED_WHILE_TURNING);
        }
        speed = Mth.clamp(wanted, speed - DinosaurMoveControl.BRAKING, speed + DinosaurMoveControl.ACCELERATION);
    }

    /** Whether its action follows the rider's eyes. */
    private boolean isAiming() {
        return dinosaur.action() == DinosaurAction.ROAR || dinosaur.isRooted() && dinosaur.actionTicks() < AIM_TICKS;
    }
}
