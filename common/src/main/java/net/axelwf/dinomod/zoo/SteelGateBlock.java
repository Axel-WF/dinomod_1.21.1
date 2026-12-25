package net.axelwf.dinomod.zoo;

import com.mojang.serialization.MapCodec;
import java.util.ArrayDeque;
import java.util.Collection;
import java.util.IntSummaryStatistics;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * One panel of a gate. All panels next to each other in the same plane are one gate, which rolls up into its top row.
 * That stays where it is, and so do the rails at both sides. By hand or with redstone at any of them.
 * The bars are drawn by the top panel of each column, see {@link SteelGateBlockEntity}.
 */
public final class SteelGateBlock extends Block implements EntityBlock {
    /** The way it runs, so one walks through across that. */
    static final EnumProperty<Direction.Axis> AXIS = BlockStateProperties.HORIZONTAL_AXIS;
    static final BooleanProperty OPEN = BlockStateProperties.OPEN;
    /** Whether it is open once it has finished moving. The same for the whole gate. */
    static final BooleanProperty OPENS = BooleanProperty.create("opens");
    static final BooleanProperty POWERED = BlockStateProperties.POWERED;
    /** Whether it holds the drum that the others roll up into. */
    static final BooleanProperty TOP = BooleanProperty.create("top");
    /** Whether there is a rail at its side in the west or north, and in the east or south. */
    static final BooleanProperty RAIL_BEFORE = BooleanProperty.create("rail_before");
    static final BooleanProperty RAIL_AFTER = BooleanProperty.create("rail_after");
    private static final MapCodec<SteelGateBlock> CODEC = simpleCodec(SteelGateBlock::new);
    /** Panels in one gate. That is 20 x 20 blocks. */
    private static final int MOST = 400;
    static final int TICKS_PER_ROW = 4;
    private static final VoxelShape PANEL_X = Block.box(0.0, 0.0, 6.0, 16.0, 16.0, 10.0);
    private static final VoxelShape PANEL_Z = Block.box(6.0, 0.0, 0.0, 10.0, 16.0, 16.0);
    private static final VoxelShape BEFORE_X = Block.box(0.0, 0.0, 5.0, 2.0, 16.0, 11.0);
    private static final VoxelShape BEFORE_Z = Block.box(5.0, 0.0, 0.0, 11.0, 16.0, 2.0);
    private static final VoxelShape AFTER_X = Block.box(14.0, 0.0, 5.0, 16.0, 16.0, 11.0);
    private static final VoxelShape AFTER_Z = Block.box(5.0, 0.0, 14.0, 11.0, 16.0, 16.0);

    public SteelGateBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(AXIS, Direction.Axis.X).setValue(OPEN, false).setValue(OPENS, false).setValue(POWERED, false)
            .setValue(TOP, true).setValue(RAIL_BEFORE, true).setValue(RAIL_AFTER, true));
    }

    @Override
    protected MapCodec<? extends Block> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(AXIS, OPEN, OPENS, POWERED, TOP, RAIL_BEFORE, RAIL_AFTER);
    }

    @Override
    public @Nullable BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return state.getValue(TOP) ? new SteelGateBlockEntity(pos, state) : null;
    }

    static boolean runsAlong(BlockState state, Direction.Axis axis) {
        return state.getBlock() instanceof SteelGateBlock && state.getValue(AXIS) == axis;
    }

    /** Whether an item that is used on this side goes on top of the gate. At its ends it makes it wider. */
    public static boolean isFront(BlockState state, Direction side) {
        return side.getAxis().isHorizontal() && side.getAxis() != state.getValue(AXIS);
    }

    // ---- building it

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = defaultBlockState().setValue(AXIS, context.getHorizontalDirection().getClockWise().getAxis());
        for (Direction side : Direction.values()) {
            BlockState neighbor = level.getBlockState(pos.relative(side));
            if (neighbor.is(this) && !isFront(neighbor, side)) {
                state = state.setValue(AXIS, neighbor.getValue(AXIS))
                    .setValue(OPEN, neighbor.getValue(OPENS)).setValue(OPENS, neighbor.getValue(OPENS)).setValue(POWERED, neighbor.getValue(POWERED));
                break;
            }
        }
        for (Direction side : Direction.values()) {
            state = fit(state, side, level.getBlockState(pos.relative(side)));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return fit(state, side, neighbor);
    }

    private BlockState fit(BlockState state, Direction side, BlockState neighbor) {
        boolean goesOn = runsAlong(neighbor, state.getValue(AXIS));
        if (side == Direction.UP) {
            return state.setValue(TOP, !goesOn);
        }
        return side.getAxis() != state.getValue(AXIS) ? state
            : state.setValue(side.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? RAIL_BEFORE : RAIL_AFTER, !goesOn);
    }

    private Set<BlockPos> panels(Level level, BlockPos start, Direction.Axis axis) {
        Set<BlockPos> found = new LinkedHashSet<>();
        ArrayDeque<BlockPos> open = new ArrayDeque<>();
        found.add(start);
        open.add(start);
        while (!open.isEmpty() && found.size() < MOST) {
            BlockPos panel = open.poll();
            for (Direction side : Direction.values()) {
                BlockPos next = panel.relative(side);
                if ((side.getAxis() == axis || side.getAxis().isVertical()) && level.isLoaded(next) && runsAlong(level.getBlockState(next), axis) && found.add(next)) {
                    open.add(next);
                }
            }
        }
        return found;
    }

    // ---- moving it

    /** So that another panel can be placed on it. */
    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
        return stack.is(asItem()) ? ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION : super.useItemOn(stack, state, level, pos, player, hand, hit);
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!level.isClientSide) {
            toggle(level, pos, state);
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    /** Opens or closes the whole gate that this panel belongs to. */
    void toggle(Level level, BlockPos pos, BlockState state) {
        move(level, panels(level, pos, state.getValue(AXIS)), !state.getValue(OPENS));
    }

    @Override
    protected void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos from, boolean moved) {
        if (level.isClientSide || level.hasNeighborSignal(pos) == state.getValue(POWERED)) {
            return;
        }
        Set<BlockPos> panels = panels(level, pos, state.getValue(AXIS));
        boolean powered = panels.stream().anyMatch(level::hasNeighborSignal);
        if (powered != state.getValue(POWERED)) {
            panels.forEach(panel -> level.setBlock(panel, level.getBlockState(panel).setValue(POWERED, powered), UPDATE_CLIENTS));
            move(level, panels, powered);
        }
    }

    /** Each row a bit later than the one before. It can also turn around on the way. */
    private void move(Level level, Collection<BlockPos> panels, boolean opens) {
        panels.forEach(panel -> level.setBlock(panel, level.getBlockState(panel).setValue(OPENS, opens), UPDATE_CLIENTS));
        List<BlockPos> moving = panels.stream().filter(panel -> level.getBlockState(panel).getValue(OPEN) != opens).toList();
        IntSummaryStatistics rows = moving.stream().mapToInt(BlockPos::getY).summaryStatistics();
        for (BlockPos panel : moving) {
            level.scheduleTick(panel, this, 1 + TICKS_PER_ROW * (opens ? panel.getY() - rows.getMin() : rows.getMax() - panel.getY()));
        }
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (state.getValue(OPEN) == state.getValue(OPENS)) {
            return;
        }
        boolean closes = state.getValue(OPEN);
        BlockState before = level.getBlockState(closes ? pos.above() : pos.below());
        boolean isNext = !runsAlong(before, state.getValue(AXIS)) || before.getValue(OPEN) != closes;
        // It never comes down on anybody.
        if (!isNext || closes && !state.getValue(TOP) && isInTheWay(level, row(level, pos, state.getValue(AXIS)))) {
            level.scheduleTick(pos, this, TICKS_PER_ROW);
            return;
        }
        level.setBlock(pos, state.cycle(OPEN), UPDATE_ALL);
        if (state.getValue(RAIL_BEFORE)) {
            boolean isLast = !runsAlong(level.getBlockState(closes ? pos.below() : pos.above()), state.getValue(AXIS));
            level.playSound(null, pos, isLast ? SoundEvents.IRON_DOOR_CLOSE : SoundEvents.CHAIN_STEP, SoundSource.BLOCKS, 1.0F, 0.6F);
        }
    }

    /** All panels at the same height. They wait for each other, or the bars would come down on both sides of a tail. */
    private static AABB row(Level level, BlockPos pos, Direction.Axis axis) {
        AABB row = new AABB(pos);
        for (Direction.AxisDirection way : Direction.AxisDirection.values()) {
            Direction side = Direction.fromAxisAndDirection(axis, way);
            for (BlockPos next = pos.relative(side); runsAlong(level.getBlockState(next), axis); next = next.relative(side)) {
                row = row.minmax(new AABB(next));
            }
        }
        return row;
    }

    /** Heads and tails of dinosaurs reach far out of their boxes. */
    private static boolean isInTheWay(ServerLevel level, AABB place) {
        return !level.getEntitiesOfClass(LivingEntity.class, place).isEmpty()
            || ((DinosaurTracker) level).dinomod$dinosaurs().stream().anyMatch(dinosaur -> dinosaur.touches(place));
    }

    // ---- its shape

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean alongX = state.getValue(AXIS) == Direction.Axis.X;
        if (!state.getValue(OPEN) || state.getValue(TOP)) {
            return alongX ? PANEL_X : PANEL_Z;
        }
        VoxelShape before = state.getValue(RAIL_BEFORE) ? alongX ? BEFORE_X : BEFORE_Z : Shapes.empty();
        VoxelShape after = state.getValue(RAIL_AFTER) ? alongX ? AFTER_X : AFTER_Z : Shapes.empty();
        return Shapes.or(before, after);
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Bars.letThrough(context) && !state.getValue(TOP) ? Shapes.empty() : getShape(state, level, pos, context);
    }

    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return state.getValue(OPEN) && !state.getValue(TOP);
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        Direction before = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.NEGATIVE);
        Direction turned = rotation.rotate(before);
        BlockState result = state.setValue(AXIS, turned.getAxis());
        return turned.getAxisDirection() == Direction.AxisDirection.NEGATIVE ? result : swapRails(result);
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        Direction before = Direction.fromAxisAndDirection(state.getValue(AXIS), Direction.AxisDirection.NEGATIVE);
        return mirror.mirror(before) == before ? state : swapRails(state);
    }

    private static BlockState swapRails(BlockState state) {
        return state.setValue(RAIL_BEFORE, state.getValue(RAIL_AFTER)).setValue(RAIL_AFTER, state.getValue(RAIL_BEFORE));
    }
}
