package net.axelwf.dinomod.animal.ai;

import net.axelwf.dinomod.animal.RemadeAnimal;
import net.axelwf.dinomod.animation.Move;
import net.minecraft.world.entity.animal.Animal;

/** Does what a command tells it to. Comes before everything else. */
public final class ShowMoveGoal<T extends Animal & RemadeAnimal> extends MoveGoal<T> {
    private static final int ROUNDS = 3;

    public ShowMoveGoal(T animal) {
        super(animal, null, 1, 1, 1);
    }

    @Override
    public boolean canUse() {
        Move asked = isFree() ? animal.body().takeAsked() : null;
        if (asked != null) {
            move = asked;
        }
        return asked != null;
    }

    @Override
    public boolean canContinueToUse() {
        return move.loops() ? animal.body().is(move) && animal.body().ticks() < animal.body().species().ticks(move) * ROUNDS && isFree() : super.canContinueToUse();
    }
}
