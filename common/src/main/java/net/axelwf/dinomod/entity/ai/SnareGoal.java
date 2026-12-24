package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Shoots silk at what is still far away, leaps at it, and bites. Never announces itself. */
public final class SnareGoal extends HuntGoal {
    private static final int SILK_INTERVAL = 140;
    /** In blocks. Closer ones are bitten right away. */
    private static final double NEAREST = 4.0;
    private static final double FARTHEST = 14.0;
    private static final float MAX_SILK_ANGLE = 15.0F;
    /** How long it keeps turning towards the target after it started to aim. */
    private static final int SILK_AIM_TICKS = 9;
    private static final int LEAP_CHECK_INTERVAL = 5;

    private int nextSilk;
    private int nextLeapCheck;

    public SnareGoal(DinosaurEntity dinosaur, double speed, Reach lunge, Reach snap, float lowBiteHeight, float maxBiteHeight) {
        super(dinosaur, speed, lunge, snap, lowBiteHeight, maxBiteHeight);
    }

    @Override
    protected boolean announces(LivingEntity target) {
        return false;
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
        } else if ((dinosaur.action() == DinosaurAction.SILK || dinosaur.action() == DinosaurAction.SILK_RUN) && dinosaur.actionTicks() < SILK_AIM_TICKS) {
            dinosaur.turnTowards(target.position());
        }
    }

    @Override
    protected void attack(LivingEntity target, Vec3 point) {
        if (wantsToSnare(target)) {
            navigation().stop();
            // A saddle leaves no room for bending all the way over.
            DinosaurAction silk = dinosaur.isSaddled() ? DinosaurAction.SILK_RUN : DinosaurAction.SILK;
            if (dinosaur.turnTowards(target.position()) <= MAX_SILK_ANGLE && dinosaur.perform(silk)) {
                nextSilk = dinosaur.tickCount + SILK_INTERVAL;
            }
        } else if (!leap(target)) {
            super.attack(target, point);
        }
    }

    private boolean wantsToSnare(LivingEntity target) {
        double distance = dinosaur.distanceTo(target);
        return !dinosaur.isActing() && dinosaur.tickCount >= nextSilk && distance >= NEAREST && distance <= FARTHEST && dinosaur.onGround()
            && !target.hasEffect(MobEffects.MOVEMENT_SLOWDOWN) && dinosaur.getSensing().hasLineOfSight(target);
    }

    private boolean leap(LivingEntity target) {
        if (dinosaur.isActing() || dinosaur.tickCount < nextLeapCheck) {
            return false;
        }
        nextLeapCheck = dinosaur.tickCount + LEAP_CHECK_INTERVAL;
        return dinosaur.pouncing().canReach(target, targetVelocity()) && dinosaur.pouncing().start();
    }
}
