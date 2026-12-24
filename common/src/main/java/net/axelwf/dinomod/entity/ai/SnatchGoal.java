package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/**
 * Hunts from above: gains height, turns towards its target, drops like a stone, levels out in front of it and carries it off in its claws.
 * Only for targets it can lift that stand under the open sky. {@link HuntGoal} does the rest on the ground.
 */
public final class SnatchGoal extends FlyGoal {
    private static final double HEIGHT = 20.0;
    /** How high and how far away it has to be before it turns back towards its target. */
    private static final double MIN_HEIGHT = 15.0;
    private static final double MIN_DISTANCE = 34.0;
    /** From how close it still comes down. Any closer and the way would be too steep. */
    private static final double STOOP_FROM = 39.0;
    private static final double TOO_CLOSE = 32.0;
    /**
     * The first part of the way down is steep and ends this far in front of its target and this much higher. A bit before that it starts
     * to level out, because at this speed it takes a while and it would hit the ground.
     */
    private static final double FLARE_DISTANCE = 16.0;
    private static final double FLARE_HEIGHT = 7.0;
    private static final double FLARE_FROM = 23.0;
    private static final float AIMED = 20.0F;
    private static final double ONWARD = 24.0;
    /** How exactly it has to fly towards its target to reach for it, as the cosine of the angle. */
    private static final double ON_COURSE = 0.94;
    /** Ticks from the start of a grab to the claws reaching the target. */
    private static final int LEAD_TICKS = 7;
    /** Ticks before that at which it already pulls up again. */
    private static final int PULL_UP_TICKS = 4;
    private static final double PULL_UP = 8.0;
    /** When the claws have closed on nothing. */
    private static final int MISSED_TICK = 11;
    private static final int TRIES = 3;
    private static final int GIVE_UP_TICKS = 400;
    private static final double CARRYING_HEIGHT = 20.0;
    private static final double VELOCITY_SMOOTHING = 0.3;

    private Phase phase = Phase.CLIMB;
    private int misses;
    private int nextHunt;
    private boolean caught;
    private Vec3 targetPosition = Vec3.ZERO;
    private Vec3 targetVelocity = Vec3.ZERO;

    public SnatchGoal(DinosaurEntity dinosaur) {
        super(dinosaur);
    }

    @Override
    public boolean canUse() {
        return dinosaur.grasping().prey() != null && dinosaur.isAirborne()
            || dinosaur.tickCount >= nextHunt && isWithinReach(dinosaur.getTarget()) && (dinosaur.isAirborne() || dinosaur.flying().canTakeOff());
    }

    @Override
    public boolean canContinueToUse() {
        if (dinosaur.grasping().prey() != null) {
            return true;
        }
        return !caught && !isDone() && misses < TRIES && isWithinReach(dinosaur.getTarget());
    }

    private boolean isWithinReach(LivingEntity target) {
        return target != null && dinosaur.grasping().canHold(target) && !target.isInWater() && groundAt(target.position()) <= target.getY() + 0.5;
    }

    @Override
    public void start() {
        super.start();
        phase = Phase.CLIMB;
        misses = 0;
        caught = false;
        targetVelocity = Vec3.ZERO;
        LivingEntity target = dinosaur.getTarget();
        targetPosition = target == null ? dinosaur.position() : target.position();
    }

    @Override
    public void stop() {
        if (misses >= TRIES || isDone()) {
            nextHunt = dinosaur.tickCount + GIVE_UP_TICKS;
        }
    }

    @Override
    protected void fly() {
        if (dinosaur.grasping().prey() != null) {
            caught = true;
            flyTo(dinosaur.position().add(dinosaur.forward().scale(ONWARD)), CARRYING_HEIGHT, normalSpeed());
            return;
        }
        LivingEntity target = dinosaur.getTarget();
        if (target == null) {
            return;
        }
        targetVelocity = targetVelocity.lerp(target.position().subtract(targetPosition), VELOCITY_SMOOTHING);
        targetPosition = target.position();
        dinosaur.getLookControl().setLookAt(target);
        Vec3 gap = target.position().subtract(dinosaur.position());
        double distance = gap.horizontalDistance();
        switch (phase) {
            case CLIMB -> {
                // The target may stand on a mountain, high above the ground below here.
                double height = Math.max(HEIGHT, target.getY() + HEIGHT - groundAt(dinosaur.position()));
                flyTo(dinosaur.position().add(dinosaur.forward().scale(ONWARD)), height, normalSpeed());
                if (distance >= MIN_DISTANCE && -gap.y >= MIN_HEIGHT) {
                    phase = Phase.APPROACH;
                }
            }
            case APPROACH -> {
                flyTo(target.position(), HEIGHT, normalSpeed());
                float yaw = (float) (Mth.atan2(gap.z, gap.x) * Mth.RAD_TO_DEG) - 90.0F;
                if (distance < TOO_CLOSE) {
                    // It flies on, so the next time it comes from the other side.
                    phase = Phase.CLIMB;
                    misses++;
                } else if (distance <= STOOP_FROM && Mth.degreesDifferenceAbs(dinosaur.getYRot(), yaw) <= AIMED && isWayDownClear(target, gap)) {
                    phase = Phase.STOOP;
                }
            }
            case STOOP -> stoop(target);
        }
    }

    /** Whether no mountain stands in the steep part of the way. */
    private boolean isWayDownClear(LivingEntity target, Vec3 gap) {
        Vec3 flare = target.position().subtract(gap.multiply(1.0, 0.0, 1.0).normalize().scale(FLARE_DISTANCE)).add(0.0, FLARE_HEIGHT, 0.0);
        return dinosaur.level().clip(new ClipContext(dinosaur.position(), flare, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dinosaur)).getType() == HitResult.Type.MISS;
    }

    private void stoop(LivingEntity target) {
        double pace = Math.max(dinosaur.moved().length(), 0.1);
        Vec3 here = dinosaur.position();
        Vec3 way = target.position().subtract(here);
        Vec3 place = dinosaur.grasping().placeToGrab(target, way).add(targetVelocity.scale(way.length() / pace));
        way = place.subtract(here);
        if (dinosaur.action() == DinosaurAction.GRAB ? dinosaur.actionTicks() >= MISSED_TICK : way.dot(dinosaur.forward()) < 0.0) {
            misses++;
            phase = Phase.CLIMB;
            return;
        }
        if (way.length() <= pace * LEAD_TICKS && way.normalize().dot(dinosaur.moved().normalize()) >= ON_COURSE) {
            dinosaur.perform(DinosaurAction.GRAB);
        }
        double level = way.horizontalDistance();
        if (level > FLARE_FROM) {
            place = place.subtract(way.multiply(1.0, 0.0, 1.0).scale(FLARE_DISTANCE / level)).add(0.0, FLARE_HEIGHT, 0.0);
        } else if (way.length() <= pace * PULL_UP_TICKS) {
            place = here.add(dinosaur.forward().scale(PULL_UP)).add(0.0, PULL_UP, 0.0);
        }
        dinosaur.flying().flyThrough(place, dinosaur.flying().motion().sprintSpeed());
    }

    private enum Phase {
        CLIMB,
        APPROACH,
        STOOP
    }
}
