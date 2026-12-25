package net.axelwf.dinomod.animal;

import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.animation.Move;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Posed;
import net.axelwf.dinomod.entity.Visit;
import net.axelwf.dinomod.spawning.Settler;
import net.minecraft.world.entity.animal.Animal;

/**
 * An animal that takes the place of one of vanilla's. It extends that one, so breeding, food and everybody who looks for it still work, and gets
 * the rest from its {@link AnimalBody}. How to make another one is in docs/CODE_GUIDE.md.
 */
public interface RemadeAnimal extends Posed, Settler {
    AnimalBody body();

    /** Runs on both sides in every tick of a move, for its sounds and particles. The first one is 1. */
    default void onMoveTick(Move move, int tick) {
    }

    @Override
    default void poseForRender(Pose pose, AnimationSet animations, float partialTick, float headYaw, float headPitch) {
        body().pose(pose, animations, partialTick, headYaw, headPitch);
    }

    @Override
    default Visit visit() {
        return body().visit();
    }

    @Override
    default float bodyRadius() {
        return ((Animal) this).getBbWidth();
    }

    @Override
    default void arriveYoung(float grown) {
        ((Animal) this).setBaby(true);
    }
}
