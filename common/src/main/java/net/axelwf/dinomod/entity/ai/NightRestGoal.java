package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/**
 * Sleeps from dusk to dawn, wherever it is, and only a blow wakes it. A tame one gets up when its owner leaves. Not all of them fall asleep and
 * wake up at the same time. Needs the animation {@code roost}, because {@code sleep} is for those that are knocked out.
 */
public final class NightRestGoal extends Goal {
    /** On average, in ticks. */
    private static final int DELAY = 400;

    private final DinosaurEntity dinosaur;
    private final Company company;

    public NightRestGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return dinosaur.getRandom().nextInt(reducedTickDelay(DELAY)) == 0 && dinosaur.level().isNight() && !dinosaur.isActing() && canLie();
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.action() == DinosaurAction.ROOST && canLie() && (dinosaur.level().isNight() || dinosaur.getRandom().nextInt(reducedTickDelay(DELAY)) != 0);
    }

    private boolean canLie() {
        if (!PauseGoal.isCalm(dinosaur) || dinosaur.isLeashed() || dinosaur.herding().isHomeBound()) {
            return false;
        }
        LivingEntity owner = company.owner();
        return owner == null || !company.isLeftBehind(owner);
    }

    @Override
    public void start() {
        dinosaur.getNavigation().stop();
        dinosaur.perform(DinosaurAction.ROOST);
    }

    @Override
    public void stop() {
        dinosaur.stopIdling();
    }
}
