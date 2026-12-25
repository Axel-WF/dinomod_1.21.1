package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Hunts on land like any other, and follows its target into deep water, where it comes from any side, also from below. */
public class SwimHuntGoal extends HuntGoal {
    private static final float TICKS_PER_SECOND = 20.0F;
    /** From this distance on it looks for a way around whatever is in between, in blocks at scale 1. */
    private static final double WAY_DISTANCE = 16.0;
    private static final float MAX_PITCH = 60.0F;
    /** When the target is further off its way than this it slows down to turn, in degrees and blocks per second. */
    private static final float SHARP_TURN = 45.0F;
    private static final float TURNING_SPEED = 3.0F;
    /** Blocks per second it speeds up for every block the target is ahead of the jaws. */
    private static final float PACING = 1.8F;
    /** Its neck makes up for this much, in degrees. */
    private static final float MAX_ANGLE = 22.0F;
    private static final float MAX_SLOPE = 35.0F;
    /** Ticks from starting a bite to the jaws arriving. */
    private static final int BITE_DELAY = 7;

    private final Reach jaws;

    /** @param jaws where a target has to be when a bite in the water lands, from the middle of the body */
    public SwimHuntGoal(DinosaurEntity dinosaur, double speed, Reach lunge, Reach snap, Reach jaws, float lowBiteHeight, float maxBiteHeight) {
        super(dinosaur, speed, lunge, snap, lowBiteHeight, maxBiteHeight);
        this.jaws = jaws;
    }

    @Override
    protected void attack(LivingEntity target, Vec3 point) {
        boolean swimming = dinosaur.diving().isSwimming();
        if (swimming && target.getRootVehicle().isInWater()) {
            pursue(target.getBoundingBox().getCenter());
        } else {
            super.attack(target, point);
        }
        if (swimming && canBite() && biteWouldLand(point, jaws)) {
            dinosaur.perform(DinosaurAction.BITE_SWIM);
        }
    }

    /** In the same water it always can. */
    @Override
    protected boolean canReach(LivingEntity target, Vec3 point) {
        return dinosaur.diving().isSwimming() && target.getRootVehicle().isInWater() || super.canReach(target, point);
    }

    /** Without ground under its feet it cannot lunge, so it keeps coming closer. */
    @Override
    protected void corner(LivingEntity target, Vec3 point) {
        if (dinosaur.diving().isSwimming()) {
            charge(target, point);
        } else {
            super.corner(target, point);
        }
    }

    /** Points its whole body at the target, and keeps it level with and right in front of the jaws. */
    private void pursue(Vec3 place) {
        Vec3 way = place.subtract(dinosaur.diving().center());
        double distance = way.length() / dinosaur.getScale();
        float sprint = dinosaur.diving().motion().sprintSpeed();
        if (distance > WAY_DISTANCE) {
            dinosaur.diving().swimTowards(place, sprint);
            return;
        }
        float yaw = FreeSteering.yawOf(way);
        float gap = (float) (distance - (jaws.min() + jaws.max()) / 2.0) * PACING;
        float speed = Mth.clamp((float) targetVelocity().length() * TICKS_PER_SECOND + gap, -dinosaur.diving().motion().backSpeed(), sprint);
        if (Mth.degreesDifferenceAbs(dinosaur.getYRot(), yaw) > SHARP_TURN) {
            // A small one would circle around its target at that speed.
            speed = Math.min(speed, Math.min(TURNING_SPEED, dinosaur.diving().motion().speed()));
        }
        dinosaur.diving().swim(new Course(yaw, Mth.clamp(FreeSteering.pitchOf(way), -MAX_PITCH, MAX_PITCH), speed, gap < 0.0F), way.y);
    }

    /** Whether the target will be in front of the jaws when they arrive, if both keep moving like now. */
    protected final boolean biteWouldLand(Vec3 point, Reach jaws) {
        Vec3 gap = point.subtract(dinosaur.diving().center()).add(targetVelocity().subtract(dinosaur.moved()).scale(BITE_DELAY));
        double distance = gap.length() / dinosaur.getScale();
        return distance >= jaws.min() && distance <= jaws.max() && Math.abs(FreeSteering.pitchOf(gap)) <= MAX_SLOPE
            && Mth.degreesDifferenceAbs(dinosaur.getYRot(), FreeSteering.yawOf(gap)) <= MAX_ANGLE;
    }
}
