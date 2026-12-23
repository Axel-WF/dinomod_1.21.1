package net.axelwf.dinomod.entity.ai;

import it.unimi.dsi.fastutil.longs.Long2DoubleOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Tells whether a dinosaur can walk somewhere in a straight line, stepping over, jumping on or breaking what is in between. */
final class Footing {
    /** Deepest drop it walks off without a second thought, in blocks. */
    private static final int MAX_DROP = 6;
    private static final double STRIDE = 0.75;
    private static final double BLOCKED = Double.POSITIVE_INFINITY;
    private static final double NO_GROUND = Double.NEGATIVE_INFINITY;

    private final DinosaurEntity dinosaur;
    private final Long2DoubleOpenHashMap columns = new Long2DoubleOpenHashMap();
    private final LongOpenHashSet waterColumns = new LongOpenHashSet();
    private boolean swimming;
    private boolean jumping;

    Footing(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Whether the way leads up something too high to step on, before anything blocks it. */
    boolean needsJump(Vec3 from, Vec3 to) {
        walkStraight(from, to);
        return jumping;
    }

    /** The height the walk ends at, or NaN if something is in the way. Deep water is, unless the dinosaur is already in it. */
    double walkStraight(Vec3 from, Vec3 to) {
        columns.clear();
        waterColumns.clear();
        double half = dinosaur.getBbWidth() / 2.0;
        double y = from.y;
        double step = dinosaur.getAttributeValue(Attributes.STEP_HEIGHT);
        double climb = Math.max(dinosaur.maxUpStep(), dinosaur.climbHeight());
        jumping = false;
        swimming = dinosaur.isInDeepWater();
        int steps = Mth.ceil(to.subtract(from).horizontalDistance() / STRIDE);
        for (int i = 1; i <= steps; i++) {
            double x = Mth.lerp((double) i / steps, from.x, to.x);
            double z = Mth.lerp((double) i / steps, from.z, to.z);
            double ground = NO_GROUND;
            boolean wet = false;
            for (int columnX = Mth.floor(x - half); columnX <= Mth.floor(x + half); columnX++) {
                for (int columnZ = Mth.floor(z - half); columnZ <= Mth.floor(z + half); columnZ++) {
                    long key = ChunkPos.asLong(columnX, columnZ);
                    if (!columns.containsKey(key)) {
                        columns.put(key, ground(columnX, columnZ, y, climb));
                    }
                    ground = Math.max(ground, columns.get(key));
                    wet |= waterColumns.contains(key);
                }
            }
            if (ground > y + climb || ground < y - MAX_DROP) {
                return Double.NaN;
            }
            jumping |= !wet && ground > y + step;
            y = ground;
            climb = wet ? dinosaur.climbFromWater() : dinosaur.climbHeight();
        }
        return y;
    }

    /** Height the feet would be at in one column, for a dinosaur coming in at {@code y}. */
    private double ground(int x, int z, double y, double climb) {
        Level level = dinosaur.level();
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return BLOCKED;
        }
        double water = NO_GROUND;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, 0, z);
        for (int blockY = Mth.floor(y + dinosaur.getBbHeight()); blockY >= Mth.floor(y) - MAX_DROP - 1; blockY--) {
            BlockState state = level.getBlockState(pos.setY(blockY));
            if (state.isAir() || dinosaur.trees().clears(level, pos, state)) {
                continue;
            }
            FluidState fluid = state.getFluidState();
            if (fluid.is(FluidTags.LAVA)) {
                return BLOCKED;
            }
            if (water == NO_GROUND && fluid.is(FluidTags.WATER)) {
                water = blockY + fluid.getHeight(level, pos);
            }
            VoxelShape shape = state.getCollisionShape(level, pos);
            if (!shape.isEmpty()) {
                double top = blockY + shape.max(Direction.Axis.Y);
                if (top > y + climb || dinosaur.canJump() && top > y + dinosaur.getAttributeValue(Attributes.STEP_HEIGHT) && !hasRoom(level, pos, top)) {
                    return BLOCKED;
                }
                return water - top > dinosaur.paddleDepth() ? swimmingHeight(x, z, top, water) : top;
            }
        }
        return water == NO_GROUND ? NO_GROUND : swimmingHeight(x, z, NO_GROUND, water);
    }

    /** Whether it fits on top of a ledge, which its body is not next to yet. */
    private boolean hasRoom(Level level, BlockPos.MutableBlockPos pos, double floor) {
        for (int blockY = Mth.ceil(floor); blockY < floor + dinosaur.getBbHeight(); blockY++) {
            BlockState state = level.getBlockState(pos.setY(blockY));
            if (!state.getCollisionShape(level, pos).isEmpty() && !dinosaur.trees().clears(level, pos, state)) {
                return false;
            }
        }
        return true;
    }

    private double swimmingHeight(int x, int z, double bottom, double surface) {
        if (!swimming) {
            return BLOCKED;
        }
        waterColumns.add(ChunkPos.asLong(x, z));
        return Math.max(bottom, surface - dinosaur.swimDepth());
    }
}
