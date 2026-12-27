package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** Comes up for air now and then, and drifts at the surface for a while. For calm ones that dive but do not breathe water. */
public final class BreatheGoal extends Goal {
    /** How long it stays under water, and how long at the surface: at least, and at most that much longer, in ticks. */
    private static final int DIVE_TICKS = 900;
    private static final int LONGER_DIVE = 900;
    private static final int REST_TICKS = 200;
    private static final int LONGER_REST = 200;
    /** Gives up getting there after this. */
    private static final int PATIENCE = 400;
    /** It comes up on its way and not on the spot, towards a place this far ahead, in blocks. */
    private static final double AHEAD = 24.0;

    private final DinosaurEntity dinosaur;
    private boolean resting;
    private int next;
    private int until;

    public BreatheGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        this.next = dinosaur.getRandom().nextInt(DIVE_TICKS + LONGER_DIVE);
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return dinosaur.tickCount >= next && dinosaur.residing().roamsFreely() && dinosaur.diving().isSwimming();
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.tickCount < until && dinosaur.residing().roamsFreely() && dinosaur.diving().isSwimming();
    }

    @Override
    public void start() {
        resting = false;
        until = dinosaur.tickCount + PATIENCE;
        dinosaur.getNavigation().stop();
    }

    @Override
    public void stop() {
        next = dinosaur.tickCount + DIVE_TICKS + dinosaur.getRandom().nextInt(LONGER_DIVE);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (dinosaur.isDiving()) {
            dinosaur.diving().comeUp(dinosaur.position().add(dinosaur.forward().scale(AHEAD)), false);
        } else if (!resting) {
            resting = true;
            until = dinosaur.tickCount + REST_TICKS + dinosaur.getRandom().nextInt(LONGER_REST);
        }
    }
}
