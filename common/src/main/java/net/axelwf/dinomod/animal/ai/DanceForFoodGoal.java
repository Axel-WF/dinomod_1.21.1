package net.axelwf.dinomod.animal.ai;

import net.axelwf.dinomod.animal.RemadeAnimal;
import net.axelwf.dinomod.animation.Move;
import net.minecraft.world.entity.ai.goal.TemptGoal;
import net.minecraft.world.entity.animal.Animal;

/** Follows whoever holds its food, like vanilla's animals, and hops up and down in front of him. */
public final class DanceForFoodGoal<T extends Animal & RemadeAnimal> extends TemptGoal {
    private static final double CLOSE = 2.8;
    private static final int MOST_ROUNDS = 2;
    /** Longest break between two dances, in ticks. */
    private static final int REST = 50;

    private final T animal;
    private final Move dance;
    private int rounds;
    private int nextDance;

    public DanceForFoodGoal(T animal, Move dance, double speed) {
        super(animal, speed, animal::isFood, false);
        this.animal = animal;
        this.dance = dance;
    }

    /** It has got to know a player now, so it does not leave by itself any more. */
    @Override
    public void start() {
        super.start();
        animal.visit().end();
        nextDance = animal.tickCount + animal.getRandom().nextInt(REST);
    }

    @Override
    public void tick() {
        super.tick();
        boolean close = animal.distanceToSqr(player) < CLOSE * CLOSE && animal.onGround();
        if (animal.body().is(dance)) {
            if (!close || animal.body().ticks() >= animal.body().species().ticks(dance) * rounds) {
                animal.body().stop(dance);
                nextDance = animal.tickCount + animal.getRandom().nextInt(REST);
            }
        } else if (close && animal.tickCount >= nextDance) {
            rounds = animal.getRandom().nextIntBetweenInclusive(1, MOST_ROUNDS);
            animal.body().play(dance);
        }
    }

    @Override
    public void stop() {
        super.stop();
        animal.body().stop(dance);
    }
}
