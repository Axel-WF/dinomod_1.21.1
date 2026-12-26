package net.axelwf.dinomod.zoo;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.CrossCollisionBlock;
import net.minecraft.world.level.block.state.BlockState;

/** The low wall that steel posts stand on. */
public final class ConcreteBaseBlock extends FencePartBlock {
    private static final MapCodec<ConcreteBaseBlock> CODEC = simpleCodec(ConcreteBaseBlock::new);
    private static final float HALF_WIDTH = 6.0F;

    public ConcreteBaseBlock(Properties properties) {
        super(HALF_WIDTH, HALF_WIDTH, properties);
    }

    @Override
    protected MapCodec<? extends CrossCollisionBlock> codec() {
        return CODEC;
    }

    @Override
    boolean reaches(BlockState neighbor, Direction side) {
        return neighbor.is(this);
    }
}
