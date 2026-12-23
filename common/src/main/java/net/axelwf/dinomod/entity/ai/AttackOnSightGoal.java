package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

/**
 * Goes after players that come close enough to be noticed. It has to see them, and sneaking shortens the distance.
 * Once the hunt is on, they have to get much farther away to escape.
 */
public final class AttackOnSightGoal extends NearestAttackableTargetGoal<Player> {
    /** How long it keeps hunting a player it lost sight of. */
    private static final int MEMORY_TICKS = 200;
    /** This close to water a player is as easy to notice as in it, in blocks. */
    private static final int SHORE_WIDTH = 2;

    private final DinosaurEntity dinosaur;

    /** @param distance blocks from the dinosaur's centre at which it notices a player */
    public AttackOnSightGoal(DinosaurEntity dinosaur, double distance) {
        super(dinosaur, Player.class, true);
        this.dinosaur = dinosaur;
        targetConditions.range(distance);
        setUnseenMemoryTicks(MEMORY_TICKS);
    }

    /** @param waterDistance the same for players in the water or right next to it, which has to be more */
    public AttackOnSightGoal(DinosaurEntity dinosaur, double distance, double waterDistance) {
        this(dinosaur, waterDistance);
        targetConditions.selector(player -> {
            double seen = distance * player.getVisibilityPercent(dinosaur);
            double away = dinosaur.distanceToSqr(player);
            return away <= seen * seen || away <= waterDistance * waterDistance && isAtWater(player);
        });
    }

    private static boolean isAtWater(LivingEntity target) {
        if (target.getRootVehicle().isInWater()) {
            return true;
        }
        BlockPos below = target.blockPosition().below();
        return Direction.Plane.HORIZONTAL.stream()
            .anyMatch(side -> target.level().getFluidState(below.relative(side, SHORE_WIDTH)).is(FluidTags.WATER));
    }

    @Override
    public boolean canUse() {
        return !dinosaur.isTame() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return !dinosaur.isTame() && super.canContinueToUse();
    }
}
