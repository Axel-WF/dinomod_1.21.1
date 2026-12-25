package net.axelwf.dinomod.entity.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Mine;
import net.axelwf.dinomod.entity.Mining;
import net.axelwf.dinomod.entity.Work.Activity;
import net.axelwf.dinomod.registry.ModTags;
import net.axelwf.dinomod.work.Pit;
import net.axelwf.dinomod.work.Pits;
import net.axelwf.dinomod.work.WorkAntennaBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Digs for stone in the {@link Pits} around the antenna, one block after the other, and always the highest one of a column. It throws away the
 * ground above the stone, and leaves everything else where it is: other ores, trees, what is next to water, lava, a cave or anything that
 * somebody has built.
 */
public final class MineChore implements Chore {
    private static final int BREAK = 8;
    private static final int LONGER_BREAK = 10;
    /** How far around a block the ground above the stone goes with it. */
    private static final int SHOVEL = 2;
    private static final int RETRY = 200;
    /** Every block it digs changes the ways in a pit, so it soon tries again. */
    private static final int OUT_OF_REACH_TICKS = 40 * 20;
    /** Blocks it looks at closely before it decides, and ways it tries to find. */
    private static final int LOOKS = 24;
    private static final int PATHS = 4;
    /** How far above a pit it looks for trees, in blocks. */
    private static final int TREES = 8;
    private static final int DIRECTIONS = 16;
    /** Ticks to stand right in front of the block. After that it leaves it alone for a while. */
    private static final int LINE_UP_TICKS = 140;
    private static final double ARRIVED = 0.4;

    private final DinosaurEntity dinosaur;
    private final Mine mine;
    private final Mouth reach;
    private final OutOfReach outOfReach;
    private @Nullable WorkAntennaBlockEntity antenna;
    private @Nullable BlockPos block;
    private @Nullable Pit pit;
    /** Where it stands for that, and the way there. Null if it is there already. */
    private @Nullable Vec3 place;
    private @Nullable Path path;
    private Phase phase = Phase.WALK;
    private int lineUpUntil;
    private boolean done;

    public MineChore(DinosaurEntity dinosaur, Mine mine) {
        this.dinosaur = dinosaur;
        this.mine = mine;
        this.reach = new Mouth(dinosaur, mine.reach());
        this.outOfReach = new OutOfReach(dinosaur, OUT_OF_REACH_TICKS);
    }

    @Override
    public boolean find(WorkAntennaBlockEntity antenna) {
        this.antenna = antenna;
        block = null;
        outOfReach.clean();
        if (!dinosaur.mining().isAllowed()) {
            return false;
        }
        for (int side = 0; side < antenna.pits().count() && block == null; side++) {
            pit = antenna.pits().get(side);
            if (pit != null) {
                choose(candidates(pit));
            }
        }
        if (block == null) {
            return false;
        }
        antenna.pits().claim(dinosaur.getUUID(), block);
        return true;
    }

    /** The highest block of every column, if it may go. */
    private List<BlockPos> candidates(Pit pit) {
        List<BlockPos> blocks = new ArrayList<>();
        BlockPos middle = pit.middle();
        for (BlockPos column : BlockPos.betweenClosed(middle.offset(-Pit.RADIUS, 0, -Pit.RADIUS), middle.offset(Pit.RADIUS, 0, Pit.RADIUS))) {
            BlockPos highest = highest(pit, column);
            if (highest != null && mayTake(highest) && !outOfReach.contains(highest) && !antenna.pits().isTaken(dinosaur.getUUID(), highest)) {
                blocks.add(highest);
            }
        }
        blocks.sort(Comparator.<BlockPos>comparingInt(pit::turn).thenComparingDouble(found -> found.distToCenterSqr(dinosaur.position())));
        return blocks;
    }

    private @Nullable BlockPos highest(Pit pit, BlockPos column) {
        BlockPos.MutableBlockPos pos = column.mutable();
        int bottom = pit.bottom(column.getX(), column.getZ());
        for (int y = pit.middle().getY() + Pit.HILL + TREES; y >= bottom; y--) {
            if (!isOpen(pos.setY(y))) {
                return pit.contains(pos) ? pos.immutable() : null;
            }
        }
        return null;
    }

    /** Whether there is nothing in the way. Water is. */
    private boolean isOpen(BlockPos pos) {
        BlockState state = dinosaur.level().getBlockState(pos);
        return state.isAir() || state.getBlock() instanceof LeavesBlock || state.getFluidState().isEmpty() && !isDiggable(state) && state.getCollisionShape(dinosaur.level(), pos).isEmpty();
    }

    private boolean isDiggable(BlockState state) {
        return dinosaur.mining().isWorth(state) || state.is(mine.cover());
    }

    /** Whether it is stone or the ground above that, and nothing happens if it goes. What a torch hangs on stays. */
    private boolean mayTake(BlockPos pos) {
        if (!isDiggable(dinosaur.level().getBlockState(pos))) {
            return false;
        }
        for (Direction side : Direction.values()) {
            BlockState next = dinosaur.level().getBlockState(pos.relative(side));
            if (!next.getFluidState().isEmpty() || next.is(ModTags.PIT_FITTINGS)) {
                return false;
            }
        }
        // It would fall into a cave.
        if (isOpen(pos.below())) {
            return false;
        }
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
            if (Pits.isBuilt(dinosaur.level().getBlockState(near))) {
                return false;
            }
        }
        return true;
    }

    /** The first one it gets to. */
    private void choose(List<BlockPos> blocks) {
        int paths = 0;
        for (BlockPos candidate : blocks.subList(0, Math.min(blocks.size(), LOOKS))) {
            place = null;
            path = null;
            if (isRightInFront(candidate)) {
                block = candidate;
                return;
            }
            place = placeFor(candidate);
            if (place != null) {
                path = dinosaur.getNavigation().createPath(place.x, place.y, place.z, 0);
                if (path != null && path.canReach()) {
                    block = candidate;
                    return;
                }
                if (++paths >= PATHS) {
                    outOfReach.add(candidate);
                    return;
                }
            }
            outOfReach.add(candidate);
        }
    }

    private boolean isRightInFront(BlockPos pos) {
        double distance = Vec3.atBottomCenterOf(pos).subtract(dinosaur.position()).horizontalDistance();
        return Math.abs(distance - reach.reach()) <= ARRIVED && dinosaur.mining().reaches(pos.getY() - dinosaur.getBlockY());
    }

    /** Where it would stand to get at this block, as close as possible, or null. */
    private @Nullable Vec3 placeFor(BlockPos pos) {
        Vec3 best = null;
        for (int i = 0; i < DIRECTIONS; i++) {
            double angle = Math.TAU * i / DIRECTIONS;
            Vec3 middle = Vec3.atBottomCenterOf(pos).add(Math.cos(angle) * reach.reach(), 0.0, Math.sin(angle) * reach.reach());
            for (int down = -1; down <= 2; down++) {
                Vec3 place = middle.subtract(0.0, down, 0.0);
                if (!dinosaur.mining().reaches(down) || !canStand(place)) {
                    continue;
                }
                if (best == null || place.distanceToSqr(dinosaur.position()) < best.distanceToSqr(dinosaur.position())) {
                    best = place;
                }
                break;
            }
        }
        return best;
    }

    private boolean canStand(Vec3 place) {
        AABB body = dinosaur.getDimensions(Pose.STANDING).makeBoundingBox(place);
        return dinosaur.level().noBlockCollision(dinosaur, body) && !dinosaur.level().noBlockCollision(dinosaur, body.move(0.0, -0.5, 0.0)) && !dinosaur.level().containsAnyLiquid(body);
    }

    @Override
    public void start() {
        phase = Phase.WALK;
        done = false;
        lineUpUntil = 0;
        if (path != null) {
            dinosaur.getNavigation().moveTo(path, 1.0);
        }
    }

    @Override
    public void tick(WorkAntennaBlockEntity antenna) {
        if (phase == Phase.WALK) {
            walk();
        } else if (phase == Phase.DIG && !dinosaur.mining().isActive()) {
            phase = Phase.OVER;
        }
    }

    private void walk() {
        DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
        if (!navigation.isDone()) {
            return;
        }
        if (lineUpUntil == 0) {
            lineUpUntil = dinosaur.tickCount + LINE_UP_TICKS;
        }
        if (dinosaur.tickCount >= lineUpUntil || !mayTake(block)) {
            outOfReach.add(block);
            phase = Phase.OVER;
            return;
        }
        if (place != null) {
            if (place.subtract(dinosaur.position()).horizontalDistance() > ARRIVED && navigation.closeIn(place, 1.0)) {
                return;
            }
            place = null;
        }
        if (reach.lineUp(block) && dinosaur.mining().start(block, this::hit)) {
            phase = Phase.DIG;
        }
    }

    /** Stone breaks with the last hit and goes into its bag. The ground flies aside with every hit, a lot at once, or it would take all day until there is any stone. */
    private void hit(int left) {
        if (dinosaur.mining().isWorth(dinosaur.level().getBlockState(block))) {
            if (left == 0 && mayTake(block)) {
                clearPlant(block);
                dinosaur.mining().take(block, dinosaur.work()::carry);
                done = true;
            }
            return;
        }
        List<BlockPos> ground = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed(block.offset(-SHOVEL, 0, -SHOVEL), block.offset(SHOVEL, 0, SHOVEL))) {
            if (isLoose(pos)) {
                ground.add(pos.immutable());
            }
        }
        ground.sort(Comparator.comparingDouble(pos -> pos.distToCenterSqr(dinosaur.position())));
        for (BlockPos pos : ground.subList(0, Mth.positiveCeilDiv(ground.size(), left + 1))) {
            clearPlant(pos);
            dinosaur.level().destroyBlock(pos, false, dinosaur);
            done = true;
        }
    }

    /** Whether this ground may go together with its block. */
    private boolean isLoose(BlockPos pos) {
        return pit.contains(pos) && pit.turn(pos) <= pit.turn(block) + 1 && dinosaur.level().getBlockState(pos).is(mine.cover()) && isOpen(pos.above()) && mayTake(pos);
    }

    /** What grows on it would drop. */
    private void clearPlant(BlockPos pos) {
        BlockState above = dinosaur.level().getBlockState(pos.above());
        if (!above.isAir() && !(above.getBlock() instanceof LeavesBlock)) {
            ((ServerLevel) dinosaur.level()).removeBlock(pos.above(), false);
        }
    }

    @Override
    public boolean isActive() {
        return block != null && phase != Phase.OVER;
    }

    @Override
    public boolean isBusy() {
        return phase == Phase.DIG;
    }

    @Override
    public boolean stop() {
        if (antenna != null) {
            antenna.pits().release(dinosaur.getUUID());
        }
        block = null;
        return done;
    }

    @Override
    public int pause(RandomSource random) {
        return BREAK + random.nextInt(LONGER_BREAK);
    }

    @Override
    public int retry() {
        return RETRY;
    }

    @Override
    public Activity activity() {
        return Activity.MINING;
    }

    private enum Phase {
        WALK,
        DIG,
        OVER
    }
}
