package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.zoo.FeedingTroughBlockEntity;
import net.axelwf.dinomod.zoo.Pen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Eats from a trough in the pen it lives in when it is hungry, bite after bite until it is full. */
public final class TroughGoal extends Goal {
    private static final int LOOK_INTERVAL = 40;
    /** Before it tries again when there was no way. */
    private static final int RETRY = 200;
    private static final int GIVE_UP_TICKS = 600;
    /** How close any part of it has to get, and what it settles for when there is no way closer, in blocks. */
    private static final double DISTANCE = 1.5;
    private static final double FARTHEST = 5.0;
    /** How exactly it has to face the trough, in degrees. */
    private static final float AIM = 12.0F;

    private final DinosaurEntity dinosaur;
    private @Nullable BlockPos trough;
    private boolean bending;
    private boolean swallowed;
    private int nextLook;
    private int giveUpAt;

    public TroughGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (!dinosaur.residing().isResident() || dinosaur.tickCount < nextLook || !dinosaur.food().isHungry() || !isReady()) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        Pen pen = dinosaur.residing().pen();
        trough = pen == null || !pen.contains(dinosaur.position()) ? null : pen.troughs().stream().filter(pos -> food(pos) != null)
            .min(Comparator.comparingDouble(pos -> pos.distToCenterSqr(dinosaur.position()))).orElse(null);
        return trough != null;
    }

    private boolean isReady() {
        return dinosaur.onGround() && !dinosaur.isActing() && !dinosaur.isOrderedToSit() && !dinosaur.isVehicle() && dinosaur.getTarget() == null && dinosaur.threat() == null;
    }

    /** The trough there, if something in it is for this one. */
    private @Nullable FeedingTroughBlockEntity food(BlockPos pos) {
        return dinosaur.level().isLoaded(pos) && dinosaur.level().getBlockEntity(pos) instanceof FeedingTroughBlockEntity found && dinosaur.food().likesAnyOf(found) ? found : null;
    }

    @Override
    public boolean canContinueToUse() {
        return trough != null && dinosaur.getTarget() == null && dinosaur.threat() == null && !dinosaur.isOrderedToSit() && (bending || dinosaur.tickCount < giveUpAt);
    }

    @Override
    public void start() {
        bending = false;
        giveUpAt = dinosaur.tickCount + GIVE_UP_TICKS;
        dinosaur.getNavigation().moveTo(trough.getX() + 0.5, trough.getY(), trough.getZ() + 0.5, 1.0);
    }

    @Override
    public void stop() {
        trough = null;
        dinosaur.stopIdling();
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        // Vanilla only asks every other tick whether it goes on.
        if (trough == null) {
            return;
        }
        if (bending) {
            if (!swallowed && dinosaur.isMouthDown()) {
                swallow();
            }
            if (!dinosaur.isPickingUp()) {
                bending = false;
                trough = dinosaur.food().isHungry() && food(trough) != null ? trough : null;
            }
            return;
        }
        Vec3 middle = Vec3.atCenterOf(trough);
        double distance = dinosaur.closestPoint(middle).distanceTo(middle);
        boolean stopped = dinosaur.getNavigation().isDone();
        if (distance < DISTANCE || stopped && distance < FARTHEST) {
            dinosaur.getNavigation().stop();
            if (dinosaur.turnTowards(middle) < AIM && !dinosaur.isActing()) {
                swallowed = false;
                bending = dinosaur.pickUp();
                if (!bending) {
                    // Not every species has an animation for that.
                    swallow();
                    nextLook = dinosaur.tickCount + LOOK_INTERVAL;
                    trough = null;
                }
            }
        } else if (stopped) {
            nextLook = dinosaur.tickCount + RETRY;
            trough = null;
        }
    }

    private void swallow() {
        swallowed = true;
        FeedingTroughBlockEntity found = food(trough);
        if (found != null) {
            dinosaur.food().eatFrom(found);
        }
    }
}
