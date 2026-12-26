package net.axelwf.dinomod.zoo;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.IronBarsBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.material.Fluids;

/** Reaches out to whatever closes the fence next to it, so that there is no gap. */
abstract class FencePartBlock extends CrossCollisionBlock {
    private static final float HEIGHT = 16.0F;

    /**
     * @param middle half the width of its middle, in pixels
     * @param arm half the width of its arms
     */
    FencePartBlock(float middle, float arm, Properties properties) {
        super(middle, arm, HEIGHT, HEIGHT, HEIGHT, properties);
        registerDefaultState(stateDefinition.any().setValue(NORTH, false).setValue(EAST, false).setValue(SOUTH, false).setValue(WEST, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(NORTH, EAST, SOUTH, WEST, WATERLOGGED);
    }

    /** Whether it reaches out to this neighbor, on top of walls, bars and everything with a solid side. */
    abstract boolean reaches(BlockState neighbor, Direction side);

    private boolean connects(BlockGetter level, BlockPos pos, BlockState neighbor, Direction side) {
        return reaches(neighbor, side) || neighbor.is(BlockTags.WALLS) || neighbor.getBlock() instanceof IronBarsBlock
            || SteelGateBlock.runsAlong(neighbor, side.getAxis()) || !isExceptionForConnection(neighbor) && neighbor.isFaceSturdy(level, pos, side.getOpposite());
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(WATERLOGGED, context.getLevel().getFluidState(context.getClickedPos()).getType() == Fluids.WATER);
        for (Direction side : Direction.Plane.HORIZONTAL) {
            BlockPos pos = context.getClickedPos().relative(side);
            state = state.setValue(PROPERTY_BY_DIRECTION.get(side), connects(context.getLevel(), pos, context.getLevel().getBlockState(pos), side));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return side.getAxis().isHorizontal() ? state.setValue(PROPERTY_BY_DIRECTION.get(side), connects(level, neighborPos, neighbor, side)) : state;
    }
}
