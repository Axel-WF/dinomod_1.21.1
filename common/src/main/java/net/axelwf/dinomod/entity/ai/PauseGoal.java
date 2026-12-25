package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Stands still and does one thing now and then, for a while. For actions that anything more important may interrupt. */
abstract class PauseGoal extends Goal {
    protected final DinosaurEntity dinosaur;
    private final int pause;

    /** @param pause seconds between two times, on average */
    PauseGoal(DinosaurEntity dinosaur, int pause) {
        this.dinosaur = dinosaur;
        this.pause = reducedTickDelay(pause * 20);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    abstract DinosaurAction action();

    @Override
    public boolean canUse() {
        return dinosaur.getRandom().nextInt(pause) == 0 && isCalm(dinosaur) && !dinosaur.isActing();
    }

    /** Whether nothing worries it, and nothing keeps it from standing still. */
    static boolean isCalm(DinosaurEntity dinosaur) {
        return dinosaur.onGround() && !dinosaur.isInWater() && dinosaur.hurtTime == 0 && dinosaur.threat() == null && dinosaur.getTarget() == null;
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.action() == action() && isCalm(dinosaur);
    }

    @Override
    public void start() {
        dinosaur.getNavigation().stop();
        dinosaur.perform(action());
    }

    @Override
    public void stop() {
        dinosaur.stopIdling();
    }
}
