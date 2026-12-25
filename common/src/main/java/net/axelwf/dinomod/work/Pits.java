package net.axelwf.dinomod.work;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import org.jetbrains.annotations.Nullable;

/** The four pits around an antenna, one on each side. Nobody digs where somebody has built something. */
public final class Pits {
    /** From the antenna to the middle of each. */
    private static final int DISTANCE = 14;
    /** How far around a pit nothing may be built, in blocks. */
    private static final int MARGIN = 2;
    /** How much higher or lower than the container the ground may be there. */
    private static final int CLIMB = 8;
    /** Ticks after which it looks again whether somebody has built there. */
    private static final int CHECK_INTERVAL = 1200;
    private static final int UNKNOWN = Integer.MIN_VALUE;
    private static final Direction[] SIDES = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final String TAG = "Pits";

    private final WorkAntennaBlockEntity antenna;
    /** How high the ground was before anybody dug there. */
    private final int[] heights = new int[SIDES.length];
    private final long[] nextChecks = new long[SIDES.length];
    private final boolean[] free = new boolean[SIDES.length];
    /** What everybody is working on, so that two of them do not want the same. */
    private final Map<UUID, BlockPos> claims = new HashMap<>();

    Pits(WorkAntennaBlockEntity antenna) {
        this.antenna = antenna;
        Arrays.fill(heights, UNKNOWN);
    }

    public int count() {
        return SIDES.length;
    }

    /** Null if nobody can dig there: it is not loaded, too high or too low, or somebody has built there. */
    public @Nullable Pit get(int side) {
        Level level = antenna.getLevel();
        BlockPos middle = antenna.container().relative(SIDES[side], DISTANCE);
        int reach = Pit.RADIUS + MARGIN;
        if (!level.hasChunksAt(middle.offset(-reach, 0, -reach), middle.offset(reach, 0, reach))) {
            return null;
        }
        long now = level.getGameTime();
        if (now >= nextChecks[side]) {
            nextChecks[side] = now + CHECK_INTERVAL;
            if (heights[side] == UNKNOWN) {
                heights[side] = groundAround(level, middle);
                antenna.setChanged();
            }
            free[side] = Math.abs(heights[side] - middle.getY()) <= CLIMB && !isBuiltOn(level, middle.atY(heights[side]));
        }
        return free[side] ? new Pit(middle.atY(heights[side])) : null;
    }

    /** The middle one of the heights along its edge, where nobody digs. */
    private static int groundAround(Level level, BlockPos middle) {
        int edge = Pit.RADIUS + 1;
        return BlockPos.betweenClosedStream(middle.offset(-edge, 0, -edge), middle.offset(edge, 0, edge))
            .filter(pos -> Math.max(Math.abs(pos.getX() - middle.getX()), Math.abs(pos.getZ() - middle.getZ())) == edge)
            .mapToInt(pos -> ground(level, pos)).sorted().skip(4L * edge).findFirst().orElse(UNKNOWN);
    }

    /** Where feet would stand, without trees. */
    private static int ground(Level level, BlockPos column) {
        BlockPos.MutableBlockPos pos = level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).mutable();
        while (level.getBlockState(pos.move(Direction.DOWN)).is(BlockTags.LOGS) || level.getBlockState(pos).isAir()) {
            if (pos.getY() <= level.getMinBuildHeight()) {
                break;
            }
        }
        return pos.getY() + 1;
    }

    private static boolean isBuiltOn(Level level, BlockPos middle) {
        int reach = Pit.RADIUS + MARGIN;
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-reach, -Pit.RADIUS - MARGIN, -reach), middle.offset(reach, Pit.HILL + MARGIN, reach))) {
            BlockState state = level.getBlockState(pos);
            if (isBuilt(state) && !state.is(ModTags.PIT_FITTINGS)) {
                return true;
            }
        }
        return false;
    }

    /** Whether nature does not make this. */
    public static boolean isBuilt(BlockState state) {
        return !state.isAir() && !state.is(ModTags.NATURAL);
    }

    public void claim(UUID worker, BlockPos block) {
        claims.put(worker, block);
    }

    public void release(UUID worker) {
        claims.remove(worker);
    }

    /** Whether somebody else works on this. */
    public boolean isTaken(UUID worker, BlockPos block) {
        return claims.entrySet().stream().anyMatch(claim -> claim.getValue().equals(block) && !claim.getKey().equals(worker));
    }

    void save(CompoundTag tag) {
        tag.putIntArray(TAG, heights);
    }

    void load(CompoundTag tag) {
        int[] saved = tag.getIntArray(TAG);
        if (saved.length == heights.length) {
            System.arraycopy(saved, 0, heights, 0, heights.length);
        }
    }
}
