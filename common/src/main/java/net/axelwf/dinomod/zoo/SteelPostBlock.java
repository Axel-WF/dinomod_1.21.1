package net.axelwf.dinomod.zoo;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Strings {@link Cables} to the posts around it as soon as it stands. An empty hand strings those again that somebody has cut. */
public final class SteelPostBlock extends FencePartBlock {
    private static final MapCodec<SteelPostBlock> CODEC = simpleCodec(SteelPostBlock::new);
    private static final float RADIUS = 3.0F;

    public SteelPostBlock(Properties properties) {
        super(RADIUS, SteelCableBlock.HALF_WIDTH, properties);
    }

    @Override
    protected MapCodec<? extends CrossCollisionBlock> codec() {
        return CODEC;
    }

    @Override
    boolean reaches(BlockState neighbor, Direction side) {
        return SteelCableBlock.runsAlong(neighbor, side.getAxis());
    }

    /** Only the post itself stops arrows, and not its cables. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return super.getCollisionShape(Bars.letThrough(context) ? defaultBlockState() : state, level, pos, context);
    }

    @Override
    protected void onPlace(BlockState state, Level level, BlockPos pos, BlockState oldState, boolean moved) {
        if (!oldState.is(this)) {
            level.scheduleTick(pos, this, 1);
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        Cables.stringAround(level, pos);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        // Vanilla also comes here with an item that does nothing itself, but might want to be placed.
        if (!player.getMainHandItem().isEmpty()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel server && restring(server, pos)) {
            level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** From the bottom of the whole post to its top. */
    private boolean restring(ServerLevel level, BlockPos pos) {
        BlockPos.MutableBlockPos part = pos.mutable();
        while (level.getBlockState(part.below()).is(this)) {
            part.move(Direction.DOWN);
        }
        boolean strung = false;
        for (; level.getBlockState(part).is(this); part.move(Direction.UP)) {
            strung |= Cables.stringAround(level, part.immutable());
        }
        return strung;
    }
}
