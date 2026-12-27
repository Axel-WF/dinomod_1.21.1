package net.axelwf.dinomod.egg;

import com.mojang.serialization.MapCodec;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.SimpleWaterloggedBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/** An egg on the ground. Everything about it is in its {@link EggBlockEntity}, and it always comes back as an item. */
public final class EggBlock extends BaseEntityBlock implements SimpleWaterloggedBlock {
    public static final EnumProperty<EggTraits.Size> SIZE = EnumProperty.create("size", EggTraits.Size.class);
    /** Only for the eggs of fish. */
    public static final BooleanProperty WATERLOGGED = BlockStateProperties.WATERLOGGED;
    private static final MapCodec<EggBlock> CODEC = simpleCodec(EggBlock::new);
    private static final int PICK_UP_COOLDOWN = 10;
    private static final Map<EggTraits.Size, VoxelShape> SHAPES = new EnumMap<>(EggTraits.Size.class);

    static {
        for (EggTraits.Size size : EggTraits.Size.values()) {
            double gap = Math.max(8.0 - size.width() / 2.0, 0.0);
            SHAPES.put(size, Block.box(gap, 0.0, gap, 16.0 - gap, size.height(), 16.0 - gap));
        }
    }

    public EggBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(SIZE, EggTraits.Size.MEDIUM).setValue(WATERLOGGED, false));
    }

    /** Where it belongs. That of a fish may also lie on land, but not for long. */
    public static BlockState stateOf(DinosaurEgg egg) {
        return ModBlocks.EGG.get().defaultBlockState().setValue(SIZE, egg.traits().size()).setValue(WATERLOGGED, egg.traits().isAquatic());
    }

    /** Whether a dinosaur can lay one there. */
    public static boolean fits(Level level, BlockPos pos, BlockState egg) {
        BlockState before = level.getBlockState(pos);
        return !level.isOutsideBuildHeight(pos) && before.canBeReplaced() && (egg.getValue(WATERLOGGED) ? before.getFluidState().isSourceOfType(Fluids.WATER) : before.getFluidState().isEmpty()) && egg.canSurvive(level, pos)
            && level.isUnobstructed(egg, pos, CollisionContext.empty());
    }

    /** @param keeper who gets the baby */
    public static void lay(ServerLevel level, BlockPos pos, DinosaurEgg egg, @Nullable UUID keeper) {
        level.setBlockAndUpdate(pos, stateOf(egg));
        if (level.getBlockEntity(pos) instanceof EggBlockEntity block) {
            block.lay(egg, keeper);
        }
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(SIZE, WATERLOGGED);
    }

    @Override
    protected FluidState getFluidState(BlockState state) {
        return state.getValue(WATERLOGGED) ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    /** A bucket only pours water over those that want it. */
    @Override
    public boolean canPlaceLiquid(@Nullable Player player, BlockGetter level, BlockPos pos, BlockState state, Fluid fluid) {
        return level.getBlockEntity(pos) instanceof EggBlockEntity egg && egg.isAquatic() && SimpleWaterloggedBlock.super.canPlaceLiquid(player, level, pos, state, fluid);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return SHAPES.get(state.getValue(SIZE));
    }

    /** Its renderer draws it. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return canSupportCenter(level, pos.below(), Direction.UP);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        if (state.getValue(WATERLOGGED)) {
            level.scheduleTick(pos, Fluids.WATER, Fluids.WATER.getTickDelay(level));
        }
        return state.canSurvive(level, pos) ? state : state.getFluidState().createLegacyBlock();
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new EggBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModBlocks.EGG_ENTITY.get(), level.isClientSide ? (world, pos, at, egg) -> egg.steam() : (world, pos, at, egg) -> egg.tick());
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (placer instanceof Player player && level.getBlockEntity(pos) instanceof EggBlockEntity egg) {
            egg.setKeeper(player);
        }
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof EggBlockEntity egg)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (stack.getOrDefault(DataComponents.POTION_CONTENTS, PotionContents.EMPTY).is(Potions.WATER) && stack.is(Items.POTION)) {
            if (!level.isClientSide) {
                egg.water();
                player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, new ItemStack(Items.GLASS_BOTTLE)));
                level.playSound(null, pos, SoundEvents.BOTTLE_EMPTY, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        } else if (stack.is(Items.BRUSH) && egg.isAquatic()) {
            if (!level.isClientSide) {
                egg.brush();
                stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
                level.playSound(null, pos, SoundEvents.BRUSH_GENERIC, SoundSource.BLOCKS, 1.0F, 1.0F);
            } else {
                scatterAlgae(level, pos);
            }
        } else if (stack.is(ModTags.STRAW) && !egg.hasStraw() && !egg.isAquatic()) {
            if (!level.isClientSide) {
                egg.cover();
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 1.0F);
            }
        } else if (stack.is(ModItems.THERMOMETER.get())) {
            if (level instanceof ServerLevel world) {
                player.displayClientMessage(egg.measure(world), true);
            }
        } else {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void scatterAlgae(Level level, BlockPos pos) {
        for (int i = 0; i < 12; i++) {
            level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, Blocks.MOSS_BLOCK.defaultBlockState()), pos.getX() + level.random.nextDouble(), pos.getY() + 0.9 * level.random.nextDouble(), pos.getZ() + level.random.nextDouble(), 0.0, 0.0, 0.0);
        }
    }

    /** Feels it, or picks it up while sneaking. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level instanceof ServerLevel world && level.getBlockEntity(pos) instanceof EggBlockEntity egg) {
            if (player.isSecondaryUseActive()) {
                // Vanilla only lets players with empty hands get here. The straw stays behind.
                player.setItemInHand(InteractionHand.MAIN_HAND, egg.toStack());
                // Or holding the button a bit too long would put it down again.
                player.getCooldowns().addCooldown(ModItems.EGG.get(), PICK_UP_COOLDOWN);
                level.removeBlock(pos, false);
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 0.8F);
            } else {
                player.displayClientMessage(egg.feel(world), true);
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    @Override
    protected List<ItemStack> getDrops(BlockState state, LootParams.Builder params) {
        return params.getOptionalParameter(LootContextParams.BLOCK_ENTITY) instanceof EggBlockEntity egg ? List.of(egg.toStack()) : List.of();
    }

    @Override
    public ItemStack getCloneItemStack(LevelReader level, BlockPos pos, BlockState state) {
        return level.getBlockEntity(pos) instanceof EggBlockEntity egg ? egg.toStack() : super.getCloneItemStack(level, pos, state);
    }
}
