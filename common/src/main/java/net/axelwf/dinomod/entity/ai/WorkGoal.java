package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import java.util.List;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Work;
import net.axelwf.dinomod.entity.Work.Activity;
import net.axelwf.dinomod.work.Job;
import net.axelwf.dinomod.work.WorkAntennaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.SweetBerryBushBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Works for an antenna: digs in the ground around it, picks ripe berry bushes, and brings everything to the container. One task at a time,
 * with a break after each. Stops for anything more important.
 */
public final class WorkGoal extends Goal {
    /** Ticks between two tasks, and as many more by chance. With the way there that makes one find in about 40 seconds. */
    private static final int BREAK = 450;
    private static final int LONGER_BREAK = 200;
    /** Before it tries again when there was nothing to find, no room or no way. */
    private static final int RETRY = 200;
    /** Places it looks at before it decides, and how far up and down from the antenna. */
    private static final int LOOKS = 48;
    private static final int CLIMB = 6;
    private static final int GIVE_UP_TICKS = 600;
    /** When the last bite of the animation goes down. */
    private static final int DONE_TICK = 75;
    /** How close any part of it has to get to the container, and what it settles for when there is no way closer, in blocks. */
    private static final double DELIVERY_DISTANCE = 2.5;
    private static final double FARTHEST_DELIVERY = 6.0;
    private static final int RIPE = 2;

    private final DinosaurEntity dinosaur;
    private final Mouth mouth;
    private Task task = Task.DIG;
    private @Nullable BlockPos place;
    private boolean bending;
    private boolean done;
    private int nextTask;
    private int nextDelivery;
    private int giveUpAt;

    public WorkGoal(DinosaurEntity dinosaur, Job job) {
        this.dinosaur = dinosaur;
        this.mouth = new Mouth(dinosaur, job.reach());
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
        nextTask = dinosaur.tickCount + RETRY;
        if (work.isTripOver() && dinosaur.tickCount >= nextDelivery) {
            return begin(Task.DELIVER, antenna.container());
        }
        BlockPos found = work.hasRoom() ? find(antenna) : null;
        if (found != null) {
            return begin(Task.DIG, found);
        }
        if (work.hasRoom()) {
            work.setActivity(Activity.NOTHING_LEFT);
        }
        if (work.carriesAnything() && dinosaur.tickCount >= nextDelivery) {
            return begin(Task.DELIVER, antenna.container());
        }
        return !dinosaur.position().closerThan(antenna.center(), WorkAntennaBlockEntity.RANGE) && begin(Task.COME_BACK, antenna.container());
    }

    private boolean begin(Task task, BlockPos place) {
        this.task = task;
        this.place = place;
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return place != null && dinosaur.work().isReady() && (bending ? dinosaur.action() == DinosaurAction.GRAZE : dinosaur.tickCount < giveUpAt);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        bending = false;
        done = false;
        giveUpAt = dinosaur.tickCount + GIVE_UP_TICKS;
        if (task == Task.DIG) {
            dinosaur.work().setActivity(Activity.DIGGING);
            mouth.walkTo(place);
        } else {
            dinosaur.work().setActivity(task == Task.DELIVER ? Activity.DELIVERING : Activity.LOOKING);
            dinosaur.getNavigation().moveTo(place.getX() + 0.5, place.getY(), place.getZ() + 0.5, 1.0);
        }
    }

    @Override
    public void stop() {
        place = null;
        dinosaur.stopIdling();
        dinosaur.getNavigation().stop();
        RandomSource random = dinosaur.getRandom();
        if (done && task == Task.DIG) {
            nextTask = dinosaur.tickCount + Mth.floor((BREAK + random.nextInt(LONGER_BREAK)) / DinoModConfig.get().work().speed());
        }
        if (done && task == Task.DELIVER) {
            nextTask = 0;
        }
    }

    @Override
    public void tick() {
        WorkAntennaBlockEntity antenna = dinosaur.work().antenna();
        if (antenna == null || place == null) {
            place = null;
            return;
        }
        switch (task) {
            case DIG -> dig(antenna);
            case DELIVER -> deliver(antenna);
            case COME_BACK -> {
                if (dinosaur.getNavigation().isDone() || dinosaur.position().closerThan(antenna.center(), WorkAntennaBlockEntity.RANGE / 2.0)) {
                    place = null;
                }
            }
        }
    }

    // ---- digging

    /** Somewhere around the antenna, the nearest of a few. */
    private @Nullable BlockPos find(WorkAntennaBlockEntity antenna) {
        RandomSource random = dinosaur.getRandom();
        BlockPos nearest = null;
        for (int i = 0; i < LOOKS; i++) {
            double angle = random.nextDouble() * Math.TAU;
            double distance = Math.sqrt(random.nextDouble()) * WorkAntennaBlockEntity.RANGE;
            BlockPos found = something(antenna, antenna.getBlockPos().offset(Mth.floor(Math.cos(angle) * distance), 0, Mth.floor(Math.sin(angle) * distance)));
            if (found != null && (nearest == null || found.distToCenterSqr(dinosaur.position()) < nearest.distToCenterSqr(dinosaur.position()))) {
                nearest = found;
            }
        }
        return nearest;
    }

    /** A ripe bush, or the block above ground that has something in it. Null if there is neither above or below this place. */
    private @Nullable BlockPos something(WorkAntennaBlockEntity antenna, BlockPos around) {
        for (int up = CLIMB; up >= -CLIMB; up--) {
            BlockPos pos = around.above(up);
            if (isRipe(pos) || isGround(pos) && antenna.hasSomethingAt(pos)) {
                return pos;
            }
        }
        return null;
    }

    private boolean isRipe(BlockPos pos) {
        BlockState state = dinosaur.level().getBlockState(pos);
        return state.getBlock() instanceof SweetBerryBushBlock && state.getValue(SweetBerryBushBlock.AGE) >= RIPE && dinosaur.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    private boolean isGround(BlockPos pos) {
        BlockState state = dinosaur.level().getBlockState(pos);
        return dinosaur.level().getBlockState(pos.below()).is(dinosaur.job().digs()) && state.getCollisionShape(dinosaur.level(), pos).isEmpty() && state.getFluidState().isEmpty()
            && !(state.getBlock() instanceof SweetBerryBushBlock);
    }

    private void dig(WorkAntennaBlockEntity antenna) {
        if (bending) {
            if (!done && dinosaur.actionTicks() >= DONE_TICK) {
                done = true;
                take(antenna);
            }
        } else if (dinosaur.getNavigation().isDone() && mouth.aimAt(place)) {
            bending = isInReach(place) && (isRipe(place) || isGround(place)) && dinosaur.perform(DinosaurAction.GRAZE);
            if (!bending) {
                place = null;
            }
        }
    }

    /** It may not have got all the way there. */
    private boolean isInReach(BlockPos pos) {
        return mouth.ahead().subtract(Vec3.atBottomCenterOf(pos)).horizontalDistance() < mouth.reach();
    }

    private void take(WorkAntennaBlockEntity antenna) {
        ServerLevel level = (ServerLevel) dinosaur.level();
        BlockState state = level.getBlockState(place);
        List<ItemStack> found;
        if (isRipe(place)) {
            found = Block.getDrops(state, level, place, null, dinosaur, ItemStack.EMPTY);
            level.playSound(null, place, SoundEvents.SWEET_BERRY_BUSH_PICK_BERRIES, SoundSource.BLOCKS, 1.0F, 0.9F);
            level.setBlock(place, state.setValue(SweetBerryBushBlock.AGE, 1), Block.UPDATE_CLIENTS);
        } else {
            antenna.digUp(place);
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, place.below(), Block.getId(level.getBlockState(place.below())));
            LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(place)).withParameter(LootContextParams.THIS_ENTITY, dinosaur)
                .create(LootContextParamSets.GIFT);
            found = level.getServer().reloadableRegistries().getLootTable(dinosaur.job().finds()).getRandomItems(params);
        }
        found.forEach(dinosaur.work()::carry);
    }

    // ---- bringing it home

    private void deliver(WorkAntennaBlockEntity antenna) {
        if (bending) {
            if (!done && dinosaur.isMouthDown()) {
                done = true;
                dinosaur.work().unload(antenna);
                dinosaur.level().playSound(null, place, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.6F, 0.7F);
                if (dinosaur.work().carriesAnything()) {
                    dinosaur.work().setActivity(Activity.CONTAINER_FULL);
                    nextDelivery = dinosaur.tickCount + RETRY;
                }
            }
            return;
        }
        Vec3 container = Vec3.atCenterOf(place);
        double distance = dinosaur.closestPoint(container).distanceTo(container);
        boolean stopped = dinosaur.getNavigation().isDone();
        if (distance < DELIVERY_DISTANCE || stopped && distance < FARTHEST_DELIVERY) {
            dinosaur.getNavigation().stop();
            if (mouth.aimAt(place)) {
                bending = dinosaur.pickUp();
            }
        } else if (stopped) {
            dinosaur.work().setActivity(Activity.NO_WAY);
            nextDelivery = dinosaur.tickCount + RETRY;
            place = null;
        }
    }

    private enum Task {
        DIG,
        DELIVER,
        /** After something led it away. */
        COME_BACK
    }
}
