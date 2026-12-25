package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.Charging;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Charges at its target from a distance, runs on past it, turns around and does it again. Whoever comes close gets its normal attacks.
 * In a herd at most two charge at once, while the others face the target and wait. It runs into walls, but not over cliffs.
 */
public final class ChargeGoal extends HuntGoal {
    /** In blocks at scale 1. Closer targets get its normal attacks, unless its species needs less of a run-up. */
    private static final double MIN_DISTANCE = 14.0;
    private static final double MAX_DISTANCE = 42.0;
    /** While it waits it only goes after targets closer than this share of that. */
    private static final double TOO_CLOSE = 0.75;
    private static final int MAX_CHARGERS = 2;
    private static final int LOOK_INTERVAL = 4;
    private static final float AIMED = 8.0F;
    /** Ticks of the target's movement to aim ahead. */
    private static final double LEAD = 10.0;
    /** How long it runs on after passing its target, in ticks. */
    private static final int OVERSHOOT = 14;
    private static final int MAX_TICKS = 160;
    /** If it is not faster than this by then, it is stuck. In ticks and blocks per tick. */
    private static final int STUCK_TICKS = 25;
    private static final double STUCK_SPEED = 0.08;
    /** How far ahead it looks for cliffs and water: a fixed distance in blocks, plus what it covers in this many ticks. */
    private static final double LOOK_DISTANCE = 4.0;
    private static final double LOOK_TICKS = 12.0;
    /** Ticks between charges: at least, and at most that much longer. */
    private static final int REST = 30;
    private static final int REST_VARIATION = 30;
    /** One in this many ticks it roars while it waits. */
    private static final int ROAR_CHANCE = 160;

    private final double runUp;
    private boolean charged;
    private int passed;
    private int nextCharge;
    private int nextLook;
    private boolean clear;

    public ChargeGoal(DinosaurEntity dinosaur, double speed, Reach lunge, Reach snap, float lowBiteHeight, float maxBiteHeight) {
        this(dinosaur, speed, lunge, snap, lowBiteHeight, maxBiteHeight, MIN_DISTANCE);
    }

    /** @param runUp how far away a target has to be for a charge, in blocks at scale 1 */
    public ChargeGoal(DinosaurEntity dinosaur, double speed, Reach lunge, Reach snap, float lowBiteHeight, float maxBiteHeight, double runUp) {
        super(dinosaur, speed, lunge, snap, lowBiteHeight, maxBiteHeight);
        this.runUp = runUp;
    }

    @Override
    public void start() {
        super.start();
        charged = false;
        nextLook = 0;
    }

    @Override
    public void stop() {
        super.stop();
        dinosaur.charging().stop();
    }

    @Override
    protected boolean canReach(LivingEntity target, Vec3 point) {
        return clear && distance(target) <= MAX_DISTANCE || super.canReach(target, point);
    }

    /** What it does to somebody beside it goes there and not ahead. */
    @Override
    protected boolean isAiming() {
        return !dinosaur.striking().isAside() && super.isAiming();
    }

    /** Hits whoever stands beside it right there, if it can, and turns to everybody else. */
    private void fight(LivingEntity target, Vec3 point) {
        if (!canBite() || !dinosaur.striking().start(target)) {
            super.attack(target, point);
        }
    }

    @Override
    protected void attack(LivingEntity target, Vec3 point) {
        Charging charging = dinosaur.charging();
        if (!charging.canCharge()) {
            fight(target, point);
            return;
        }
        if (charging.isActive()) {
            charged = true;
            run(target);
            return;
        }
        if (charged) {
            charged = false;
            nextCharge = dinosaur.tickCount + REST + dinosaur.getRandom().nextInt(REST_VARIATION);
        }
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            clear = navigation().canWalkStraightTo(target.position());
        }
        double distance = distance(target);
        if (!clear || distance > MAX_DISTANCE || distance < runUp * TOO_CLOSE) {
            fight(target, point);
        } else if (dinosaur.tickCount < nextCharge || !isItsTurn(target)) {
            navigation().stop();
            dinosaur.turnTowards(target.position());
            if (dinosaur.getRandom().nextInt(ROAR_CHANCE) == 0) {
                dinosaur.perform(DinosaurAction.ROAR);
            }
        } else if (distance < runUp) {
            fight(target, point);
        } else {
            navigation().stop();
            if (dinosaur.turnTowards(target.position()) <= AIMED && charging.start()) {
                passed = 0;
            }
        }
    }

    private boolean isItsTurn(LivingEntity target) {
        return dinosaur.pack().mates(Pack.CALL_DISTANCE * 2.0).stream()
            .filter(mate -> mate.getTarget() == target && mate.charging().isBusy()).count() < MAX_CHARGERS;
    }

    private void run(LivingEntity target) {
        Charging charging = dinosaur.charging();
        Vec3 place = target.position().add(targetVelocity().scale(LEAD));
        if (passed > 0 || place.subtract(dinosaur.position()).dot(dinosaur.forward()) < 0.0) {
            passed++;
        } else {
            charging.aimAt(place);
        }
        boolean stuck = charging.ticks() > STUCK_TICKS && charging.speed() < STUCK_SPEED;
        if (passed > OVERSHOOT || stuck || charging.ticks() > MAX_TICKS || dinosaur.tickCount % 2 == 0 && isAtEdge()) {
            charging.stop();
        }
    }

    private boolean isAtEdge() {
        Vec3 ahead = dinosaur.position().add(dinosaur.forward().scale(LOOK_DISTANCE + dinosaur.charging().speed() * LOOK_TICKS));
        return !navigation().canWalkStraightTo(ahead) && !navigation().hasWall(ahead);
    }

    private double distance(LivingEntity target) {
        return target.position().subtract(dinosaur.position()).horizontalDistance() / dinosaur.getScale();
    }
}
