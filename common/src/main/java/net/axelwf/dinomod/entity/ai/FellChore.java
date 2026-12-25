package net.axelwf.dinomod.entity.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.entity.Work.Activity;
import net.axelwf.dinomod.work.WorkAntennaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.RandomSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/**
 * Fells small trees around the antenna: pushes one over, takes all of its wood, and plants a new one. {@link TreeBreaker} says what a tree is.
 * Only those with a single trunk of one block count, which leaves out giants, fallen trunks and everything that somebody has built.
 */
public final class FellChore implements Chore {
    private static final int LEAST_LOGS = 3;
    private static final int MOST_LOGS = 40;
    /** How much higher or lower than the antenna a tree may stand, in blocks. */
    private static final int CLIMB = 8;
    /** How many trees it looks at before it decides. */
    private static final int LOOKS = 12;
    /** Ticks to stand right in front of the trunk. After that it leaves the tree alone for a while. */
    private static final int LINE_UP_TICKS = 160;
    private static final int OUT_OF_REACH_TICKS = 5 * 60 * 20;
    /** When the tree breaks, when its leaves notice, and when it has the log. */
    private static final int BREAK_TICK = 36;
    private static final int WITHER_TICKS = 8;
    private static final int LIFT_TICK = 12;
    /** As far as leaves live from a log. */
    private static final int LEAF_DISTANCE = 6;
    /** Logs that break with particles. The rest vanish quietly. */
    private static final int EFFECTS = 6;
    /** How far apart saplings stay, in blocks. */
    private static final int SPACING = 2;
    private static final int PAUSE = 60;
    private static final int LONGER_PAUSE = 60;
    private static final int RETRY = 200;

    private final DinosaurEntity dinosaur;
    private final Mouth reach;
    /** By their lowest log. */
    private final OutOfReach outOfReach;
    private final List<BlockPos> leaves = new ArrayList<>();
    /** The lowest log. */
    private @Nullable BlockPos tree;
    private Phase phase = Phase.WALK;
    private int lineUpUntil;
    private boolean done;

    /** @param distance how far in front of its centre the trunk has to stand, in blocks at scale 1 */
    public FellChore(DinosaurEntity dinosaur, double distance) {
        this.dinosaur = dinosaur;
        this.reach = new Mouth(dinosaur, distance);
        this.outOfReach = new OutOfReach(dinosaur, OUT_OF_REACH_TICKS);
    }

    /** The closest one. */
    @Override
    public boolean find(WorkAntennaBlockEntity antenna) {
        tree = null;
        if (!dinosaur.mayBreakTrees() || !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT)) {
            return false;
        }
        outOfReach.clean();
        List<BlockPos> trunks = new ArrayList<>();
        BlockPos center = antenna.getBlockPos();
        int range = WorkAntennaBlockEntity.RANGE;
        for (BlockPos column : BlockPos.betweenClosed(center.offset(-range, 0, -range), center.offset(range, 0, range))) {
            if (column.distSqr(center) <= range * range && dinosaur.level().isLoaded(column)) {
                BlockPos trunk = TreeBreaker.trunk(dinosaur.level(), dinosaur.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).below());
                if (trunk != null && Math.abs(trunk.getY() - center.getY()) <= CLIMB && !outOfReach.contains(trunk)) {
                    trunks.add(trunk);
                }
            }
        }
        trunks.sort(Comparator.comparingDouble(trunk -> trunk.distToCenterSqr(dinosaur.position())));
        tree = trunks.stream().limit(LOOKS).filter(trunk -> !smallTree(trunk).isEmpty()).findFirst().orElse(null);
        return tree != null;
    }

    /** All logs of the tree on this trunk if it may fell that, or none. Nothing else of it reaches down that far. */
    private List<BlockPos> smallTree(BlockPos trunk) {
        List<BlockPos> logs = dinosaur.trees().tree(dinosaur.level(), trunk);
        return logs.size() >= LEAST_LOGS && logs.size() <= MOST_LOGS && logs.stream().noneMatch(log -> log.getY() <= trunk.getY() && !log.equals(trunk)) ? logs : List.of();
    }

    @Override
    public void start() {
        phase = Phase.WALK;
        done = false;
        leaves.clear();
        lineUpUntil = 0;
        reach.walkTo(tree);
    }

    @Override
    public void tick(WorkAntennaBlockEntity antenna) {
        switch (phase) {
            case WALK -> walk();
            case FELL -> {
                if (!done && dinosaur.actionTicks() >= BREAK_TICK) {
                    done = true;
                    fell();
                } else if (dinosaur.actionTicks() >= BREAK_TICK + WITHER_TICKS) {
                    wither();
                }
                if (dinosaur.action() != DinosaurAction.FELL) {
                    phase = done && dinosaur.haul().isEmpty() && dinosaur.perform(DinosaurAction.LOAD) ? Phase.LOAD : Phase.OVER;
                }
            }
            case LOAD -> {
                wither();
                if (dinosaur.actionTicks() == LIFT_TICK) {
                    dinosaur.work().showHaul();
                }
                if (dinosaur.action() != DinosaurAction.LOAD) {
                    phase = Phase.OVER;
                }
            }
            case OVER -> {
            }
        }
    }

    private void walk() {
        if (!dinosaur.getNavigation().isDone()) {
            return;
        }
        if (lineUpUntil == 0) {
            lineUpUntil = dinosaur.tickCount + LINE_UP_TICKS;
        }
        if (dinosaur.tickCount >= lineUpUntil || smallTree(tree).isEmpty()) {
            outOfReach.add(tree);
            phase = Phase.OVER;
            return;
        }
        if (reach.lineUp(tree) && dinosaur.perform(DinosaurAction.FELL)) {
            phase = Phase.FELL;
        }
    }

    /** Takes the whole tree and plants a new one, unless somebody was faster or it is no longer allowed to. */
    private void fell() {
        List<BlockPos> logs = dinosaur.mayBreakTrees() ? smallTree(tree) : List.of();
        if (logs.isEmpty()) {
            done = false;
            return;
        }
        ServerLevel level = (ServerLevel) dinosaur.level();
        leaves.clear();
        leaves.addAll(TreeBreaker.leaves(level, logs, LEAF_DISTANCE));
        BlockState leaf = leaves.isEmpty() ? null : level.getBlockState(leaves.getFirst());
        level.playSound(null, tree, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, SoundSource.BLOCKS, 2.0F, 0.5F);
        int effects = 0;
        for (BlockPos log : logs) {
            Block.getDrops(level.getBlockState(log), level, log, null, dinosaur, ItemStack.EMPTY).forEach(dinosaur.work()::carry);
            if (effects++ < EFFECTS) {
                level.destroyBlock(log, false, dinosaur);
            } else {
                level.removeBlock(log, false);
            }
        }
        if (leaf != null) {
            plant(level, leaf);
        }
    }

    /** What has no log left falls right away, with everything it always drops. The leaves of other trees stay. */
    private void wither() {
        ServerLevel level = (ServerLevel) dinosaur.level();
        leaves.removeIf(pos -> {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof LeavesBlock)) {
                return true;
            }
            if (!state.isRandomlyTicking()) {
                return false;
            }
            state.randomTick(level, pos, level.random);
            return true;
        });
    }

    /** One sapling of the same kind where the trunk was, if that can grow there and is not too close to another one. */
    private void plant(ServerLevel level, BlockState leaf) {
        ResourceLocation name = BuiltInRegistries.BLOCK.getKey(leaf.getBlock());
        BlockState sapling = BuiltInRegistries.BLOCK.getOptional(name.withPath(path -> path.replace("_leaves", "_sapling"))).map(Block::defaultBlockState).orElse(null);
        if (sapling == null || !sapling.is(BlockTags.SAPLINGS) || !level.getBlockState(tree).isAir() || !sapling.canSurvive(level, tree)) {
            return;
        }
        for (BlockPos near : BlockPos.betweenClosed(tree.offset(-SPACING, -1, -SPACING), tree.offset(SPACING, 1, SPACING))) {
            if (level.getBlockState(near).is(BlockTags.SAPLINGS)) {
                return;
            }
        }
        level.setBlock(tree, sapling, Block.UPDATE_ALL);
    }

    @Override
    public boolean isActive() {
        return tree != null && phase != Phase.OVER;
    }

    @Override
    public boolean isBusy() {
        return phase == Phase.FELL || phase == Phase.LOAD;
    }

    @Override
    public boolean stop() {
        // Also when something interrupted it.
        dinosaur.work().showHaul();
        tree = null;
        return done;
    }

    @Override
    public int pause(RandomSource random) {
        return PAUSE + random.nextInt(LONGER_PAUSE);
    }

    @Override
    public int retry() {
        return RETRY;
    }

    @Override
    public Activity activity() {
        return Activity.FELLING;
    }

    private enum Phase {
        WALK,
        FELL,
        LOAD,
        OVER
    }
}
