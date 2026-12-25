package net.axelwf.dinomod.world;

import net.axelwf.dinomod.nest.NestStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.BlockStateConfiguration;

/** A giant that fell a long time ago. It is hollow: a player fits in, and a raptor does not. */
public final class FallenTrunkFeature extends Feature<BlockStateConfiguration> {
    private static final double RADIUS = 2.3;
    /** Leaves one block of floor, three high, with room for the shoulders. */
    private static final double HOLLOW = 1.1;
    private static final int SHORTEST = 5;
    private static final int LONGEST = 11;
    private static final int UNEVEN = 2;
    /** Between its end and the middle of a wild nest. */
    private static final int NEST_ROOM = 6;
    private static final float MOSS_CHANCE = 0.45F;
    private static final float BROKEN_CHANCE = 0.4F;
    private static final int UPDATE_FLAGS = 19;

    public FallenTrunkFeature() {
        super(BlockStateConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<BlockStateConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        Direction.Axis axis = random.nextBoolean() ? Direction.Axis.X : Direction.Axis.Z;
        int half = Mth.nextInt(random, SHORTEST, LONGEST);
        if (!level.getBlockState(origin.below()).is(BlockTags.DIRT) || !level.getFluidState(origin).isEmpty() || !hasRoom(level, origin, axis, half) || NestStructure.isNear(level, origin, half + NEST_ROOM)) {
            return false;
        }
        BlockState log = context.config().state.setValue(RotatedPillarBlock.AXIS, axis);
        int reach = Mth.ceil(RADIUS);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int along = -half; along <= half; along++) {
            for (int up = -reach; up <= reach; up++) {
                for (int side = -reach; side <= reach; side++) {
                    double distance = Math.sqrt(up * up + side * side);
                    if (distance > RADIUS || Math.abs(along) == half && random.nextFloat() < BROKEN_CHANCE) {
                        continue;
                    }
                    BlockState there = level.getBlockState(move(pos, origin, axis, along, up, side));
                    if (!GiantTree.isFree(there) && !there.is(BlockTags.DIRT)) {
                        continue;
                    }
                    level.setBlock(pos, distance <= HOLLOW ? Blocks.AIR.defaultBlockState() : log, UPDATE_FLAGS);
                    boolean top = distance > HOLLOW && up > 0 && Math.sqrt((up + 1) * (up + 1) + side * side) > RADIUS;
                    if (top && random.nextFloat() < MOSS_CHANCE && level.getBlockState(pos.move(Direction.UP)).isAir()) {
                        level.setBlock(pos, Blocks.MOSS_CARPET.defaultBlockState(), UPDATE_FLAGS);
                    }
                }
            }
        }
        return true;
    }

    /** Its lowest layer is in the ground, so that the floor inside is level with it. */
    private static BlockPos.MutableBlockPos move(BlockPos.MutableBlockPos pos, BlockPos origin, Direction.Axis axis, int along, int up, int side) {
        return axis == Direction.Axis.X ? pos.set(origin.getX() + along, origin.getY() + 1 + up, origin.getZ() + side) : pos.set(origin.getX() + side, origin.getY() + 1 + up, origin.getZ() + along);
    }

    private static boolean hasRoom(WorldGenLevel level, BlockPos origin, Direction.Axis axis, int half) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int along = -half; along <= half; along += 2) {
            for (int side = -2; side <= 2; side += 2) {
                move(pos, origin, axis, along, 1, side);
                if (Math.abs(level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, pos.getX(), pos.getZ()) - origin.getY()) > UNEVEN || level.getBlockState(pos).is(BlockTags.LOGS)) {
                    return false;
                }
            }
        }
        return true;
    }
}
