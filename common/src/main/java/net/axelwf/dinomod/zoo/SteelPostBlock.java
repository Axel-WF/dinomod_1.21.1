package net.axelwf.dinomod.zoo;

import com.mojang.serialization.MapCodec;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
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

/**
 * Strings {@link Cables} to the posts around it as soon as it stands. An empty hand strings those again that somebody has cut. If there are none,
 * it opens and closes the gate next to the post, because of an open one there is hardly anything left to click.
 */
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
        if (level instanceof ServerLevel server) {
            List<BlockPos> post = wholePost(level, pos);
            boolean strung = false;
            for (BlockPos part : post) {
                strung |= Cables.stringAround(server, part);
            }
            if (strung) {
                level.playSound(null, pos, SoundEvents.CHAIN_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
            } else {
                toggleGate(level, pos, post);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** From its bottom to its top. */
    private List<BlockPos> wholePost(Level level, BlockPos pos) {
        BlockPos.MutableBlockPos part = pos.mutable();
        while (level.getBlockState(part.below()).is(this)) {
            part.move(Direction.DOWN);
        }
        List<BlockPos> post = new ArrayList<>();
        for (; level.getBlockState(part).is(this); part.move(Direction.UP)) {
            post.add(part.immutable());
        }
        return post;
    }

    /** The one that begins closest to where somebody clicked. */
    private static void toggleGate(Level level, BlockPos clicked, List<BlockPos> post) {
        post.stream().flatMap(part -> Direction.Plane.HORIZONTAL.stream().filter(side -> SteelGateBlock.runsAlong(level.getBlockState(part.relative(side)), side.getAxis())).map(part::relative))
            .min(Comparator.comparingInt(clicked::distManhattan)).ifPresent(panel -> {
                BlockState gate = level.getBlockState(panel);
                ((SteelGateBlock) gate.getBlock()).toggle(level, panel, gate);
            });
    }
}
