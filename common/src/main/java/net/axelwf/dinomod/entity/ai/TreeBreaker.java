package net.axelwf.dinomod.entity.ai;

import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.world.GiantTree;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;

/**
 * What trees are to a dinosaur. Leaves always give way to its body. The big ones also run straight through trunks when they are angry,
 * scared, stuck, or spurred on by their rider, and that breaks the tree.
 * Only trees that grew count: a log is safe unless it is connected to leaves nobody placed, so log houses stay up.
 * Nobody breaks a giant tree. Its trunk is a place to hide.
 */
public final class TreeBreaker {
    /** Whatever has at least this many logs is a giant as well. The largest vanilla trees have about 150. */
    private static final int MAX_LOGS = 256;
    /** Leaves touching the logs needed to call them a tree. */
    private static final int MIN_LEAVES = 4;
    private static final int MEMORY_TICKS = 200;
    /** Blocks per tick that break with particles and sound. The rest vanish quietly. */
    private static final int EFFECTS_PER_TICK = 8;
    private static final float DROP_CHANCE = 0.3F;
    /** How far ahead of the body the way is cleared, in blocks. */
    private static final double AHEAD = 1.5;
    /** The same with a rider, whose game has to hear about the broken blocks before running into them. */
    private static final double AHEAD_OF_RIDER = 4.0;
    /** For those that walk small trees down all the time, see {@link DinosaurEntity#tramples}. Ticks, and blocks around the body. */
    private static final int TRAMPLE_INTERVAL = 3;
    private static final double TRAMPLE_MARGIN = 0.5;

    private final DinosaurEntity dinosaur;
    private final Long2BooleanOpenHashMap knownLogs = new Long2BooleanOpenHashMap();
    private int forgetAt;
    private int effects;
    private int pushUntil;

    public TreeBreaker(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Whether the dinosaur would walk through this block right now. */
    public boolean clears(BlockGetter level, BlockPos pos, BlockState state) {
        if (state.isAir()) {
            return false;
        }
        if (brushesAside(state)) {
            return true;
        }
        boolean log = state.is(BlockTags.OVERWORLD_NATURAL_LOGS);
        if (!log && !isGrownLeaf(state) && !state.is(Blocks.BAMBOO)) {
            return false;
        }
        return isActive() && (!log || isTree(level, pos));
    }

    /** Whether it walks through this without breaking it. Those that fly would end up inside of treetops. */
    public boolean brushesAside(BlockState state) {
        return !dinosaur.flying().canFly() && isGrownLeaf(state);
    }

    /** Clears its way for a while, even when it is calm. */
    public void pushThrough(int ticks) {
        pushUntil = dinosaur.tickCount + ticks;
    }

    private boolean isActive() {
        return dinosaur.physique().breaksTrees() && dinosaur.growth().isAdult()
            && (dinosaur.tramples() > 0 || dinosaur.isAggressive() || dinosaur.threat() != null || dinosaur.tickCount < pushUntil || isSpurredOn())
            && dinosaur.mayBreakTrees();
    }

    private boolean isSpurredOn() {
        return dinosaur.riding().isSprinting() || dinosaur.charging().isActive();
    }

    public static boolean isGrownLeaf(BlockState state) {
        return state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT);
    }

    private boolean isTree(BlockGetter level, BlockPos pos) {
        if (dinosaur.tickCount >= forgetAt) {
            knownLogs.clear();
            forgetAt = dinosaur.tickCount + MEMORY_TICKS;
        }
        if (!knownLogs.containsKey(pos.asLong())) {
            findLogs(level, pos);
        }
        return knownLogs.get(pos.asLong());
    }

    /** All logs of the tree this one belongs to, or none if it is no tree that grew. */
    public List<BlockPos> tree(BlockGetter level, BlockPos log) {
        if (!level.getBlockState(log).is(BlockTags.OVERWORLD_NATURAL_LOGS)) {
            return List.of();
        }
        List<BlockPos> logs = findLogs(level, log);
        return knownLogs.get(log.asLong()) ? logs : List.of();
    }

    /** The lowest log below this one, if it stands alone on the ground, or null. Quickly sorts out walls, branches and thick trunks. */
    static @Nullable BlockPos trunk(BlockGetter level, BlockPos top) {
        BlockPos.MutableBlockPos pos = top.mutable();
        while (level.getBlockState(pos).is(BlockTags.OVERWORLD_NATURAL_LOGS)) {
            pos.move(Direction.DOWN);
        }
        BlockPos lowest = pos.above();
        if (lowest.getY() >= top.getY() || !level.getBlockState(pos).is(BlockTags.DIRT)) {
            return null;
        }
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockState(lowest.relative(side)).is(BlockTags.LOGS)) {
                return null;
            }
        }
        return lowest;
    }

    /** All leaves around these logs, the closest ones first. @param farthest steps from a log */
    public static List<BlockPos> leaves(BlockGetter level, List<BlockPos> logs, int farthest) {
        List<BlockPos> leaves = new ArrayList<>();
        Map<BlockPos, Integer> distances = new HashMap<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>(logs);
        logs.forEach(log -> distances.put(log, 0));
        while (!open.isEmpty()) {
            BlockPos pos = open.poll();
            int distance = distances.get(pos) + 1;
            for (Direction direction : Direction.values()) {
                BlockPos next = pos.relative(direction);
                if (distance <= farthest && !distances.containsKey(next) && level.getBlockState(next).getBlock() instanceof LeavesBlock) {
                    distances.put(next, distance);
                    leaves.add(next);
                    open.add(next);
                }
            }
        }
        return leaves;
    }

    /** Collects the logs connected to this one, and remembers whether they are a tree. */
    private List<BlockPos> findLogs(BlockGetter level, BlockPos start) {
        List<BlockPos> logs = new ArrayList<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        LongOpenHashSet seen = new LongOpenHashSet();
        open.add(start.immutable());
        seen.add(start.asLong());
        int leaves = 0;
        boolean giant = false;
        while (!open.isEmpty() && !giant) {
            BlockPos log = open.poll();
            // What is connected to a giant is part of it, so most of its logs only have to find one that is known already.
            giant = logs.size() >= MAX_LOGS || !knownLogs.getOrDefault(log.asLong(), true) || GiantTree.isThick(level, log);
            logs.add(log);
            for (BlockPos neighbor : BlockPos.betweenClosed(log.offset(-1, -1, -1), log.offset(1, 1, 1))) {
                if (!seen.add(neighbor.asLong())) {
                    continue;
                }
                BlockState state = level.getBlockState(neighbor);
                if (state.is(BlockTags.OVERWORLD_NATURAL_LOGS)) {
                    open.add(neighbor.immutable());
                } else if (isGrownLeaf(state)) {
                    leaves++;
                }
            }
        }
        boolean tree = !giant && leaves >= MIN_LEAVES && (dinosaur.tramples() == 0 || logs.size() <= dinosaur.tramples());
        logs.forEach(log -> knownLogs.put(log.asLong(), tree));
        return logs;
    }

    /** Breaks what the body touches and what stands right in front of it. */
    public void tick() {
        if (!isActive()) {
            return;
        }
        effects = 0;
        if (dinosaur.tramples() > 0) {
            // Only what its legs and its body run into. Its neck goes through the treetops without a scratch.
            if (dinosaur.tickCount % TRAMPLE_INTERVAL == 0) {
                clear(dinosaur.getBoundingBox().inflate(TRAMPLE_MARGIN, 0.0, TRAMPLE_MARGIN).expandTowards(dinosaur.forward().scale((isSpurredOn() ? AHEAD_OF_RIDER : AHEAD) * dinosaur.getScale())));
            }
            return;
        }
        clear(dinosaur.getBoundingBox().expandTowards(dinosaur.forward().scale((isSpurredOn() ? AHEAD_OF_RIDER : AHEAD) * dinosaur.getScale())));
        for (DinosaurPart part : dinosaur.parts()) {
            if (part.region() != HitRegion.TAIL) {
                clear(part.getBoundingBox());
            }
        }
    }

    private void clear(AABB area) {
        for (BlockPos pos : BlockPos.betweenClosed(BlockPos.containing(area.minX, area.minY, area.minZ), BlockPos.containing(area.maxX, area.maxY, area.maxZ))) {
            BlockState state = dinosaur.level().getBlockState(pos);
            if (!clears(dinosaur.level(), pos, state) || dinosaur.tramples() > 0 && brushesAside(state)) {
                continue;
            }
            if (!state.is(BlockTags.OVERWORLD_NATURAL_LOGS)) {
                breakBlock(pos, false);
                continue;
            }
            dinosaur.level().playSound(null, pos, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, dinosaur.getSoundSource(), 2.0F, 0.6F);
            for (BlockPos log : findLogs(dinosaur.level(), pos)) {
                breakBlock(log, dinosaur.getRandom().nextFloat() < DROP_CHANCE);
                knownLogs.remove(log.asLong());
            }
        }
    }

    private void breakBlock(BlockPos pos, boolean drop) {
        if (drop && gathersWood()) {
            Block.getDrops(dinosaur.level().getBlockState(pos), (ServerLevel) dinosaur.level(), pos, null).stream().map(dinosaur.inventory()::addItem)
                .filter(left -> !left.isEmpty()).forEach(dinosaur::spawnAtLocation);
            dinosaur.level().destroyBlock(pos, false, dinosaur);
        } else if (drop || effects++ < EFFECTS_PER_TICK) {
            dinosaur.level().destroyBlock(pos, drop, dinosaur);
        } else {
            dinosaur.level().removeBlock(pos, false);
        }
    }

    /** Whether the wood goes into its inventory: with a rider, if bringing wood is its job. */
    private boolean gathersWood() {
        return dinosaur.riding().rider() != null && dinosaur.job() != null && dinosaur.job().haul() != null;
    }
}
