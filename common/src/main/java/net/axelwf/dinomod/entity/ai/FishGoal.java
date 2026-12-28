package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Food;
import net.minecraft.world.entity.LivingEntity;

/** Goes after a fish nearby now and then, while it is in the water anyway. */
public final class FishGoal extends PreyGoal {
    /** On average, in ticks. */
    private static final int APPETITE = 600;
    private static final double DISTANCE = 16.0;

    public FishGoal(DinosaurEntity dinosaur) {
        super(dinosaur, APPETITE, true);
    }

    @Override
    protected boolean isPrey(LivingEntity target) {
        return Food.isFish(target);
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
