package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Finds something tiny to eat in the water now and then, tame or wild. Nobody sees it, but it keeps those fed that have no grass. */
public final class SipGoal extends Goal {
    private final DinosaurEntity dinosaur;
    private final int pause;

    /** @param pause seconds between two times, on average */
    public SipGoal(DinosaurEntity dinosaur, int pause) {
        this.dinosaur = dinosaur;
        this.pause = pause * 20;
    }

    @Override
    public boolean canUse() {
        return dinosaur.isInWater() && dinosaur.getRandom().nextInt(reducedTickDelay(pause)) == 0;
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        dinosaur.food().graze();
    }
}
