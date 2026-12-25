package net.axelwf.dinomod.entity;

import java.util.Collection;
import java.util.function.ToDoubleFunction;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/** Who a move gets that only gets one: a leap, a grab or a sting. Nobody behind a wall, see {@link Cover}. */
final class Victims {
    private Victims() {
    }

    /** Its target if that is among them, or else the closest one. */
    static @Nullable LivingEntity pick(DinosaurEntity dinosaur, Collection<LivingEntity> candidates, ToDoubleFunction<LivingEntity> distance) {
        LivingEntity best = null;
        double closest = Double.POSITIVE_INFINITY;
        for (LivingEntity candidate : candidates) {
            if (!isFair(dinosaur, candidate) || !dinosaur.cover().isInReach(candidate)) {
                continue;
            }
            if (candidate == dinosaur.getTarget()) {
                best = candidate;
                break;
            }
            double away = distance.applyAsDouble(candidate);
            if (away < closest) {
                closest = away;
                best = candidate;
            }
        }
        return best != null && dinosaur.cover().letsHit(best) ? best : null;
    }

    /** The same for everybody in an area. */
    static @Nullable LivingEntity pick(DinosaurEntity dinosaur, AABB area, ToDoubleFunction<LivingEntity> distance) {
        return pick(dinosaur, dinosaur.level().getEntitiesOfClass(LivingEntity.class, area), distance);
    }

    /** Neither friends, see {@link DinosaurEntity#canBite}, nor players who cannot be hurt: in creative mode, as spectators or on peaceful. */
    private static boolean isFair(DinosaurEntity dinosaur, LivingEntity candidate) {
        return dinosaur.canBite(candidate) && candidate.canBeSeenAsEnemy() && !(candidate instanceof Player && dinosaur.level().getDifficulty() == Difficulty.PEACEFUL);
    }
}
