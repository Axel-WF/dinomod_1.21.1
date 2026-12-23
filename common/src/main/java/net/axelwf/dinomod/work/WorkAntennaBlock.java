package net.axelwf.dinomod.work;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.Locale;
import java.util.Map;
import net.axelwf.dinomod.platform.ItemStorages;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.roster.RosterMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** Sticks to anything that holds items. Dinosaurs that are registered at it bring what they find there, see {@link WorkAntennaBlockEntity}. */
public final class WorkAntennaBlock extends BaseEntityBlock {
    /** Points away from the container. */
    public static final DirectionProperty FACING = BlockStateProperties.FACING;
    public static final EnumProperty<Light> LIGHT = EnumProperty.create("light", Light.class);
    private static final MapCodec<WorkAntennaBlock> CODEC = simpleCodec(WorkAntennaBlock::new);
    private static final Map<Direction, VoxelShape> SHAPES = new EnumMap<>(Map.of(
        Direction.UP, Block.box(5.0, 0.0, 5.0, 11.0, 15.0, 11.0), Direction.DOWN, Block.box(5.0, 1.0, 5.0, 11.0, 16.0, 11.0),
        Direction.SOUTH, Block.box(5.0, 5.0, 0.0, 11.0, 11.0, 15.0), Direction.NORTH, Block.box(5.0, 5.0, 1.0, 11.0, 11.0, 16.0),
        Direction.EAST, Block.box(0.0, 5.0, 5.0, 15.0, 11.0, 11.0), Direction.WEST, Block.box(1.0, 5.0, 5.0, 16.0, 11.0, 11.0)));

    public WorkAntennaBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.UP).setValue(LIGHT, Light.IDLE));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIGHT);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(FACING));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.setValue(FACING, mirror.mirror(state.getValue(FACING)));
    }

    static BlockPos container(BlockPos pos, BlockState state) {
        return pos.relative(state.getValue(FACING).getOpposite());
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState().setValue(FACING, context.getClickedFace());
        return state.canSurvive(context.getLevel(), context.getClickedPos()) ? state : null;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        BlockPos container = container(pos, state);
        // Only the server knows for sure what holds items.
        return level instanceof Level world && !world.isClientSide ? ItemStorages.exists(world, container, state.getValue(FACING)) : level.getBlockEntity(container) != null;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return side != state.getValue(FACING).getOpposite() || state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new WorkAntennaBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlocks.WORK_ANTENNA_ENTITY.get(), (world, pos, at, antenna) -> antenna.tick());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer user && level.getBlockEntity(pos) instanceof WorkAntennaBlockEntity antenna) {
            RosterMenu.open(user, antenna, getName());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof WorkAntennaBlockEntity antenna) {
            antenna.dismissAll();
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    public enum Light implements StringRepresentable {
        /** Nobody works here. */
        IDLE,
        WORKING,
        /** Something did not fit into the container. */
        FULL;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
