package net.axelwf.dinomod.entity.ai;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.entity.Work.Activity;
import net.axelwf.dinomod.work.WorkAntennaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.phys.Vec3;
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
    private static final double SPEED = 1.2;
    private static final float BACK_UP_SPEED = -0.5F;
    /** How exactly it has to stand in front of the trunk, in blocks and degrees. */
    private static final double PRECISION = 0.6;
    private static final float MAX_ANGLE = 6.0F;
    /** Ticks for that. After that it leaves the tree alone for a while. */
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
    /** Until when it leaves those alone that it could not get to, by their lowest log. */
    private final Map<BlockPos, Integer> outOfReach = new HashMap<>();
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
    }

    /** The closest one. */
    @Override
    public boolean find(WorkAntennaBlockEntity antenna) {
        tree = null;
        if (!dinosaur.mayBreakTrees() || !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT)) {
            return false;
        }
        outOfReach.values().removeIf(until -> dinosaur.tickCount >= until);
        List<BlockPos> trunks = new ArrayList<>();
        BlockPos center = antenna.getBlockPos();
        int range = WorkAntennaBlockEntity.RANGE;
        for (BlockPos column : BlockPos.betweenClosed(center.offset(-range, 0, -range), center.offset(range, 0, range))) {
            if (column.distSqr(center) <= range * range && dinosaur.level().isLoaded(column)) {
                BlockPos trunk = trunk(dinosaur.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).below());
                if (trunk != null && Math.abs(trunk.getY() - center.getY()) <= CLIMB && !outOfReach.containsKey(trunk)) {
                    trunks.add(trunk);
                }
            }
        }
        trunks.sort(Comparator.comparingDouble(trunk -> trunk.distToCenterSqr(dinosaur.position())));
        tree = trunks.stream().limit(LOOKS).filter(trunk -> !smallTree(trunk).isEmpty()).findFirst().orElse(null);
        return tree != null;
    }

    /** The lowest log below this one, if it stands alone on the ground. Quickly sorts out walls, branches and thick trunks. */
    private @Nullable BlockPos trunk(BlockPos top) {
        BlockPos.MutableBlockPos pos = top.mutable();
        while (dinosaur.level().getBlockState(pos).is(BlockTags.OVERWORLD_NATURAL_LOGS)) {
            pos.move(Direction.DOWN);
        }
        BlockPos lowest = pos.above();
        if (lowest.getY() >= top.getY() || !dinosaur.level().getBlockState(pos).is(BlockTags.DIRT)) {
            return null;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (dinosaur.level().getBlockState(lowest.relative(side)).is(BlockTags.LOGS)) {
                return null;
            }
        }
        return lowest;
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
            outOfReach.put(tree, dinosaur.tickCount + OUT_OF_REACH_TICKS);
            phase = Phase.OVER;
            return;
        }
        Vec3 trunk = Vec3.atBottomCenterOf(tree);
        Vec3 way = trunk.subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        double missing = way.length() - reach.reach();
        if (missing > PRECISION) {
            Vec3 place = dinosaur.position().add(way.normalize().scale(missing));
            dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, SPEED);
            return;
        }
        float angle = dinosaur.turnTowards(trunk);
        if (missing < -PRECISION) {
            dinosaur.getMoveControl().strafe(BACK_UP_SPEED, 0.0F);
        } else if (angle <= MAX_ANGLE && dinosaur.perform(DinosaurAction.FELL)) {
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
        findLeaves(logs);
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

    /** Everything that may lose its hold with the tree. */
    private void findLeaves(List<BlockPos> logs) {
        leaves.clear();
        Map<BlockPos, Integer> distances = new HashMap<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>(logs);
        logs.forEach(log -> distances.put(log, 0));
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            int distance = distances.get(pos) + 1;
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (distance <= LEAF_DISTANCE && !distances.containsKey(next) && dinosaur.level().getBlockState(next).getBlock() instanceof LeavesBlock) {
                    distances.put(next, distance);
                    leaves.add(next);
                    open.add(next);
                }
            }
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
