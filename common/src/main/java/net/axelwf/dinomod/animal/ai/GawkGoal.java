package net.axelwf.dinomod.animal.ai;

import java.util.Comparator;
import java.util.EnumSet;
import net.axelwf.dinomod.animal.RemadeAnimal;
import net.axelwf.dinomod.animation.Move;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import org.jetbrains.annotations.Nullable;

/** Has never seen anything that eats it, so it stops in front of a big hunter and stares at it instead of running away. */
public final class GawkGoal<T extends Animal & RemadeAnimal> extends Goal {
    private static final double DISTANCE = 16.0;
    /** Once it stares, the hunter has to get this far away until it loses interest. */
    private static final double LOST_DISTANCE = 20.0;
    /** On average, in ticks. */
    private static final int LOOK_INTERVAL = 20;
    /** Even this gets boring, unless the hunter comes for it. */
    private static final int BORED_AFTER = 800;
    private static final int BORED_FOR = 600;
    /** From when it sees the hunter until it has turned to it, and between two stares. */
    private static final int TURNING = 24;
    private static final int LONGEST_REST = 60;

    private final T animal;
    private final Move stare;
    private @Nullable DinosaurEntity hunter;
    private int startedAt;
    private int nextStare;
    private int nextLook;

    public GawkGoal(T animal, Move stare) {
        this.animal = animal;
        this.stare = stare;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (animal.getRandom().nextInt(reducedTickDelay(LOOK_INTERVAL)) != 0 || !animal.onGround()) {
            return false;
        }
        boolean bored = animal.tickCount < nextLook;
        hunter = ((DinosaurTracker) animal.level()).dinomod$dinosaurs().stream()
            .filter(other -> other.isScary() && other.distanceToSqr(animal) < DISTANCE * DISTANCE && (!bored || other.getTarget() == animal) && animal.getSensing().hasLineOfSight(other))
            .min(Comparator.comparingDouble(animal::distanceToSqr)).orElse(null);
        return hunter != null;
    }

    @Override
    public boolean canContinueToUse() {
        return hunter.isScary() && !hunter.isRemoved() && hunter.distanceToSqr(animal) < LOST_DISTANCE * LOST_DISTANCE && !animal.isInWater() && animal.hurtTime == 0
            && (animal.tickCount - startedAt < BORED_AFTER || hunter.getTarget() == animal);
    }

    @Override
    public void start() {
        animal.getNavigation().stop();
        startedAt = animal.tickCount;
        nextStare = animal.tickCount + TURNING;
    }

    @Override
    public void tick() {
        // The body follows the head after a moment.
        animal.getLookControl().setLookAt(hunter, 30.0F, 30.0F);
        if (animal.body().is(stare)) {
            if (animal.body().ticks() >= animal.body().species().ticks(stare)) {
                animal.body().stop(stare);
                nextStare = animal.tickCount + animal.getRandom().nextInt(LONGEST_REST);
            }
        } else if (animal.tickCount >= nextStare) {
            animal.body().play(stare);
        }
    }

    @Override
    public void stop() {
        animal.body().stop(stare);
        nextLook = animal.tickCount + BORED_FOR;
        hunter = null;
    }
}
