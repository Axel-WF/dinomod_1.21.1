package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Walks back to its nest when it is too far away and nothing else is going on. Those that fly do that in {@link SoarGoal}. */
public final class NestHomeGoal extends Goal {
    private static final double SPEED = 1.2;
    private static final int PATH_INTERVAL = 40;
    /** Share of its range at which it is close enough again. */
    private static final double CLOSE = 0.6;
    /** It tries this long, and then does something else for a while. */
    private static final int PATIENCE = 1200;
    private static final int BREAK_TICKS = 600;

    private final DinosaurEntity dinosaur;
    private int nextPath;
    private int nextTry;
    private int until;

    public NestHomeGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return dinosaur.tickCount >= nextTry && isFree() && dinosaur.nesting().distance() > dinosaur.nesting().range();
    }

    private boolean isFree() {
        return dinosaur.nesting().hasHome() && !dinosaur.flying().canFly() && !dinosaur.isFree() && dinosaur.getTarget() == null && dinosaur.threat() == null;
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.tickCount < until && isFree() && dinosaur.nesting().distance() > dinosaur.nesting().range() * CLOSE;
    }

    @Override
    public void start() {
        nextPath = 0;
        until = dinosaur.tickCount + PATIENCE;
        ((DinosaurNavigation) dinosaur.getNavigation()).setMaySwim(true);
    }

    @Override
    public void stop() {
        nextTry = dinosaur.tickCount >= until ? dinosaur.tickCount + BREAK_TICKS : 0;
        dinosaur.getNavigation().stop();
        ((DinosaurNavigation) dinosaur.getNavigation()).setMaySwim(false);
    }

    @Override
    public void tick() {
        BlockPos home = dinosaur.nesting().home();
        if (home != null && dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            Vec3 place = Vec3.atBottomCenterOf(home);
            dinosaur.getNavigation().moveTo(place.x, place.y, place.z, SPEED);
        }
    }
}
