package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.animal.AbstractFish;

/** Goes after a fish nearby now and then, while it is in the water anyway. */
public final class FishGoal extends NearestAttackableTargetGoal<AbstractFish> {
    /** On average, in ticks. */
    private static final int APPETITE = 600;
    private static final double DISTANCE = 16.0;

    private final DinosaurEntity dinosaur;

    public FishGoal(DinosaurEntity dinosaur) {
        super(dinosaur, AbstractFish.class, APPETITE, true, false, null);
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
