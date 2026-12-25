package net.axelwf.dinomod.animal.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.animal.RemadeAnimal;
import net.axelwf.dinomod.animation.Move;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;

/** Sleeps from dusk to dawn, wherever it is. Not all of them fall asleep and wake up at the same time. */
public final class SleepGoal<T extends Animal & RemadeAnimal> extends Goal {
    /** On average, in ticks. */
    private static final int DELAY = 400;

    private final T animal;
    private final Move sleep;

    public SleepGoal(T animal, Move sleep) {
        this.animal = animal;
        this.sleep = sleep;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return animal.getRandom().nextInt(reducedTickDelay(DELAY)) == 0 && animal.level().isNight() && canLie();
    }

    @Override
    public boolean canContinueToUse() {
        return canLie() && (animal.level().isNight() || animal.getRandom().nextInt(reducedTickDelay(DELAY)) != 0);
    }

    private boolean canLie() {
        return animal.onGround() && !animal.isInWater() && !animal.isLeashed() && animal.hurtTime == 0;
    }

    @Override
    public void start() {
        animal.getNavigation().stop();
        animal.body().play(sleep);
    }

    @Override
    public void stop() {
        animal.body().stop(sleep);
    }
}
