package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import org.jetbrains.annotations.Nullable;

/** For wild ones that run from everything, but not when somebody hurts a young one of their herd or has almost caught it. They let go once it is safe. */
public final class DefendYoungGoal extends TargetGoal {
    private static final int LOOK_INTERVAL = 10;
    /** In blocks. */
    private static final double CLOSE = 24.0;
    /** How close a hunter has to be to the young one it is after, and how far away to be left alone again. */
    private static final double CATCHING = 9.0;
    private static final double SAFE = 20.0;
    /** How long a hit counts, in ticks. */
    private static final int RECENTLY = 100;

    private final DinosaurEntity dinosaur;
    private @Nullable DinosaurEntity young;
    private int nextLook;

    public DefendYoungGoal(DinosaurEntity dinosaur) {
        super(dinosaur, false);
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook || dinosaur.isTame() || dinosaur.isKnockedOut() || !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT)) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        for (DinosaurEntity mate : dinosaur.pack().mates(CLOSE)) {
            LivingEntity enemy = mate.isTimid() ? enemy(mate) : null;
            if (enemy != null && enemy.isAlive() && dinosaur.canBite(enemy) && enemy.canBeSeenAsEnemy()) {
                young = mate;
                targetMob = enemy;
                return true;
            }
        }
        return false;
    }

    private static @Nullable LivingEntity enemy(DinosaurEntity young) {
        if (young.getLastHurtByMob() != null && young.tickCount - young.getLastHurtByMobTimestamp() < RECENTLY) {
            return young.getLastHurtByMob();
        }
        return young.threat() instanceof Mob hunter && hunter.getTarget() == young && hunter.closerThan(young, CATCHING) ? hunter : null;
    }

    @Override
    public boolean canContinueToUse() {
        return young != null && targetMob != null && targetMob.canBeSeenAsEnemy() && dinosaur.getTarget() == targetMob && targetMob.closerThan(young, SAFE);
    }

    @Override
    public void start() {
        dinosaur.calmDown();
        dinosaur.setTarget(targetMob);
        super.start();
    }
}
