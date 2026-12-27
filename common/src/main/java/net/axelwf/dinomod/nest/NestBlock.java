package net.axelwf.dinomod.nest;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * A nest, several blocks wide. The one in the middle has the {@link NestBlockEntity}, which holds the eggs and draws everything.
 * The others are only there to stand on, to click and to break, and none of them stays without the rest.
 */
public final class NestBlock extends BaseEntityBlock {
    private static final MapCodec<NestBlock> CODEC = RecordCodecBuilder.mapCodec(nest -> nest.group(
        StringRepresentable.fromEnum(EggTraits.Size::values).fieldOf("size").forGetter(NestBlock::size),
        StringRepresentable.fromEnum(NestLook::values).optionalFieldOf("look", NestLook.TWIGS).forGetter(NestBlock::look), propertiesCodec()).apply(nest, NestBlock::new));
    /** Blocks from the middle of the biggest one to its edge. */
    private static final int REACH = 3;
    /** Which part this is, with the middle at {@link #REACH}. */
    private static final IntegerProperty X = IntegerProperty.create("x", 0, 2 * REACH);
    private static final IntegerProperty Z = IntegerProperty.create("z", 0, 2 * REACH);
    /** The shape is made of columns this wide, in pixels. */
    private static final int COLUMN = 8;
    private static final int PICK_UP_COOLDOWN = 10;

    private final EggTraits.Size size;
    private final NestLook look;
    /** By how far they are from the middle. */
    private final Map<BlockPos, VoxelShape> parts = new HashMap<>();

    /** @param size of the eggs that fit into it */
    public NestBlock(EggTraits.Size size, NestLook look, Properties properties) {
        super(properties);
        this.size = size;
        this.look = look;
        registerDefaultState(stateDefinition.any().setValue(X, REACH).setValue(Z, REACH));
        for (BlockPos part : BlockPos.betweenClosed(-REACH, 0, -REACH, REACH, 0, REACH)) {
            VoxelShape shape = shape(part);
            if (!shape.isEmpty()) {
                parts.put(part.immutable(), shape);
            }
        }
    }

    private VoxelShape shape(BlockPos part) {
        VoxelShape shape = Shapes.empty();
        for (int x = 0; x < 16; x += COLUMN) {
            for (int z = 0; z < 16; z += COLUMN) {
                double height = height(Math.hypot(part.getX() * 16 + x - 8 + COLUMN / 2.0, part.getZ() * 16 + z - 8 + COLUMN / 2.0));
                if (height > 0.0) {
                    shape = Shapes.or(shape, box(x, 0.0, z, x + COLUMN, height, z + COLUMN));
                }
            }
        }
        return shape;
    }

    /** How high the model is this far from its middle, both in pixels. */
    private double height(double distance) {
        double[][] rings = look.isUnderWater() ? new double[][] {{18.0, 4.7}, {22.0, 10.0}, {36.0, 15.0}, {38.5, 3.0}} : switch (size) {
            case SMALL -> new double[][] {{8.5, 3.5}, {12.5, 5.5}, {17.0, 8.0}, {19.0, 6.0}, {21.5, 2.5}};
            case MEDIUM -> new double[][] {{14.5, 4.5}, {20.5, 8.0}, {29.5, 12.5}, {33.0, 9.0}, {37.0, 3.5}};
            case LARGE -> new double[][] {{21.5, 6.5}, {30.5, 11.0}, {44.5, 16.0}, {50.0, 13.0}, {56.0, 5.5}};
        };
        for (double[] ring : rings) {
            if (distance <= ring[0]) {
                return ring[1];
            }
        }
        return 0.0;
    }

    /** From the middle to its edge, in blocks. */
    static double radius(EggTraits.Size size) {
        return switch (size) {
            case SMALL -> 1.35;
            case MEDIUM -> 2.3;
            case LARGE -> 3.5;
        };
    }

    /** What stands where, counted from the middle. */
    Map<BlockPos, BlockState> parts() {
        Map<BlockPos, BlockState> states = new HashMap<>();
        parts.keySet().forEach(part -> states.put(part, state(part)));
        return states;
    }

    private BlockState state(BlockPos part) {
        return defaultBlockState().setValue(X, part.getX() + REACH).setValue(Z, part.getZ() + REACH);
    }

    public EggTraits.Size size() {
        return size;
    }

    public NestLook look() {
        return look;
    }

    /** What its files are called. */
    public String name() {
        return "nest_" + (look.isUnderWater() ? look : size).getSerializedName();
    }

    /** Whether these eggs belong into it. */
    boolean suits(DinosaurEgg egg) {
        return egg.traits().isAquatic() == look.isUnderWater();
    }

    /** One in the sea is always full of water, like the plants there. */
    @Override
    protected FluidState getFluidState(BlockState state) {
        return look.isUnderWater() ? Fluids.WATER.getSource(false) : super.getFluidState(state);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(X, Z);
    }

    private static BlockPos offset(BlockState state) {
        return new BlockPos(state.getValue(X) - REACH, 0, state.getValue(Z) - REACH);
    }

    private static BlockPos middle(BlockState state, BlockPos pos) {
        return pos.subtract(offset(state));
    }

    /** Whether there is a part of the nest around this middle. */
    private boolean isPart(BlockGetter level, BlockPos pos, BlockPos middle) {
        BlockState state = level.getBlockState(pos);
        return state.is(this) && middle(state, pos).equals(middle);
    }

    private static @Nullable NestBlockEntity nest(BlockState state, BlockGetter level, BlockPos pos) {
        return level.getBlockEntity(middle(state, pos)) instanceof NestBlockEntity nest ? nest : null;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return parts.getOrDefault(offset(state), Shapes.empty());
    }

    /** The one in the middle draws all of them. */
    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.ENTITYBLOCK_ANIMATED;
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return offset(state).equals(BlockPos.ZERO) ? new NestBlockEntity(pos, state) : null;
    }

    @Override
    public <T extends BlockEntity> @Nullable BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return level.isClientSide ? null : createTickerHelper(type, ModBlocks.NEST_ENTITY.get(), (world, pos, at, nest) -> nest.tick());
    }

    /** The parents come when somebody breaks it. */
    @Override
    public BlockState playerWillDestroy(Level level, BlockPos pos, BlockState state, Player player) {
        if (level instanceof ServerLevel world) {
            WildNests.of(world).robbed(world, middle(state, pos), player);
        }
        return super.playerWillDestroy(level, pos, state, player);
    }

    /** Whether there is enough level ground around this middle, dry or for one in the sea under water. */
    public boolean fits(LevelReader level, BlockPos middle) {
        return parts.keySet().stream().map(middle::offset).allMatch(pos -> {
            BlockState state = level.getBlockState(pos);
            return !level.isOutsideBuildHeight(pos) && state.canBeReplaced() && (look.isUnderWater() ? state.getFluidState().isSourceOfType(Fluids.WATER) : state.getFluidState().isEmpty()) && level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP);
        });
    }

    /** Puts all parts around this middle, no matter what is there. */
    public void build(Level level, BlockPos middle) {
        parts.keySet().forEach(part -> level.setBlockAndUpdate(middle.offset(part), state(part)));
    }

    @Override
    public @Nullable BlockState getStateForPlacement(BlockPlaceContext context) {
        if (fits(context.getLevel(), context.getClickedPos())) {
            return defaultBlockState();
        }
        if (context.getPlayer() != null && !context.getLevel().isClientSide) {
            context.getPlayer().displayClientMessage(Component.translatable(look.isUnderWater() ? "nest.dinomod.no_room.sea" : "nest.dinomod.no_room"), true);
        }
        return null;
    }

    @Override
    public void setPlacedBy(Level level, BlockPos pos, BlockState state, @Nullable LivingEntity placer, ItemStack stack) {
        if (!level.isClientSide) {
            build(level, pos);
        }
    }

    /** Whichever part goes, the one in the middle goes too, and takes all others with it. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean moved) {
        if (!newState.is(this)) {
            BlockPos middle = middle(state, pos);
            if (!pos.equals(middle)) {
                if (isPart(level, middle, middle)) {
                    level.removeBlock(middle, false);
                }
            } else if (level instanceof ServerLevel world) {
                if (level.getBlockEntity(pos) instanceof NestBlockEntity nest) {
                    nest.breakEggs(world);
                }
                WildNests.of(world).forget(pos);
                parts.keySet().stream().map(middle::offset).filter(part -> isPart(level, part, middle)).forEach(part -> level.removeBlock(part, false));
                double spread = size.width() / 16.0;
                world.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, 20 * parts.size() / 3, spread, 0.2, spread, 0.1);
            }
        }
        super.onRemove(state, level, pos, newState, moved);
    }

    /** Puts an egg into it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        DinosaurEgg egg = DinosaurEgg.from(stack);
        NestBlockEntity nest = nest(state, level, pos);
        if (egg == null || nest == null) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION;
        }
        if (!level.isClientSide) {
            if (!suits(egg)) {
                player.displayClientMessage(Component.translatable(look.isUnderWater() ? "nest.dinomod.too_wet" : "nest.dinomod.too_dry", egg.name()), true);
            } else if (egg.traits().size() != size) {
                player.displayClientMessage(Component.translatable("nest.dinomod.wrong_size", egg.name()), true);
            } else if (nest.put(stack, hit.getLocation())) {
                stack.consume(1, player);
                level.playSound(null, pos, SoundEvents.GRASS_PLACE, SoundSource.BLOCKS, 1.0F, 0.8F);
            } else {
                player.displayClientMessage(Component.translatable("nest.dinomod.full"), true);
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Takes the egg somebody looks at while sneaking, like one on the ground. */
    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        NestBlockEntity nest = nest(state, level, pos);
        if (nest == null || nest.isEmpty() || !player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }
        if (level instanceof ServerLevel world) {
            WildNests.of(world).robbed(world, nest.getBlockPos(), player);
            // Vanilla only lets players with empty hands get here while they sneak.
            player.setItemInHand(InteractionHand.MAIN_HAND, nest.take(player.getEyePosition(), hit.getLocation()));
            // Or holding the button a bit too long would put it down again.
            player.getCooldowns().addCooldown(ModItems.EGG.get(), PICK_UP_COOLDOWN);
            level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.PLAYERS, 0.5F, 0.8F);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
