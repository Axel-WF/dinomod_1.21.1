package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Hunts like a shark: comes in at full speed, bites, swims past and comes around for the next one.
 * It cannot leave the water, so it circles in front of the shore with its fin out while its target stands there.
 */
public final class SeaHuntGoal extends SwimHuntGoal {
    /** How long it swims on after a bite or a miss, in ticks. */
    private static final int PASS_TICKS = 30;
    private static final double PASS_DISTANCE = 30.0;
    private static final float TICKS_PER_SECOND = 20.0F;
    /** Most ticks of the target's movement to aim ahead. */
    private static final double MAX_LEAD = 25.0;
    /** It turns around at about this speed, to not need half the sea for that, but faster than its target, in blocks per second. */
    private static final float TURNING_SPEED = 4.5F;
    private static final float HEAD_START = 2.5F;
    /** It gets faster between these angles, in degrees. */
    private static final float TURNING_FROM = 45.0F;
    private static final float ON_COURSE = 12.0F;
    /** When the target is this close, but this far off its way, it gave it the slip. In blocks at scale 1 and degrees. */
    private static final double TOO_CLOSE = 10.0;
    private static final float TOO_FAR_OFF = 40.0F;
    /** From this distance on it looks for a way around whatever is in between, in blocks at scale 1. */
    private static final double WAY_DISTANCE = 18.0;
    private static final float MAX_PITCH = 65.0F;
    /** Targets slower than this, in blocks per tick, get the heavy bite. */
    private static final double SLOW_TARGET = 0.12;
    /** So many ticks it goes on at its speed until a snap to the side lands. It already brakes then. */
    private static final double SNAP_TICKS = 6.0;
    /** Closer than this share of the distance for a bite it backs up as well. */
    private static final double TOO_CLOSE_ASIDE = 0.55;
    private static final double CIRCLE_DISTANCE = 18.0;
    private static final float CIRCLE_STEP = 45.0F * Mth.DEG_TO_RAD;
    private static final float CIRCLE_PACE = 0.8F;
    /** How long it turns towards its target after it was stuck, in ticks. */
    private static final int AIM_TICKS = 100;

    private final Reach lunge;
    private final Reach snap;
    private int passUntil;
    private int aimUntil;
    private final SeaPilot pilot;

    /**
     * @param lunge where a target has to be when the jaws of the heavy bite arrive, from where the body would be without lunging
     * @param snap the same for the quick one
     */
    public SeaHuntGoal(DinosaurEntity dinosaur, Reach lunge, Reach snap) {
        super(dinosaur, 1.0, lunge, snap, snap, 0.0F, 0.0F);
        this.lunge = lunge;
        this.snap = snap;
        this.pilot = new SeaPilot(dinosaur);
    }

    /** A tame one stays with its owner instead of waiting for someone on land. */
    @Override
    public boolean canUse() {
        return super.canUse() && (!dinosaur.isTame() || isInWater(dinosaur.getTarget()));
    }

    @Override
    public void start() {
        super.start();
        passUntil = 0;
        aimUntil = 0;
    }

    @Override
    protected boolean announces(LivingEntity target) {
        return false;
    }

    @Override
    protected boolean canReach(LivingEntity target, Vec3 point) {
        return isInWater(target);
    }

    private static boolean isInWater(LivingEntity target) {
        return target.getRootVehicle().isInWater();
    }

    @Override
    protected void attack(LivingEntity target, Vec3 point) {
        if (!isInWater(target)) {
            circle(target.position());
        } else if (dinosaur.tickCount < passUntil) {
            dinosaur.diving().swimTowards(dinosaur.diving().center().add(dinosaur.forward().scale(PASS_DISTANCE)), dinosaur.diving().motion().speed());
        } else {
            Vec3 place = target.getBoundingBox().getCenter();
            // Whoever only hits what is behind it swims on, and comes back for a bite.
            if (dinosaur.striking().aside() > 0.0F && place.distanceTo(dinosaur.diving().center()) < snap.min() * dinosaur.getScale()) {
                aimAside(place);
            } else {
                charge(place);
            }
        }
        if (canBite()) {
            bite(target, point);
        }
    }

    /** For those with a long neck: too close for its bites it stops, and turns so that one of its blows to the side gets there. */
    private void aimAside(Vec3 place) {
        Vec3 way = place.subtract(dinosaur.diving().center());
        float yaw = FreeSteering.yawOf(way);
        float side = dinosaur.striking().aside();
        boolean right = Mth.wrapDegrees(yaw - dinosaur.getYRot()) > 0.0F;
        float speed = way.horizontalDistance() < TOO_CLOSE_ASIDE * snap.min() * dinosaur.getScale() ? -dinosaur.diving().motion().backSpeed() : 0.0F;
        dinosaur.diving().swim(new Course(right ? yaw - side : yaw + side, 0.0F, speed, true), way.y);
    }

    private void charge(Vec3 place) {
        if (dinosaur.tickCount < aimUntil) {
            aim(place);
            return;
        }
        double wanted = lunge.middle() * dinosaur.getScale();
        if (pilot.steer(there -> Math.abs(there.subtract(place).horizontalDistance() - wanted), dinosaur.diving().motion().speed())) {
            return;
        }
        if (pilot.hasArrived()) {
            aimUntil = dinosaur.tickCount + AIM_TICKS;
            aim(place);
            return;
        }
        double ticks = place.distanceTo(dinosaur.diving().center()) / sprint() * TICKS_PER_SECOND;
        chargeAt(place.add(targetVelocity().scale(Math.min(ticks, MAX_LEAD))));
    }

    /** Turns towards the target on the spot, at its height if the bottom lets it. For places with no room to come in at full speed. */
    private void aim(Vec3 place) {
        Vec3 center = dinosaur.diving().center();
        double height = Math.max(place.y, dinosaur.diving().heightOver(center.add(place.subtract(center).normalize().scale(lunge.min() * dinosaur.getScale() / 2.0))));
        dinosaur.diving().swim(new Course(FreeSteering.yawOf(place.subtract(center)), 0.0F, 0.0F, true), height - center.y);
    }

    private void bite(LivingEntity target, Vec3 point) {
        boolean slow = targetVelocity().length() < SLOW_TARGET;
        if (slow && biteWouldLand(point, lunge) && (dinosaur.mauling().isReadyFor(target) && dinosaur.mauling().start() || dinosaur.perform(DinosaurAction.BITE)) || biteWouldLand(point, snap) && dinosaur.perform(DinosaurAction.BITE_SWIM)) {
            passUntil = dinosaur.tickCount + PASS_TICKS;
            aimUntil = 0;
        } else {
            dinosaur.striking().start(target, dinosaur.moved().subtract(targetVelocity()).scale(SNAP_TICKS));
        }
    }

    private void chargeAt(Vec3 target) {
        Vec3 center = dinosaur.diving().center();
        double height = dinosaur.diving().heightOver(target);
        Vec3 place = new Vec3(target.x, Math.max(target.y, height), target.z);
        Vec3 way = place.subtract(center);
        double distance = way.length() / dinosaur.getScale();
        float yaw = FreeSteering.yawOf(way);
        float missing = Mth.degreesDifferenceAbs(dinosaur.getYRot(), yaw);
        float slowest = Math.max(TURNING_SPEED, (float) targetVelocity().length() * TICKS_PER_SECOND + HEAD_START);
        float speed = Mth.clampedMap(missing, ON_COURSE, TURNING_FROM, sprint(), Math.min(slowest, sprint()));
        if (distance > WAY_DISTANCE) {
            dinosaur.diving().swimTowards(place, speed);
            return;
        }
        if (distance < TOO_CLOSE && missing > TOO_FAR_OFF) {
            passUntil = dinosaur.tickCount + PASS_TICKS;
        }
        dinosaur.diving().swim(new Course(yaw, Mth.clamp(FreeSteering.pitchOf(way), -MAX_PITCH, MAX_PITCH), speed, missing > TOO_FAR_OFF), Math.max(height - center.y, 0.0));
    }

    /** Around the target, with its back out of the water. */
    private void circle(Vec3 middle) {
        Vec3 center = dinosaur.diving().center();
        Vec3 out = center.subtract(middle).multiply(1.0, 0.0, 1.0).normalize().yRot(CIRCLE_STEP).scale(CIRCLE_DISTANCE * dinosaur.getScale());
        dinosaur.diving().swimTowards(new Vec3(middle.x + out.x, center.y + dinosaur.diving().depth(), middle.z + out.z), dinosaur.diving().motion().speed() * CIRCLE_PACE);
    }

    private float sprint() {
        return dinosaur.diving().motion().sprintSpeed();
    }
}
