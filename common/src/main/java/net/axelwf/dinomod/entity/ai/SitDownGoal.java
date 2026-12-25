package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;

/** Sits down now and then to look around, and before it lays an egg to eat. Needs the animation {@code sit}. */
public final class SitDownGoal extends PauseGoal {
    private static final int PAUSE = 120;
    private static final int SHORTEST = 200;
    private static final int LONGEST = 400;

    private int endAt;

    public SitDownGoal(DinosaurEntity dinosaur) {
        super(dinosaur, PAUSE);
    }

    @Override
    DinosaurAction action() {
        return DinosaurAction.SIT;
    }

    @Override
    public boolean canUse() {
        return super.canUse() || dinosaur.foodLaying().isBrooding() && isCalm(dinosaur) && !dinosaur.isActing();
    }

    @Override
    public boolean canContinueToUse() {
        return super.canContinueToUse() && dinosaur.tickCount < endAt;
    }

    @Override
    public void start() {
        super.start();
        endAt = dinosaur.tickCount + dinosaur.getRandom().nextIntBetweenInclusive(SHORTEST, LONGEST);
    }
}
