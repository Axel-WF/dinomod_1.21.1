package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Food;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;

/** Smells blood in the water from far away, even through rock. When it is hungry, anything that swims nearby will do as well. It does not hunt its rivals. */
public final class SmellPreyGoal extends NearestAttackableTargetGoal<LivingEntity> {
    private static final int INTERVAL = 20;
    /** On average, in ticks. */
    private static final int APPETITE = 700;
    private static final double BLOOD_DISTANCE = 56.0;
    private static final double PREY_DISTANCE = 28.0;

    private final DinosaurEntity dinosaur;
    private final boolean onlyFish;
    private boolean hungry;

    public SmellPreyGoal(DinosaurEntity dinosaur) {
        this(dinosaur, false);
    }

    /** @param onlyFish whether it leaves alone everybody else, also when he bleeds */
    public SmellPreyGoal(DinosaurEntity dinosaur, boolean onlyFish) {
        super(dinosaur, LivingEntity.class, INTERVAL, false, false, null);
        this.dinosaur = dinosaur;
        this.onlyFish = onlyFish;
        targetConditions.range(BLOOD_DISTANCE).ignoreLineOfSight().selector(this::isPrey);
    }

    @Override
    public boolean canUse() {
        if (!dinosaur.isWildHunter() || !dinosaur.isDiving()) {
            return false;
        }
        hungry = dinosaur.getRandom().nextInt(APPETITE / INTERVAL) == 0 && dinosaur.food().findBody() == null;
        return (hungry || !onlyFish) && super.canUse();
    }

    private boolean isPrey(LivingEntity target) {
        if (target.getType() == dinosaur.getType() || dinosaur.isRival(target) || !target.getRootVehicle().isInWater() || !(target instanceof Mob || target instanceof Player)) {
            return false;
        }
        if (onlyFish && !Food.isFish(target)) {
            return false;
        }
        return target.getHealth() < target.getMaxHealth() || hungry && target instanceof Mob && dinosaur.closerThan(target, PREY_DISTANCE);
    }

    @Override
    protected AABB getTargetSearchArea(double distance) {
        return dinosaur.getBoundingBox().inflate(BLOOD_DISTANCE);
    }
}
