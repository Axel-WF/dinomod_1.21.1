package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.Attacks;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Fights openly, in the water and next to it: throws itself at whoever is far enough away for that, bites in front of it, and snaps or hits
 * with its tail at whoever stands beside or behind it. On land it is fast for a moment only, and does not throw itself at what is too big for
 * its jaws. Roars before it comes out of its rest.
 */
public final class LungeGoal extends SwimHuntGoal {
    private final double tiredSpeed;
    private final int burst;
    private final int rest;
    private final int pause;
    private final int landPause;
    /** Ticks it has run on land lately. */
    private int effort;
    private boolean tired;
    private int nextAttack;

    /**
     * @param tiredSpeed what is left of its speed on land when it is out of breath, like {@code speed} a multiple of its movement speed
     * @param burst ticks it can run on land until then
     * @param rest ticks it takes to do that again
     * @param pause ticks between two attacks
     * @param landPause the same on land, where it is clumsier
     */
    public LungeGoal(DinosaurEntity dinosaur, double speed, Reach lunge, Reach snap, Reach jaws, float lowBiteHeight, float maxBiteHeight, double tiredSpeed, int burst, int rest, int pause, int landPause) {
        super(dinosaur, speed, lunge, snap, jaws, lowBiteHeight, maxBiteHeight);
        this.tiredSpeed = tiredSpeed;
        this.burst = burst;
        this.rest = rest;
        this.pause = pause;
        this.landPause = landPause;
    }

    /** Whoever got away from the water is safe, whatever is still set as its target. */
    @Override
    public boolean canUse() {
        return super.canUse() && dinosaur.canAttack(dinosaur.getTarget());
    }

    @Override
    public void start() {
        super.start();
        dinosaur.hiding().end();
    }

    @Override
    protected boolean announces(LivingEntity target) {
        return !dinosaur.isInWater() && dinosaur.getLastHurtByMob() != target;
    }

    @Override
    public void tick() {
        super.tick();
        if (dinosaur.isActing()) {
            nextAttack = dinosaur.tickCount + (dinosaur.isInWater() ? pause : landPause);
        }
        boolean running = !dinosaur.isInDeepWater() && dinosaur.moved().horizontalDistance() > dinosaur.groundSpeed(tiredSpeed) * 1.2;
        effort = running && !tired ? effort + 1 : Math.max(effort - 1, 0);
        if (effort >= burst) {
            tired = true;
            effort = rest;
        } else if (effort == 0) {
            tired = false;
        }
    }

    @Override
    protected double speed() {
        return tired && !dinosaur.isInDeepWater() ? tiredSpeed : speed;
    }

    @Override
    protected boolean canBite() {
        return super.canBite() && dinosaur.tickCount >= nextAttack;
    }

    /** No quick bites on the way while it could catch its prey instead. */
    @Override
    protected boolean savesItself(LivingEntity target) {
        return dinosaur.lunging().isReady() && dinosaur.grasping().canHold(target);
    }

    @Override
    protected void attack(LivingEntity target, Vec3 point) {
        if (canBite() && (dinosaur.isInWater() || dinosaur.grasping().canHold(target)) && dinosaur.lunging().canReach(target, targetVelocity()) && dinosaur.lunging().start(target, targetVelocity())) {
            navigation().stop();
            return;
        }
        if (!dinosaur.isFree() && canBite() && sweep(target)) {
            navigation().stop();
            return;
        }
        super.attack(target, point);
    }

    /** Whoever stands beside or behind it gets what reaches him. */
    private boolean sweep(LivingEntity target) {
        for (DinosaurAction move : Attacks.Around.MOVES) {
            if (dinosaur.riding().sweepTargets(move).contains(target)) {
                return dinosaur.perform(move);
            }
        }
        return false;
    }
}
