package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;

/**
 * Goes after players that come close enough to be noticed. It has to see them, and sneaking shortens the distance.
 * Once the hunt is on, they have to get much farther away to escape.
 */
public final class AttackOnSightGoal extends NearestAttackableTargetGoal<Player> {
    /** How long it keeps hunting a player it lost sight of. */
    private static final int MEMORY_TICKS = 200;

    private final DinosaurEntity dinosaur;

    /** @param distance blocks from the dinosaur's centre at which it notices a player */
    public AttackOnSightGoal(DinosaurEntity dinosaur, double distance) {
        super(dinosaur, Player.class, true);
        this.dinosaur = dinosaur;
        targetConditions.range(distance);
        setUnseenMemoryTicks(MEMORY_TICKS);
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
