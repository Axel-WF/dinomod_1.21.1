package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.entity.Work;
import net.axelwf.dinomod.entity.Work.Activity;
import net.axelwf.dinomod.work.Job;
import net.axelwf.dinomod.work.WorkAntennaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Works for an antenna: does the {@link Chore} of its species around it, and brings everything to the container. One task at a time,
 * with a break after each. Stops for anything more important.
 */
public final class WorkGoal extends Goal {
    /** Before it tries again to deliver, when there was no room or no way. */
    private static final int RETRY = 200;
    private static final int GIVE_UP_TICKS = 600;
    /** How close any part of it has to get to the container, and what it settles for when there is no way closer, in blocks. */
    private static final double DELIVERY_DISTANCE = 2.5;
    private static final double FARTHEST_DELIVERY = 6.0;

    private final DinosaurEntity dinosaur;
    private final Mouth mouth;
    private final Chore chore;
    private Task task = Task.CHORE;
    /** Of the container, while it is on its way there. */
    private @Nullable BlockPos container;
    private boolean bending;
    private boolean delivered;
    private int nextTask;
    private int nextDelivery;
    private int giveUpAt;

    public WorkGoal(DinosaurEntity dinosaur, Job job) {
        this.dinosaur = dinosaur;
        this.mouth = new Mouth(dinosaur, job.reach());
        this.chore = job.chore().apply(dinosaur);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        Work work = dinosaur.work();
        if (dinosaur.tickCount < nextTask || !work.isReady() || dinosaur.isActing() || !dinosaur.onGround()) {
            return false;
        }
        WorkAntennaBlockEntity antenna = work.antenna();
        if (antenna == null) {
            return false;
        }
        nextTask = dinosaur.tickCount + chore.retry();
        if (work.isTripOver() && dinosaur.tickCount >= nextDelivery) {
            return walkBack(Task.DELIVER, antenna);
        }
        if (work.hasRoom()) {
            if (chore.find(antenna)) {
                task = Task.CHORE;
                return true;
            }
            work.setActivity(Activity.NOTHING_LEFT);
        }
        if (work.carriesAnything() && dinosaur.tickCount >= nextDelivery) {
            return walkBack(Task.DELIVER, antenna);
        }
        return !dinosaur.position().closerThan(antenna.center(), WorkAntennaBlockEntity.RANGE) && walkBack(Task.COME_BACK, antenna);
    }

    private boolean walkBack(Task task, WorkAntennaBlockEntity antenna) {
        this.task = task;
        container = antenna.container();
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        if (!dinosaur.work().isReady()) {
            return false;
        }
        return task == Task.CHORE ? chore.isActive() && (chore.isBusy() || dinosaur.tickCount < giveUpAt)
            : container != null && (bending ? dinosaur.isPickingUp() : dinosaur.tickCount < giveUpAt);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        bending = false;
        delivered = false;
        giveUpAt = dinosaur.tickCount + GIVE_UP_TICKS;
        dinosaur.work().setActivity(task == Task.CHORE ? chore.activity() : task == Task.DELIVER ? Activity.DELIVERING : Activity.LOOKING);
        if (task == Task.CHORE) {
            chore.start();
        } else {
            dinosaur.getNavigation().moveTo(container.getX() + 0.5, container.getY(), container.getZ() + 0.5, 1.0);
        }
    }

    @Override
    public void stop() {
        container = null;
        boolean finished = task == Task.CHORE && chore.stop();
        dinosaur.stopIdling();
        dinosaur.getNavigation().stop();
        if (finished) {
            nextTask = dinosaur.tickCount + Mth.floor(chore.pause(dinosaur.getRandom()) / (DinoModConfig.get().work().speed() * dinosaur.levels().factor(Stat.WORK)));
            dinosaur.levels().worked();
        }
        if (delivered) {
            nextTask = 0;
        }
    }

    @Override
    public void tick() {
        WorkAntennaBlockEntity antenna = dinosaur.work().antenna();
        if (antenna == null) {
            container = null;
            chore.stop();
            return;
        }
        switch (task) {
            case CHORE -> {
                if (chore.isActive()) {
                    chore.tick(antenna);
                }
            }
            case DELIVER -> {
                if (container != null) {
                    deliver(antenna);
                }
            }
            case COME_BACK -> {
                if (dinosaur.getNavigation().isDone() || dinosaur.position().closerThan(antenna.center(), WorkAntennaBlockEntity.RANGE / 2.0)) {
                    container = null;
                }
            }
        }
    }

    private void deliver(WorkAntennaBlockEntity antenna) {
        if (bending) {
            if (!delivered && dinosaur.isMouthDown()) {
                delivered = true;
                dinosaur.work().unload(antenna);
                dinosaur.level().playSound(null, container, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.6F, 0.7F);
                if (dinosaur.work().carriesAnything()) {
                    dinosaur.work().setActivity(Activity.CONTAINER_FULL);
                    nextDelivery = dinosaur.tickCount + RETRY;
                }
            }
            return;
        }
        Vec3 middle = Vec3.atCenterOf(container);
        double distance = dinosaur.closestPoint(middle).distanceTo(middle);
        boolean stopped = dinosaur.getNavigation().isDone();
        if (distance < DELIVERY_DISTANCE || stopped && distance < FARTHEST_DELIVERY) {
            dinosaur.getNavigation().stop();
            if (mouth.aimAt(container)) {
                bending = dinosaur.layDown();
            }
        } else if (stopped) {
            dinosaur.work().setActivity(Activity.NO_WAY);
            nextDelivery = dinosaur.tickCount + RETRY;
            container = null;
        }
    }

    private enum Task {
        /** Whatever its species does. */
        CHORE,
        DELIVER,
        /** After something led it away. */
        COME_BACK
    }
}
