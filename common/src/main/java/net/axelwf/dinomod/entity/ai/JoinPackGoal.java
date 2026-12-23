package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import org.jetbrains.annotations.Nullable;

/** Comes to help when a mate nearby hunts something, or when somebody is after a baby. The young stay out of it. */
public final class JoinPackGoal extends TargetGoal {
    private static final TargetingConditions CONDITIONS = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting();
    private static final int LISTEN_INTERVAL = 10;
    /** How long it keeps hunting without seeing the target. */
    private static final int MEMORY_TICKS = 200;

    private final DinosaurEntity dinosaur;

    public JoinPackGoal(DinosaurEntity dinosaur) {
        super(dinosaur, true);
        this.dinosaur = dinosaur;
        setUnseenMemoryTicks(MEMORY_TICKS);
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.isOrderedToSit() || !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT) || dinosaur.getRandom().nextInt(reducedTickDelay(LISTEN_INTERVAL)) != 0) {
            return false;
        }
        targetMob = dinosaur.pack().mates(Pack.CALL_DISTANCE).stream().map(JoinPackGoal::enemy)
            .filter(this::wants).findFirst().orElse(null);
        return targetMob != null;
    }

    /** Babies do not fight, they run. */
    private static @Nullable LivingEntity enemy(DinosaurEntity mate) {
        return mate.growth().hasReached(GrowthStage.JUVENILE) ? mate.getTarget() : mate.threat();
    }

    private boolean wants(@Nullable LivingEntity target) {
        return canAttack(target, CONDITIONS) && dinosaur.closerThan(target, getFollowDistance())
            && (dinosaur.getOwner() == null || dinosaur.wantsToAttack(target, dinosaur.getOwner()));
    }

    @Override
    public void start() {
        dinosaur.setTarget(targetMob);
        super.start();
    }
}
