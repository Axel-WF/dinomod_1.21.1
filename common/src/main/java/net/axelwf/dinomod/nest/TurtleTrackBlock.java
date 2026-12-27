package net.axelwf.dinomod.nest;

import com.mojang.serialization.MapCodec;
import java.util.Locale;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.EnumProperty;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** What a turtle leaves behind on a beach, three blocks wide. Nobody can touch it, whatever is put there takes its place, and {@link BeachNights} blows it away. */
public final class TurtleTrackBlock extends Block {
    /** Where she went, in steps of 45 degrees clockwise from north. */
    public static final int WAYS = 8;
    static final EnumProperty<Part> PART = EnumProperty.create("part", Part.class);
    static final IntegerProperty WAY = IntegerProperty.create("way", 0, WAYS - 1);
    /** Whether the wind has already blown half of it away. */
    static final BooleanProperty OLD = BooleanProperty.create("old");
    private static final MapCodec<TurtleTrackBlock> CODEC = simpleCodec(TurtleTrackBlock::new);

    public TurtleTrackBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(PART, Part.MIDDLE).setValue(WAY, 0).setValue(OLD, false));
    }

    /** The next block in this direction, at the same height. */
    static BlockPos step(BlockPos from, int way) {
        return from.offset(alongX(way), 0, alongZ(way));
    }

    static int alongX(int way) {
        int turn = Math.floorMod(way, WAYS);
        return turn % 4 == 0 ? 0 : turn < 4 ? 1 : -1;
    }

    static int alongZ(int way) {
        return alongX(way - 2);
    }

    @Override
    protected MapCodec<TurtleTrackBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(PART, WAY, OLD);
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected boolean canSurvive(BlockState state, LevelReader level, BlockPos pos) {
        return level.getBlockState(pos.below()).is(ModTags.TURTLES_NEST_IN);
    }

    @Override
    protected BlockState updateShape(BlockState state, Direction side, BlockState neighbor, LevelAccessor level, BlockPos pos, BlockPos neighborPos) {
        return state.canSurvive(level, pos) ? state : Blocks.AIR.defaultBlockState();
    }

    /** Seen the way she went. */
    enum Part implements StringRepresentable {
        LEFT(-2),
        MIDDLE(0),
        RIGHT(2);

        private final int turn;

        Part(int turn) {
            this.turn = turn;
        }

        /** Where this part is when the middle is there. */
        BlockPos beside(BlockPos middle, int way) {
            return this == MIDDLE ? middle : step(middle, way + turn);
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
