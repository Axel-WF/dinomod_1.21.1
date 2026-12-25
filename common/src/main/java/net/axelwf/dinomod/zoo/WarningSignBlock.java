package net.axelwf.dinomod.zoo;

import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.axelwf.dinomod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Stands on a post or hangs on its side. An empty hand changes the picture. */
public final class WarningSignBlock extends HorizontalDirectionalBlock {
    static final BooleanProperty HANGING = BooleanProperty.create("hanging");
    static final EnumProperty<Picture> PICTURE = EnumProperty.create("picture", Picture.class);
    private static final MapCodec<WarningSignBlock> CODEC = simpleCodec(WarningSignBlock::new);
    private static final VoxelShape STANDING_X = Block.box(1.0, 0.0, 6.0, 15.0, 16.0, 10.0);
    private static final VoxelShape STANDING_Z = Block.box(6.0, 0.0, 1.0, 10.0, 16.0, 15.0);
    private static final VoxelShape ON_NORTH = Block.box(1.0, 1.0, 0.0, 15.0, 15.0, 2.0);
    private static final VoxelShape ON_SOUTH = Block.box(1.0, 1.0, 14.0, 15.0, 15.0, 16.0);
    private static final VoxelShape ON_WEST = Block.box(0.0, 1.0, 1.0, 2.0, 15.0, 15.0);
    private static final VoxelShape ON_EAST = Block.box(14.0, 1.0, 1.0, 16.0, 15.0, 15.0);

    public WarningSignBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(HANGING, false).setValue(PICTURE, Picture.DANGER));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, HANGING, PICTURE);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        Direction facing = state.getValue(FACING);
        if (!state.getValue(HANGING)) {
            return facing.getAxis() == Direction.Axis.Z ? STANDING_X : STANDING_Z;
        }
        return switch (facing) {
            case SOUTH -> ON_NORTH;
            case NORTH -> ON_SOUTH;
            case EAST -> ON_WEST;
            default -> ON_EAST;
        };
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        Direction side = context.getClickedFace();
        BlockState standing = defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        BlockState state = side.getAxis().isHorizontal() ? standing.setValue(FACING, side).setValue(HANGING, true) : standing;
        if (state.canSurvive(context.getLevel(), context.getClickedPos())) {
            return state;
        }
        return standing.canSurvive(context.getLevel(), context.getClickedPos()) ? standing : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        Direction holder = holder(state);
        BlockPos behind = pos.relative(holder);
        // A post is thinner than its block, so vanilla sees nothing at its side to hang on to.
        return level.getBlockState(behind).is(ModBlocks.STEEL_POST.get()) || canSupportCenter(level, behind, holder.getOpposite());
    }

    private static Direction holder(BlockState state) {
        return state.getValue(HANGING) ? state.getValue(FACING).getOpposite() : Direction.DOWN;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side == holder(state) && !state.canSurvive(level, pos) ? Blocks.AIR.defaultBlockState() : state;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (!level.isClientSide) {
            level.setBlock(pos, state.cycle(PICTURE), UPDATE_ALL);
            level.playSound(null, pos, SoundEvents.ITEM_FRAME_ROTATE_ITEM, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }

    enum Picture implements StringRepresentable {
        DANGER,
        PREDATOR,
        FOOTPRINT,
        CLAWS,
        NO_FEEDING,
        KEEP_OUT;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
