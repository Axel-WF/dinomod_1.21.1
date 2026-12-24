package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Holding;
import net.axelwf.dinomod.entity.Venom;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Comes without a sound, seizes what is small enough to hold, stings what is too big for that, and bites in between. */
public final class SeizeGoal extends HuntGoal {
    private static final float MAX_ANGLE = 15.0F;
    /** Without a rider it stings less often, and bites in between. */
    private static final int STING_INTERVAL = 80;

    private final Reach seize;
    private final Reach sting;
    private int nextSting;

    /**
     * @param seize where the middle of its prey has to be when the claws close
     * @param sting where a big target has to begin when it starts to sting
     */
    public SeizeGoal(DinosaurEntity dinosaur, double speed, Reach lunge, Reach snap, float lowBiteHeight, float maxBiteHeight, Reach seize, Reach sting) {
        super(dinosaur, speed, lunge, snap, lowBiteHeight, maxBiteHeight);
        this.seize = seize;
        this.sting = sting;
    }

    /** Whoever does not want to fight any more stops, whatever is still set as its target. */
    @Override
    public boolean canUse() {
        return super.canUse() && dinosaur.canAttack(dinosaur.getTarget());
    }

    @Override
    protected boolean announces(LivingEntity target) {
        return false;
    }

    private boolean wantsToSting(LivingEntity target) {
        return dinosaur.tickCount >= nextSting && dinosaur.stinging().isReady() && !dinosaur.holding().fits(target) && Venom.harms(target);
    }

    /** No quick bites on the way, because it is up to something better. */
    @Override
    protected boolean savesItself(LivingEntity target) {
        return dinosaur.holding().isPromising(target) || wantsToSting(target);
    }

    @Override
    protected void attack(LivingEntity target, Vec3 point) {
        if (dinosaur.isActing() || isTooHigh(target) || !savesItself(target)) {
            super.attack(target, point);
            return;
        }
        boolean seizes = dinosaur.holding().isPromising(target);
        double distance = distance(seizes ? target.position().add(targetVelocity().scale(Holding.CLOSING_TICK)) : point);
        Reach reach = seizes ? seize : sting;
        if (distance > reach.max()) {
            charge(target, point);
        } else if (distance < reach.min()) {
            // Backs up, or bites if there is no room for that.
            corner(target, point);
        } else {
            navigation().stop();
            if (dinosaur.turnTowards(seizes ? target.position() : point) <= MAX_ANGLE) {
                if (seizes) {
                    dinosaur.holding().seize();
                } else if (dinosaur.stinging().start()) {
                    nextSting = dinosaur.tickCount + STING_INTERVAL;
                }
            }
        }
    }

    /** It keeps an eye on its prey until the claws close. */
    @Override
    public void tick() {
        super.tick();
        if (dinosaur.getTarget() != null && dinosaur.action() == DinosaurAction.SEIZE && dinosaur.actionTicks() < Holding.CLOSING_TICK) {
            dinosaur.turnTowards(dinosaur.getTarget().position());
        }
    }
}
