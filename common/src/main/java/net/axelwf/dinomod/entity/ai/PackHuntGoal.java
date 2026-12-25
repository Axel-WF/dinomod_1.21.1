package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Holding;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Hunts together with its pack: circles the target until it is its turn, then leaps at it or bites. */
public final class PackHuntGoal extends HuntGoal {
    private static final int LOOK_INTERVAL = 4;
    /** Ticks between looking for a way around something: at least, and at most that much longer. */
    private static final int PATH_INTERVAL = 25;
    private static final int PATH_VARIATION = 10;
    private static final int LEAP_CHECK_INTERVAL = 2;
    /** How long it watches a new target before leaping. Until then it does not know how fast the target is. */
    private static final int WATCH_TICKS = 10;
    /** Someone running away gets no running bites until this close, because a leap would bring them down. In blocks at scale 1. */
    private static final double LEAP_DISTANCE = 4.3;
    /** Blocks per tick at which that counts as running. */
    private static final double RUNNING_SPEED = 0.15;
    /** How long it circles against the others after running into something. */
    private static final int TURN_BACK_TICKS = 60;
    /** Farther away than this it just catches up, in blocks at scale 1 outside of the ring. */
    private static final double CATCH_UP_DISTANCE = 5.0;
    /** Blocks per tick it speeds up for every block it is away from its place. */
    private static final double PACING = 0.06;
    /** Ticks between snapping or screeching at the target while waiting: at least, and at most that much longer. */
    private static final int THREAT_INTERVAL = 60;
    private static final int THREAT_VARIATION = 120;
    /** Closer than this it gets out of the way first. In blocks at scale 1. */
    private static final double THREAT_DISTANCE = 7.0;
    private static final float SCREECH_CHANCE = 0.3F;
    /** On its own and with less health than this share, it runs. */
    private static final float COWARD_HEALTH = 0.25F;

    private final double ring;
    private int turnedBackUntil;
    private boolean blocked;
    private Vec3 place = Vec3.ZERO;
    private int nextPlace;
    private int nextPath;
    private int nextLeapCheck;
    private int nextThreat;

    /**
     * @param ring where it aims while circling, in blocks at scale 1 from the middle of the target. It cuts the corners, so it ends up
     *             at about five sixths of that
     */
    public PackHuntGoal(DinosaurEntity dinosaur, double speed, Reach lunge, Reach snap, float lowBiteHeight, float maxBiteHeight, double ring) {
        super(dinosaur, speed, lunge, snap, lowBiteHeight, maxBiteHeight);
        this.ring = ring;
    }

    @Override
    public void start() {
        super.start();
        nextPlace = 0;
        nextPath = 0;
        nextLeapCheck = dinosaur.tickCount + WATCH_TICKS;
        planThreat();
    }

    @Override
    public void stop() {
        super.stop();
        dinosaur.pack().leaveHunt();
    }

    /** Only whoever found the target announces it. */
    @Override
    protected boolean announces(LivingEntity target) {
        return super.announces(target) && dinosaur.pack().hunt(target).size() == 1;
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity target = dinosaur.getTarget();
        if (target == null) {
            return;
        }
        if (dinosaur.action() == DinosaurAction.POUNCE) {
            dinosaur.pouncing().aim(target.position(), targetVelocity());
        } else if (!dinosaur.isTame() && dinosaur.getHealth() < dinosaur.getMaxHealth() * COWARD_HEALTH && dinosaur.pack().mates(Pack.CALL_DISTANCE).isEmpty()) {
            dinosaur.fleeFrom(target);
        }
    }

    @Override
    protected void attack(LivingEntity target, Vec3 point) {
        PackHunt hunt = dinosaur.pack().hunt(target);
        if (hunt.mayAttack(dinosaur)) {
            if (dinosaur.action() == DinosaurAction.BITE_RUN) {
                // It is so quick on its feet that stopping now would leave the bite short.
                charge(target, point);
            } else if (hunt.isLeaping() || !leap(target)) {
                super.attack(target, point);
            }
        } else if (dinosaur.distanceTo(target) > (ring + CATCH_UP_DISTANCE) * dinosaur.getScale()) {
            super.attack(target, point);
        } else {
            circle(hunt, target);
        }
    }

    /** Leaps when that would bring the target down, or when the target is too big for that anyway. */
    private boolean leap(LivingEntity target) {
        if (dinosaur.isActing() || dinosaur.tickCount < nextLeapCheck) {
            return false;
        }
        nextLeapCheck = dinosaur.tickCount + LEAP_CHECK_INTERVAL;
        return !Holding.isWary(target) && dinosaur.pouncing().canReach(target, targetVelocity()) && dinosaur.pouncing().start();
    }

    @Override
    protected boolean savesItself(LivingEntity target) {
        return targetVelocity().length() > RUNNING_SPEED && dinosaur.distanceTo(target) > LEAP_DISTANCE * dinosaur.getScale()
            && dinosaur.pouncing().isPromising(target);
    }

    private void circle(PackHunt hunt, LivingEntity target) {
        if (dinosaur.tickCount >= nextPlace) {
            nextPlace = dinosaur.tickCount + LOOK_INTERVAL;
            place = hunt.placeAround(dinosaur, ring * dinosaur.getScale(), dinosaur.tickCount < turnedBackUntil);
            blocked = !navigation().canWalkStraightTo(place);
            if (blocked) {
                // Tries the other way for a while, and this way again if that is no better.
                turnedBackUntil = dinosaur.tickCount < turnedBackUntil ? 0 : dinosaur.tickCount + TURN_BACK_TICKS;
            }
        }
        if (blocked) {
            findWayAround(target);
        } else {
            navigation().stop();
            double missing = place.subtract(dinosaur.position()).horizontalDistance();
            dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z,
                Math.min(speed, dinosaur.speedModifierFor(targetVelocity().length() + missing * PACING)));
        }
        if (dinosaur.tickCount >= nextThreat && !dinosaur.isActing() && dinosaur.distanceTo(target) > THREAT_DISTANCE * dinosaur.getScale()) {
            planThreat();
            dinosaur.perform(dinosaur.getRandom().nextFloat() < SCREECH_CHANCE ? DinosaurAction.ROAR : DinosaurAction.BITE_RUN);
        }
    }

    /** Takes a path to its place when it cannot go there directly, or watches the target when there is none. */
    private void findWayAround(LivingEntity target) {
        if (navigation().isDone() && dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL + dinosaur.getRandom().nextInt(PATH_VARIATION);
            navigation().moveTo(place.x, place.y, place.z, speed);
        }
        if (navigation().isDone()) {
            dinosaur.turnTowards(target.position());
        }
    }

    private void planThreat() {
        nextThreat = dinosaur.tickCount + THREAT_INTERVAL + dinosaur.getRandom().nextInt(THREAT_VARIATION);
    }
}
