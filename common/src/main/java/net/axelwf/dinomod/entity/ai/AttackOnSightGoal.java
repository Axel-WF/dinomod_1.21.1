package net.axelwf.dinomod.entity.ai;

import java.util.function.Predicate;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Noticing;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

/**
 * Goes after players that come close enough to be noticed. It has to see them, and sneaking shortens the distance.
 * On land it leaves them alone when it is not hungry, unless they come really close.
 * Once the hunt is on, they have to get much farther away to escape.
 */
public final class AttackOnSightGoal extends NearestAttackableTargetGoal<Player> {
    /** How long it keeps hunting a player it lost sight of. */
    private static final int MEMORY_TICKS = 200;
    /** This close to water a player is as easy to notice as in it, in blocks. */
    private static final int SHORE_WIDTH = 2;
    /** How close to its body it tolerates players when it is not hungry, in blocks. */
    private static final double TOLERANCE = 8.0;

    private final DinosaurEntity dinosaur;

    /** @param distance blocks from the dinosaur's centre at which it notices a player */
    public AttackOnSightGoal(DinosaurEntity dinosaur, double distance) {
        super(dinosaur, Player.class, true);
        this.dinosaur = dinosaur;
        targetConditions.range(distance).selector(player -> bothers(player) && !Noticing.slipsPast(dinosaur, player, distance));
        setUnseenMemoryTicks(MEMORY_TICKS);
    }

    /** @param waterDistance the same for players in the water or right next to it, which has to be more */
    public AttackOnSightGoal(DinosaurEntity dinosaur, double distance, double waterDistance) {
        this(dinosaur, distance, waterDistance, AttackOnSightGoal::isAtWater);
    }

    /** @param shore how close to water a player is as easy to notice as in it, in blocks, however high the bank is */
    public AttackOnSightGoal(DinosaurEntity dinosaur, double distance, double waterDistance, double shore) {
        this(dinosaur, distance, waterDistance, player -> player.getRootVehicle().isInWater() || Shore.isNear(player.level(), player.position(), shore));
    }

    private AttackOnSightGoal(DinosaurEntity dinosaur, double distance, double waterDistance, Predicate<LivingEntity> atShore) {
        this(dinosaur, waterDistance);
        targetConditions.selector(player -> {
            double seen = distance * player.getVisibilityPercent(dinosaur);
            double away = dinosaur.distanceToSqr(player);
            boolean atWater = away <= waterDistance * waterDistance && atShore.test(player);
            return (atWater || away <= seen * seen) && bothers(player) && !Noticing.slipsPast(dinosaur, player, atWater ? waterDistance : distance);
        });
    }

    /** What lives in the sea is always out for prey. */
    private boolean bothers(LivingEntity player) {
        return dinosaur.diving().isAquatic() || dinosaur.food().isHunting() || dinosaur.closestPoint(player.position()).closerThan(player.position(), TOLERANCE);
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
        return dinosaur.isWildHunter() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.isWildHunter() && super.canContinueToUse();
    }
}
