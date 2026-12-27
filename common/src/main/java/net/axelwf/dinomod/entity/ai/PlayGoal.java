package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.minecraft.world.entity.ai.goal.Goal;

/** Young ones jump for joy or play something else now and then while nothing worries them. Uses no flags, because it is over before anything else could mind. */
public final class PlayGoal extends Goal {
    /** One in this many ticks, on average. Vanilla only asks every other tick. */
    private static final int CHANCE = 500;

    private final DinosaurEntity dinosaur;
    private final DinosaurAction game;

    /** @param game what they do, like {@link DinosaurAction#LEAP} */
    public PlayGoal(DinosaurEntity dinosaur, DinosaurAction game) {
        this.dinosaur = dinosaur;
        this.game = game;
    }

    @Override
    public boolean canUse() {
        return !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT) && dinosaur.getRandom().nextInt(reducedTickDelay(CHANCE)) == 0
            && !dinosaur.isActing() && dinosaur.threat() == null && dinosaur.getTarget() == null && !dinosaur.isOrderedToSit() && dinosaur.diving().isAtHome() && !dinosaur.handFeeding().isAlone();
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        dinosaur.perform(game);
    }
}
