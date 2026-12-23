package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.block.Blocks;

/** Lowers its head to the grass now and then, and stops for anything more important. Leaves the grass as it is. */
public final class GrazeGoal extends Goal {
    /** One in this many ticks it gets hungry. */
    private static final int CHANCE = 500;
    /** How far in front of its centre its mouth reaches the ground, in blocks at scale 1. */
    private static final double MOUTH_DISTANCE = 4.0;

    private final DinosaurEntity dinosaur;

    public GrazeGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return dinosaur.getRandom().nextInt(reducedTickDelay(CHANCE)) == 0 && !dinosaur.isActing() && dinosaur.onGround() && dinosaur.getNavigation().isDone()
            && dinosaur.level().getBlockState(BlockPos.containing(
                dinosaur.position().add(dinosaur.forward().scale(MOUTH_DISTANCE * dinosaur.getScale())).add(0.0, -0.5, 0.0))).is(Blocks.GRASS_BLOCK);
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.action() == DinosaurAction.GRAZE;
    }

    @Override
    public void start() {
        dinosaur.perform(DinosaurAction.GRAZE);
    }

    @Override
    public void stop() {
        dinosaur.stopIdling();
    }
}
