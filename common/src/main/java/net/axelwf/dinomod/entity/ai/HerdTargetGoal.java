package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.herd.Herd;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

/** Fights whatever its owner has pointed at, until it is dead, its owner calls it back, or it gets too far away. */
public final class HerdTargetGoal extends Goal {
    private final DinosaurEntity dinosaur;

    public HerdTargetGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = dinosaur.herding().target();
        if (target == null) {
            return false;
        }
        if (!canFight(target)) {
            dinosaur.herding().forgetTarget();
            return false;
        }
        return true;
    }

    /** It drops a target by itself when it cannot reach it. */
    @Override
    public boolean canContinueToUse() {
        if (dinosaur.getTarget() == null) {
            dinosaur.herding().forgetTarget();
        }
        return dinosaur.getTarget() == dinosaur.herding().target() && canUse();
    }

    private boolean canFight(@Nullable LivingEntity target) {
        LivingEntity owner = dinosaur.getOwner();
        return target != null && target.isAlive() && target.level() == dinosaur.level() && dinosaur.canAttack(target)
            && (owner == null || owner.level() != dinosaur.level() || dinosaur.closerThan(owner, Herd.EARSHOT * 1.5));
    }

    @Override
    public void start() {
        dinosaur.setTarget(dinosaur.herding().target());
    }

    @Override
    public void stop() {
        dinosaur.setTarget(null);
    }
}
