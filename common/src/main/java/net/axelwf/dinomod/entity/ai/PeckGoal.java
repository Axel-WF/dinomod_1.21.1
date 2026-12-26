package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;

/**
 * For small plant eaters: looks for something to eat on the ground now and then, wherever it is, and always finds a little. Unlike the
 * {@link GrazeGoal} that leaves the grass as it is. A hungry one looks twice as often, or those that stroll a lot would slowly starve.
 */
public final class PeckGoal extends PauseGoal {
    private boolean swallowed;

    /** @param pause seconds between two times, on average */
    public PeckGoal(DinosaurEntity dinosaur, int pause) {
        super(dinosaur, pause);
        // The order to stay keeps the legs, and it can do this then as well.
        setFlags(EnumSet.of(Flag.LOOK));
    }

    @Override
    DinosaurAction action() {
        return dinosaur.grazing();
    }

    @Override
    public boolean canUse() {
        return (super.canUse() || dinosaur.food().isHungry() && super.canUse()) && dinosaur.getNavigation().isDone();
    }

    @Override
    public void start() {
        super.start();
        swallowed = false;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (!swallowed && dinosaur.actionTicks() >= dinosaur.grazing().swallowTick()) {
            swallowed = true;
            dinosaur.food().graze();
        }
    }
}
