package net.axelwf.dinomod.zoo;

import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.EmptyBlockGetter;
import net.minecraft.world.level.block.TransparentBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * The water behind it has no surface towards it, so one looks right in.
 * <p>
 * The renderer of water, the one of vanilla and the one of Embeddium, leaves out a side when the block beside it
 * {@link net.minecraft.world.level.block.state.BlockBehaviour.BlockStateBase#canOcclude can occlude} and its shape covers that side.
 * It asks for the shape in the world. Blocks, light and dark corners ask for what was noted once without a world, where this
 * glass covers nothing, so everything else is seen through it. It therefore must not be {@code noOcclusion}.
 */
public class AquariumGlassBlock extends TransparentBlock {
    public AquariumGlassBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected VoxelShape getOcclusionShape(BlockState state, BlockGetter level, BlockPos pos) {
        return level == EmptyBlockGetter.INSTANCE ? Shapes.empty() : Shapes.block();
    }
}
