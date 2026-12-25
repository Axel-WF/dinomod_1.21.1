package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.minecraft.world.entity.ai.goal.Goal;

/** Young ones jump for joy now and then while nothing worries them. Uses no flags, because it is over before anything else could mind. */
public final class PlayGoal extends Goal {
    /** One in this many ticks, on average. Vanilla only asks every other tick. */
    private static final int CHANCE = 500;

    private final DinosaurEntity dinosaur;

    public PlayGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    @Override
    public boolean canUse() {
        return !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT) && dinosaur.getRandom().nextInt(reducedTickDelay(CHANCE)) == 0
            && !dinosaur.isActing() && dinosaur.threat() == null && dinosaur.getTarget() == null && !dinosaur.isOrderedToSit() && !dinosaur.isInWater() && !dinosaur.handFeeding().isAlone();
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        dinosaur.perform(DinosaurAction.LEAP);
    }
}
