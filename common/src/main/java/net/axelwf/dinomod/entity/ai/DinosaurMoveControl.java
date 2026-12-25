package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Physique;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.control.MoveControl;
import net.minecraft.world.phys.Vec3;

/** Moves like something heavy: builds up speed, runs in curves, and slows down for sharp turns, water and cliffs. Only jumps up ledges. */
public final class DinosaurMoveControl extends MoveControl {
    static final float MIN_SPEED_WHILE_TURNING = 0.1F;
    private static final double ARRIVAL_DISTANCE = 0.3;
    /** From this multiple of its speed on it is in a hurry, also under water. */
    private static final double HURRY = 1.5;
    /** Share of the speed it keeps when it is still turning and cannot go on the way it is facing. */
    private static final float CAUTIOUS_SPEED = 0.4F;
    private static final float ON_COURSE = 10.0F * Mth.DEG_TO_RAD;
    private static final int LOOK_INTERVAL = 2;
    /** How far ahead it looks: a fixed distance in blocks, plus what it covers in this many ticks. */
    private static final double LOOK_DISTANCE = 1.5;
    private static final double LOOK_TICKS = 8.0;

    /** It jumps this many ticks before it reaches a ledge, to be high enough by then. */
    private static final double JUMP_TICKS = 6.0;
    private static final double JUMP_DISTANCE = 0.75;
    /** Keeps it from hopping in front of something it does not get onto after all. */
    private static final int JUMP_INTERVAL = 15;

    private final DinosaurEntity dinosaur;
    private int nextJump;
    private float speed;
    private boolean cautious;

    public DinosaurMoveControl(DinosaurEntity dinosaur) {
        super(dinosaur);
        this.dinosaur = dinosaur;
    }

    @Override
    public void tick() {
        if (dinosaur.isDiving()) {
            if (operation == Operation.MOVE_TO) {
                dinosaur.diving().comeUp(new Vec3(wantedX, wantedY, wantedZ), speedModifier >= HURRY);
            }
            operation = Operation.WAIT;
            speed = dinosaur.swimmingPace();
            return;
        }
        if (dinosaur.charging().isActive() && dinosaur.riding().rider() == null) {
            operation = Operation.WAIT;
            dinosaur.charging().steerAhead();
            speed = dinosaur.charging().input();
            dinosaur.setSpeed(speed);
            return;
        }
        if (dinosaur.rolling().isActive()) {
            // It rolls by itself.
            operation = Operation.WAIT;
            speed = 0.0F;
            return;
        }
        Physique.Agility agility = dinosaur.physique().agility();
        double x = wantedX - dinosaur.getX();
        double z = wantedZ - dinosaur.getZ();
        boolean walking = operation == Operation.MOVE_TO && !dinosaur.isRooted() && Mth.length(x, z) > ARRIVAL_DISTANCE;
        if (!walking) {
            speed = Math.max(speed - agility.braking(), 0.0F);
            if (operation != Operation.STRAFE || dinosaur.isRooted()) {
                operation = Operation.WAIT;
            }
            super.tick();
            return;
        }
        operation = Operation.WAIT;
        float direction = (float) (Mth.atan2(z, x) * Mth.RAD_TO_DEG) - 90.0F;
        // Vanilla only turns the body once it moves. Something this big hardly does that while it turns, so its body would jump around later.
        dinosaur.setYRot(Mth.approachDegrees(dinosaur.yBodyRot, direction, agility.turnSpeed()));
        dinosaur.yBodyRot = dinosaur.getYRot();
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
        speed = Mth.clamp(wanted, speed - agility.braking(), speed + agility.acceleration());
        dinosaur.setSpeed(speed);
        if (missing <= ON_COURSE && dinosaur.canJump() && dinosaur.onGround() && dinosaur.tickCount >= nextJump && isAtLedge(Mth.length(x, z))) {
            nextJump = dinosaur.tickCount + JUMP_INTERVAL;
            dinosaur.jump();
        }
    }

    /** @param distance how far it still has to go */
    private boolean isAtLedge(double distance) {
        double look = Math.min(JUMP_DISTANCE + dinosaur.groundSpeed(speed / dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED)) * JUMP_TICKS, distance);
        return ((DinosaurNavigation) dinosaur.getNavigation()).needsJump(dinosaur.position().add(dinosaur.forward().scale(look)));
    }

    /** Forgets where it was going, and that it was running. */
    public void halt() {
        operation = Operation.WAIT;
        speed = 0.0F;
    }

    /** Goes on at this speed, after something else has moved it. */
    public void resume(float speed) {
        this.speed = speed;
    }

    /** Whether the ground right in front is safe to run onto. */
    private boolean canGoOn() {
        double distance = LOOK_DISTANCE * dinosaur.getScale() + dinosaur.getDeltaMovement().horizontalDistance() * LOOK_TICKS;
        return ((DinosaurNavigation) dinosaur.getNavigation()).canWalkStraightTo(dinosaur.position().add(dinosaur.forward().scale(distance)));
    }
}
