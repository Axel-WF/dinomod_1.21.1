package net.axelwf.dinomod.zoo;

import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.PipeBlock;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The water behind it has no surface towards it, so one looks right in.
 * <p>
 * The renderer of water, the one of vanilla and the one of Embeddium, leaves out a side when the block beside it
 * {@link net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase#canOcclude can occlude} and its shape covers that side.
 * It asks for the shape in the world. Blocks, light and dark corners ask for what was noted once without a world, where this
 * glass covers nothing, so everything else is seen through it. It therefore must not be {@code noOcclusion}.
 * <p>
 * It knows on which sides there is more of it, so that the frame runs only around the whole pane, however big it is.
 */
public class AquariumGlassBlock extends TransparentBlock {
    private static final Map<Direction, BooleanProperty> JOINED = PipeBlock.PROPERTY_BY_DIRECTION;

    public AquariumGlassBlock(Properties properties) {
        super(properties);
        BlockState alone = stateDefinition.any();
        for (BooleanProperty joined : JOINED.values()) {
            alone = alone.setValue(joined, false);
        }
        registerDefaultState(alone);
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        JOINED.values().forEach(builder::add);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        BlockState state = defaultBlockState();
        for (Direction side : Direction.values()) {
            state = state.setValue(JOINED.get(side), context.getLevel().getBlockState(context.getClickedPos().relative(side)).is(this));
        }
        return state;
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.setValue(JOINED.get(side), neighbor.is(this));
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        BlockState turned = state;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            turned = turned.setValue(JOINED.get(rotation.rotate(side)), state.getValue(JOINED.get(side)));
        }
        return turned;
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        BlockState mirrored = state;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            mirrored = mirrored.setValue(JOINED.get(mirror.mirror(side)), state.getValue(JOINED.get(side)));
        }
        return mirrored;
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return level == EmptyBlockGetter.INSTANCE ? Shapes.empty() : Shapes.block();
    }
}
