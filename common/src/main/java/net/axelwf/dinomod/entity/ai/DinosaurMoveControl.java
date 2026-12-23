package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;

/** Moves like something heavy: builds up speed, runs in curves, and slows down for sharp turns, water and cliffs. Never jumps. */
public final class DinosaurMoveControl extends MoveControl {
    private static final float ACCELERATION = 0.025F;
    private static final float BRAKING = 0.05F;
    private static final float MIN_SPEED_WHILE_TURNING = 0.1F;
    private static final double ARRIVAL_DISTANCE = 0.3;
    /** Share of the speed it keeps when it is still turning and cannot go on the way it is facing. */
    private static final float CAUTIOUS_SPEED = 0.4F;
    private static final float ON_COURSE = 10.0F * Mth.DEG_TO_RAD;
    private static final int LOOK_INTERVAL = 2;
    /** How far ahead it looks: a fixed distance in blocks, plus what it covers in this many ticks. */
    private static final double LOOK_DISTANCE = 1.5;
    private static final double LOOK_TICKS = 8.0;

    private final DinosaurEntity dinosaur;
    private float speed;
    private boolean cautious;

    public DinosaurMoveControl(DinosaurEntity dinosaur) {
        super(dinosaur);
        this.dinosaur = dinosaur;
    }

    @Override
    public void tick() {
        double x = wantedX - dinosaur.getX();
        double z = wantedZ - dinosaur.getZ();
        boolean walking = operation == Operation.MOVE_TO && !dinosaur.isRooted() && Mth.length(x, z) > ARRIVAL_DISTANCE;
        if (!walking) {
            speed = Math.max(speed - BRAKING, 0.0F);
            if (operation != Operation.STRAFE || dinosaur.isRooted()) {
                operation = Operation.WAIT;
            }
            super.tick();
            return;
        }
        operation = Operation.WAIT;
        float direction = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F;
        dinosaur.setYRot(Mth.approachDegrees(dinosaur.getYRot(), direction, DinosaurEntity.TURN_SPEED));
        float missing = Mth.degreesDifferenceAbs(dinosaur.getYRot(), direction) * Mth.DEG_TO_RAD;
        float wanted = (float) (speedModifier * dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED)) * Math.max(Mth.cos(missing), MIN_SPEED_WHILE_TURNING);
        if (missing <= ON_COURSE) {
            cautious = false;
        } else if (dinosaur.tickCount % LOOK_INTERVAL == 0) {
            cautious = !canGoOn();
        }
        if (cautious) {
            wanted *= CAUTIOUS_SPEED;
        }
        wanted *= dinosaur.vigor();
        speed = Mth.clamp(wanted, speed - BRAKING, speed + ACCELERATION);
        dinosaur.setSpeed(speed);
    }

    /** Forgets where it was going, and that it was running. */
    public void halt() {
        operation = Operation.WAIT;
        speed = 0.0F;
    }

    /** Whether the ground right in front is safe to run onto. */
    private boolean canGoOn() {
        double distance = LOOK_DISTANCE * dinosaur.getScale() + dinosaur.getDeltaMovement().horizontalDistance() * LOOK_TICKS;
        return ((DinosaurNavigation) dinosaur.getNavigation()).canWalkStraightTo(dinosaur.position().add(dinosaur.forward().scale(distance)));
    }
}
