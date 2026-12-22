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

/** Tells whether a dinosaur can walk somewhere in a straight line, stepping over or breaking what is in between. */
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

    Footing(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** The height the walk ends at, or NaN if something is in the way. Deep water is, unless the dinosaur is already in it. */
    double walkStraight(Vec3 from, Vec3 to) {
        columns.clear();
        waterColumns.clear();
        double half = dinosaur.getBbWidth() / 2.0;
        double y = from.y;
        double climb = dinosaur.maxUpStep();
        swimming = dinosaur.isInDeepWater();
        int steps = Mth.ceil(to.subtract(from).horizontalDistance() / STRIDE);
        for (int step = 1; step <= steps; step++) {
            double x = Mth.lerp((double) step / steps, from.x, to.x);
            double z = Mth.lerp((double) step / steps, from.z, to.z);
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
            y = ground;
            climb = wet ? dinosaur.climbFromWater() : dinosaur.getAttributeValue(Attributes.STEP_HEIGHT);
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
                return top > y + climb ? BLOCKED : water - top > dinosaur.paddleDepth() ? swimmingHeight(x, z, top, water) : top;
            }
        }
        return water == NO_GROUND ? NO_GROUND : swimmingHeight(x, z, NO_GROUND, water);
    }

    private double swimmingHeight(int x, int z, double bottom, double surface) {
        if (!swimming) {
            return BLOCKED;
        }
        waterColumns.add(ChunkPos.asLong(x, z));
        return Math.max(bottom, surface - dinosaur.swimDepth());
    }
}
