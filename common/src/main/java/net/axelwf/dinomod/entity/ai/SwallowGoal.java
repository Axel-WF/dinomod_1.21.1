package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Walks up to something small and swallows it, see {@link net.axelwf.dinomod.entity.Swallowing}. Has to come before the goal that attacks everybody else. */
public final class SwallowGoal extends HuntGoal {
    private static final float MAX_ANGLE = 12.0F;

    private final Reach peck;

    /** @param peck where the middle of its target has to be when its mouth shuts */
    public SwallowGoal(DinosaurEntity dinosaur, double speed, Reach peck, float lowBiteHeight, float maxBiteHeight) {
        super(dinosaur, speed, peck, peck, lowBiteHeight, maxBiteHeight);
        this.peck = peck;
    }

    @Override
    public boolean canUse() {
        return dinosaur.getTarget() != null && dinosaur.swallowing().canSwallow(dinosaur.getTarget()) && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.swallowing().isActive() || super.canContinueToUse();
    }

    /** It only wants to swallow this one, not to bite it. */
    @Override
    protected boolean canBite() {
        return false;
    }

    @Override
    protected boolean announces(LivingEntity target) {
        return false;
    }

    @Override
    protected void attack(LivingEntity target, Vec3 point) {
        if (dinosaur.swallowing().isActive() || dinosaur.isActing()) {
            navigation().stop();
            return;
        }
        Vec3 place = target.position().add(targetVelocity().scale(dinosaur.swallowing().pickTick()));
        double distance = distance(place);
        if (distance > peck.max()) {
            // Not to its closest part: a tail in front of its mouth is no reason to stop.
            charge(target, target.position());
        } else if (distance < peck.min()) {
            corner(target, target.position());
        } else {
            navigation().stop();
            if (dinosaur.turnTowards(place) <= MAX_ANGLE) {
                dinosaur.swallowing().start();
            }
        }
    }
}
