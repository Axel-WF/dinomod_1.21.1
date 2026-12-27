package net.axelwf.dinomod.nest;

import com.mojang.serialization.MapCodec;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Eggs under the sand of a beach, 2 x 2 blocks. The part in the north-west has the {@link TurtleNestBlockEntity}, which holds the eggs like that of
 * every other nest and draws everything. A brush takes off the sand, one layer after the other.
 */
public final class TurtleNestBlock extends BaseEntityBlock {
    /** How many layers of sand there are on it, and how many are gone. */
    static final int LAYERS = 3;
    public static final IntegerProperty BRUSHED = IntegerProperty.create("brushed", 0, LAYERS);
    public static final BooleanProperty RED = BooleanProperty.create("red");
    private static final IntegerProperty X = IntegerProperty.create("x", 0, 1);
    private static final IntegerProperty Z = IntegerProperty.create("z", 0, 1);
    private static final MapCodec<TurtleNestBlock> CODEC = simpleCodec(TurtleNestBlock::new);
    /** Around the heap, and how high that is without so many layers, in pixels. */
    private static final double EDGE = 3.0;
    private static final double[] HEIGHTS = {6.0, 5.0, 3.0, 3.0};
    private static final int PICK_UP_COOLDOWN = 10;
    private static final int DUST = 30;

    public TurtleNestBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(X, 0).setValue(Z, 0).setValue(BRUSHED, 0).setValue(RED, false));
    }

    @Override
    protected MapCodec<TurtleNestBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(X, Z, BRUSHED, RED);
    }

    private static BlockPos corner(BlockState state, BlockPos pos) {
        return pos.offset(-state.getValue(X), 0, -state.getValue(Z));
    }

    /** The one this part belongs to, or null if there is none. */
    public static @Nullable TurtleNestBlockEntity at(BlockGetter level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return state.getBlock() instanceof TurtleNestBlock && level.getBlockEntity(corner(state, pos)) instanceof TurtleNestBlockEntity nest ? nest : null;
    }

    private static Iterable<BlockPos> parts(BlockPos corner) {
        return BlockPos.betweenClosed(corner, corner.offset(1, 0, 1));
    }

    /** Whether there is nothing but sand below it, and nothing but a track on that. */
    public static boolean fits(LevelReader level, BlockPos corner) {
        for (BlockPos pos : parts(corner)) {
            BlockState state = level.getBlockState(pos);
            if (!state.isAir() && !(state.getBlock() instanceof TurtleTrackBlock) || !level.getBlockState(pos.below()).is(ModTags.TURTLES_NEST_IN)) {
                return false;
            }
        }
        return true;
    }

    /** Puts one there, no matter what is there. */
    public static @Nullable TurtleNestBlockEntity build(Level level, BlockPos corner, int brushed) {
        BlockState state = ModBlocks.TURTLE_NEST.get().defaultBlockState().setValue(BRUSHED, brushed).setValue(RED, level.getBlockState(corner.below()).is(Blocks.RED_SAND));
        for (BlockPos pos : parts(corner)) {
            level.setBlockAndUpdate(pos, state.setValue(X, pos.getX() - corner.getX()).setValue(Z, pos.getZ() - corner.getZ()));
        }
        return at(level, corner);
    }

    static void brush(Level level, BlockPos corner, int brushed) {
        for (BlockPos pos : parts(corner)) {
            BlockState state = level.getBlockState(pos);
            if (state.getBlock() instanceof TurtleNestBlock) {
                level.setBlockAndUpdate(pos, state.setValue(BRUSHED, brushed));
            }
        }
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        double west = state.getValue(X) == 0 ? EDGE : 0.0;
        double north = state.getValue(Z) == 0 ? EDGE : 0.0;
        return box(west, 0.0, north, west + 16.0 - EDGE, HEIGHTS[state.getValue(BRUSHED)], north + 16.0 - EDGE);
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(X) == 0 && state.getValue(Z) == 0 ? new TurtleNestBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlocks.TURTLE_NEST_ENTITY.get(), (world, pos, at, nest) -> nest.tick());
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    /** Whichever part goes, all others go too. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(this)) {
            BlockPos corner = corner(state, pos);
            if (!pos.equals(corner)) {
                if (level.getBlockState(corner).is(this)) {
                    level.removeBlock(corner, false);
                }
            } else if (level instanceof ServerLevel world) {
                if (level.getBlockEntity(pos) instanceof TurtleNestBlockEntity nest) {
                    nest.breakEggs(world);
                }
                for (BlockPos part : parts(corner)) {
                    if (!part.equals(pos) && level.getBlockState(part).is(this)) {
                        level.removeBlock(part, false);
                    }
                }
                world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 1.0, pos.getY() + 0.2, pos.getZ() + 1.0, DUST, 0.5, 0.1, 0.5, 0.05);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    /** Or the click would never get to the brush. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return stack.getItem() instanceof BrushItem ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION : ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
    }

    /** Takes the egg somebody looks at while sneaking, like out of any other nest. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        TurtleNestBlockEntity nest = at(level, pos);
        if (nest == null) {
            return InteractionResult.PASS;
        }
        if (state.getValue(BRUSHED) < LAYERS) {
            if (!level.isClientSide) {
                player.displayClientMessage(Component.translatable("nest.dinomod.buried"), true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if (nest.isEmpty() || !player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel) {
            nest.alarm(player);
            player.setItemInHand(InteractionHand.MAIN_HAND, nest.take(player.getEyePosition(), hit.getLocation()));
            // Or holding the button a bit too long would put it down.
            player.getCooldowns().addCooldown(ModItems.EGG.get(), PICK_UP_COOLDOWN);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 0.8F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
