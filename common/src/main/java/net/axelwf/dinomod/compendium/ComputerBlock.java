package net.axelwf.dinomod.compendium;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** A desk with a computer on it, two blocks wide and two high. It shows whoever uses it his own {@link Compendium}. */
public final class ComputerBlock extends HorizontalDirectionalBlock {
    public static final EnumProperty<DoubleBlockHalf> HALF = BlockStateProperties.DOUBLE_BLOCK_HALF;
    /** As one sees it from the front. */
    public static final BooleanProperty RIGHT = BooleanProperty.create("right");
    private static final MapCodec<ComputerBlock> CODEC = simpleCodec(ComputerBlock::new);
    private static final int LIGHT = 8;
    /** By direction, because the desk ends a bit before its block and the screen stands at the back. */
    private static final VoxelShape[] DESK = {Block.box(0, 0, 1, 16, 14, 16), Block.box(0, 0, 0, 15, 14, 16), Block.box(0, 0, 0, 16, 14, 15), Block.box(1, 0, 0, 16, 14, 16)};
    private static final VoxelShape[] SCREEN = {Block.box(0, 0, 0, 16, 15, 9), Block.box(7, 0, 0, 16, 15, 16), Block.box(0, 0, 7, 16, 15, 16), Block.box(0, 0, 0, 9, 15, 16)};

    public ComputerBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.SOUTH).setValue(HALF, DoubleBlockHalf.LOWER).setValue(RIGHT, false));
    }

    /** Only the part that shines gives light. */
    public static int light(BlockState state) {
        return isScreen(state) ? LIGHT : 0;
    }

    /** Whether this part is the one that shines in the dark. */
    public static boolean isScreen(BlockState state) {
        return state.getValue(HALF) == DoubleBlockHalf.UPPER && !state.getValue(RIGHT);
    }

    @Override
    protected MapCodec<ComputerBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HALF, RIGHT);
    }

    // ---- its four parts

    private static Direction toRight(BlockState state) {
        return state.getValue(FACING).getCounterClockWise();
    }

    /** The lower left one, to which the others belong. */
    private static BlockPos first(BlockState state, BlockPos pos) {
        BlockPos below = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
        return state.getValue(RIGHT) ? below.relative(toRight(state).getOpposite()) : below;
    }

    /** All others than the one at this place. */
    private static List<BlockPos> others(BlockState state, BlockPos pos) {
        BlockPos first = first(state, pos);
        BlockPos right = first.relative(toRight(state));
        List<BlockPos> all = new ArrayList<>(List.of(first, right, first.above(), right.above()));
        all.remove(pos);
        return all;
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        Level level = context.getLevel();
        for (BlockPos other : others(state, context.getClickedPos())) {
            if (!level.getWorldBorder().isWithinBounds(other) || level.isOutsideBuildHeight(other) || !level.getBlockState(other).canBeReplaced(context)) {
                return null;
            }
        }
        return state;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        super.setPlacedBy(level, pos, state, placer, stack);
        if (!level.isClientSide) {
            BlockPos right = pos.relative(toRight(state));
            // They only look at each other once all of them are there.
            int quiet = Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE;
            level.setBlock(right, state.setValue(RIGHT, true), quiet);
            level.setBlock(pos.above(), state.setValue(HALF, DoubleBlockHalf.UPPER), quiet);
            level.setBlock(right.above(), state.setValue(RIGHT, true).setValue(HALF, DoubleBlockHalf.UPPER), quiet);
            others(state, pos).forEach(other -> level.blockUpdated(other, this));
        }
    }

    /** Without one of its parts there is none at all. */
    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        Direction toHalf = state.getValue(HALF) == DoubleBlockHalf.LOWER ? Direction.UP : Direction.DOWN;
        Direction toSide = state.getValue(RIGHT) ? toRight(state).getOpposite() : toRight(state);
        boolean lost = side == toHalf && !neighbor.equals(state.cycle(HALF)) || side == toSide && !neighbor.equals(state.cycle(RIGHT));
        return lost ? Blocks.AIR.defaultBlockState() : state;
    }

    /** In creative mode it leaves nothing behind. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        BlockPos first = first(state, pos);
        if (!level.isClientSide && player.isCreative() && !first.equals(pos) && level.getBlockState(first).is(this)) {
            level.setBlock(first, Blocks.AIR.defaultBlockState(), Block.UPDATE_ALL | Block.UPDATE_SUPPRESS_DROPS);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return (state.getValue(HALF) == DoubleBlockHalf.LOWER ? DESK : SCREEN)[state.getValue(FACING).get2DDataValue()];
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer user) {
            Compendiums.open(user, true);
            level.playSound(null, pos, SoundEvents.STONE_BUTTON_CLICK_ON, SoundSource.BLOCKS, 0.5F, 1.4F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
