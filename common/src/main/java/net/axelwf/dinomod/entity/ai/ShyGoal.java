package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Noticing;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** For small wild ones that are only brave together: on its own it runs from everybody bigger who could be up to something. Uses no flags, that is up to {@link FleeGoal}. */
public final class ShyGoal extends Goal {
    private static final int LOOK_INTERVAL = 10;
    /** How far away its company may be, in blocks. */
    private static final double TOGETHER = 24.0;

    private final DinosaurEntity dinosaur;
    private final int company;
    private final double distance;
    private int nextLook;

    /**
     * @param company with this many of them it is not alone
     * @param distance how close somebody has to come, in blocks
     */
    public ShyGoal(DinosaurEntity dinosaur, int company, double distance) {
        this.dinosaur = dinosaur;
        this.company = company;
        this.distance = distance;
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook || dinosaur.isTame() || dinosaur.threat() != null) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL + dinosaur.getRandom().nextInt(LOOK_INTERVAL);
        return dinosaur.pack().mates(TOGETHER).size() + 1 < company && danger() != null;
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        LivingEntity danger = danger();
        if (danger != null) {
            dinosaur.fleeFrom(danger);
        }
    }

    private @Nullable LivingEntity danger() {
        return dinosaur.level().getEntitiesOfClass(LivingEntity.class, dinosaur.getBoundingBox().inflate(distance), this::isDangerous).stream()
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
    }

    private boolean isDangerous(LivingEntity other) {
        return (other instanceof Player || other instanceof DinosaurEntity || other instanceof Enemy || other instanceof NeutralMob)
            && other.getType() != dinosaur.getType() && other.canBeSeenAsEnemy() && other.getBbHeight() > dinosaur.getBbHeight() && dinosaur.getSensing().hasLineOfSight(other)
            && !Noticing.slipsPast(dinosaur, other, distance);
    }
}
