package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.TemptGoal;

/** Comes to whoever holds its favorite food, like vanilla's animals, and hops up and down in front of him. Needs the animation {@code dance}. */
public final class DanceForFoodGoal extends TemptGoal {
    private static final double CLOSE = 2.8;
    private static final int MOST_ROUNDS = 2;
    /** Longest break between two dances, in ticks. */
    private static final int REST = 50;

    private final DinosaurEntity dinosaur;
    private int danceUntil;
    private int nextDance;

    public DanceForFoodGoal(DinosaurEntity dinosaur, double speed) {
        super(dinosaur, speed, stack -> dinosaur.food().isFavorite(stack), false);
        this.dinosaur = dinosaur;
    }

    @Override
    public boolean canUse() {
        return PauseGoal.isCalm(dinosaur) && !dinosaur.isOrderedToSit() && super.canUse();
    }

    @Override
    public void start() {
        super.start();
        dinosaur.stopIdling();
        rest();
    }

    private void rest() {
        nextDance = dinosaur.tickCount + dinosaur.getRandom().nextInt(REST);
    }

    @Override
    public void tick() {
        super.tick();
        boolean close = dinosaur.distanceToSqr(player) < CLOSE * CLOSE && dinosaur.onGround();
        if (dinosaur.action() == DinosaurAction.DANCE) {
            if (!close || dinosaur.tickCount >= danceUntil) {
                dinosaur.stopIdling();
                rest();
            }
        } else if (close && dinosaur.tickCount >= nextDance && dinosaur.perform(DinosaurAction.DANCE)) {
            danceUntil = dinosaur.tickCount + dinosaur.actionLength() * dinosaur.getRandom().nextIntBetweenInclusive(1, MOST_ROUNDS);
        }
    }

    @Override
    public void stop() {
        super.stop();
        dinosaur.stopIdling();
    }
}
