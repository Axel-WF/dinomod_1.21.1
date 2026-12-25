package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Food;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;

/** Goes after a fish nearby now and then, while it is in the water anyway. */
public final class FishGoal extends NearestAttackableTargetGoal<LivingEntity> {
    /** On average, in ticks. */
    private static final int APPETITE = 600;
    private static final double DISTANCE = 16.0;

    private final DinosaurEntity dinosaur;

    public FishGoal(DinosaurEntity dinosaur) {
        super(dinosaur, LivingEntity.class, APPETITE, true, false, Food::isFish);
        this.dinosaur = dinosaur;
    }

    @Override
    public boolean canUse() {
        return dinosaur.isWildHunter() && dinosaur.isInDeepWater() && super.canUse();
    }

    @Override
    protected double getFollowDistance() {
        return DISTANCE;
    }
}
