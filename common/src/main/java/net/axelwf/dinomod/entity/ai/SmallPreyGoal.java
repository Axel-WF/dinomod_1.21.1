package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;

/** Looks for something it can swallow while it is hungry, on land and in water that is not deep. For those who hunt nothing else. */
public final class SmallPreyGoal extends NearestAttackableTargetGoal<LivingEntity> {
    /** On average, in ticks. */
    private static final int LOOK_INTERVAL = 60;
    private static final double DISTANCE = 24.0;

    private final DinosaurEntity dinosaur;

    public SmallPreyGoal(DinosaurEntity dinosaur) {
        super(dinosaur, LivingEntity.class, LOOK_INTERVAL, true, false, null);
        this.dinosaur = dinosaur;
        targetConditions.selector(target -> dinosaur.swallowing().canSwallow(target) && dinosaur.isInReachOnFoot(target));
    }

    @Override
    public boolean canUse() {
        return dinosaur.isWildHunter() && !dinosaur.isAirborne() && dinosaur.food().isHunting() && !dinosaur.nesting().isGuard() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return !dinosaur.isAirborne() && super.canContinueToUse();
    }

    @Override
    protected double getFollowDistance() {
        return DISTANCE;
    }
}
