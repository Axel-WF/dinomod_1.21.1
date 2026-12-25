package net.axelwf.dinomod.zoo;

import com.mojang.serialization.MapCodec;
import net.axelwf.dinomod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** One block of the {@link Cables} between two posts. It needs something to hold on to at both ends, so when one is cut the whole row goes. */
public final class SteelCableBlock extends Block implements SimpleWaterloggedBlock {
    /** Of what stops a body, in pixels. */
    static final float HALF_WIDTH = 2.0F;
    static final BooleanProperty ALONG_X = BooleanProperty.create("along_x");
    static final BooleanProperty ALONG_Z = BooleanProperty.create("along_z");
    private static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final MapCodec<SteelCableBlock> CODEC = simpleCodec(SteelCableBlock::new);
    private static final VoxelShape WALL_X = Block.box(0.0, 0.0, 8.0 - HALF_WIDTH, 16.0, 16.0, 8.0 + HALF_WIDTH);
    private static final VoxelShape WALL_Z = Block.box(8.0 - HALF_WIDTH, 0.0, 0.0, 8.0 + HALF_WIDTH, 16.0, 16.0);
    private static final VoxelShape WALLS = Shapes.or(WALL_X, WALL_Z);
    /** Only the cable itself, so that one can reach through above and below it. */
    private static final VoxelShape CABLE_X = Block.box(0.0, 6.5, 6.5, 16.0, 9.5, 9.5);
    private static final VoxelShape CABLE_Z = Block.box(6.5, 6.5, 0.0, 9.5, 9.5, 16.0);
    private static final VoxelShape CABLES = Shapes.or(CABLE_X, CABLE_Z);

    public SteelCableBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(ALONG_X, true).setValue(ALONG_Z, false).setValue(WATERLOGGED, false));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(ALONG_X, ALONG_Z, WATERLOGGED);
    }

    private static BooleanProperty property(Direction.Axis axis) {
        return axis == Direction.Axis.X ? ALONG_X : ALONG_Z;
    }

    static boolean runsAlong(BlockState state, Direction.Axis axis) {
        return state.getBlock() instanceof SteelCableBlock && state.getValue(property(axis));
    }

    static boolean isWater(BlockState state) {
        return state.getFluidState().is(Fluids.WATER);
    }

    /** A cable in the place of this block, which may be one that runs the other way. */
    static BlockState along(BlockState old, Direction.Axis axis) {
        BlockState cable = old.getBlock() instanceof SteelCableBlock ? old
            : ModBlocks.STEEL_CABLE.get().defaultBlockState().setValue(ALONG_X, false).setValue(WATERLOGGED, isWater(old));
        return cable.setValue(property(axis), true);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return !state.getValue(ALONG_X) ? CABLE_Z : state.getValue(ALONG_Z) ? CABLES : CABLE_X;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Bars.letThrough(context) ? Shapes.empty() : !state.getValue(ALONG_X) ? WALL_Z : state.getValue(ALONG_Z) ? WALLS : WALL_X;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        Direction.Axis axis = side.getAxis();
        if (axis.isVertical() || !state.getValue(property(axis)) || runsAlong(neighbor, axis) || !neighbor.is(this) && !neighbor.canBeReplaced()) {
            return state;
        }
        BlockState left = state.setValue(property(axis), false);
        return left.getValue(ALONG_X) || left.getValue(ALONG_Z) ? left : state.getFluidState().createLegacyBlock();
    }

    /** Whatever one places onto a cable takes its place, like a gate or another post. */
    @Override
    protected boolean canBeReplaced(BlockState state, BlockPlaceContext context) {
        return true;
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return rotation == Rotation.NONE || rotation == Rotation.CLOCKWISE_180 ? state
            : state.setValue(ALONG_X, state.getValue(ALONG_Z)).setValue(ALONG_Z, state.getValue(ALONG_X));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state;
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return new ItemStack(ModBlocks.STEEL_POST.get());
    }
}
