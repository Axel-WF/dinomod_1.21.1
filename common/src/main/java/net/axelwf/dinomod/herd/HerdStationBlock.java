package net.axelwf.dinomod.herd;

import com.mojang.serialization.MapCodec;
import net.axelwf.dinomod.roster.RosterMenu;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.GlobalPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.HorizontalDirectionalBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Where players choose their {@link Herd}. The last one they used is its home. Knows nothing itself, so breaking it costs nobody anything. */
public final class HerdStationBlock extends HorizontalDirectionalBlock {
    private static final MapCodec<HerdStationBlock> CODEC = simpleCodec(HerdStationBlock::new);
    private static final VoxelShape ALONG_X = Block.box(0.0, 0.0, 4.0, 16.0, 16.0, 12.0);
    private static final VoxelShape ALONG_Z = Block.box(4.0, 0.0, 0.0, 12.0, 16.0, 16.0);

    public HerdStationBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH));
    }

    @Override
    protected MapCodec<? extends HorizontalDirectionalBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? ALONG_X : ALONG_Z;
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (player instanceof ServerPlayer user) {
            Herd herd = Herds.of(user.server).herd(user.getUUID());
            herd.setHome(GlobalPos.of(level.dimension(), pos));
            RosterMenu.open(user, new HerdDesk(user, herd, pos), getName());
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
