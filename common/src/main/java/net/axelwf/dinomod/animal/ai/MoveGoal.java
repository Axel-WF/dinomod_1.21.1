package net.axelwf.dinomod.animal.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.animal.RemadeAnimal;
import net.axelwf.dinomod.animation.Move;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;

/** Stands still and does one of its moves now and then, like pecking. */
public class MoveGoal<T extends Animal & RemadeAnimal> extends Goal {
    protected final T animal;
    protected Move move;
    private final int pause;
    private final int leastRounds;
    private final int mostRounds;
    private int rounds;

    /**
     * @param pause seconds between two times, on average
     * @param leastRounds how often it does the move without a break
     */
    public MoveGoal(T animal, Move move, int pause, int leastRounds, int mostRounds) {
        this.animal = animal;
        this.move = move;
        this.pause = reducedTickDelay(pause * 20);
        this.leastRounds = leastRounds;
        this.mostRounds = mostRounds;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return animal.getRandom().nextInt(pause) == 0 && isFree();
    }

    /** Whether nothing keeps it from standing still. */
    protected final boolean isFree() {
        return animal.onGround() && !animal.isInWater() && animal.hurtTime == 0;
    }

    @Override
    public boolean canContinueToUse() {
        return animal.body().is(move) && animal.body().ticks() < animal.body().species().ticks(move) * rounds && isFree();
    }

    @Override
    public void start() {
        rounds = animal.getRandom().nextIntBetweenInclusive(leastRounds, mostRounds);
        animal.getNavigation().stop();
        animal.body().play(move);
    }

    @Override
    public void stop() {
        animal.body().stop(move);
    }
}
