package net.axelwf.dinomod.block;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.PathComputationType;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/** Holds everybody who steps in. They sink slowly, and get out just as slowly. */
public class TarBlock extends Block {
    public static final MapCodec<TarBlock> CODEC = simpleCodec(TarBlock::new);
    private static final Vec3 STICKINESS = new Vec3(0.22, 0.12, 0.22);
    private static final int CHOKING_INTERVAL = 20;

    public TarBlock(Properties properties) {
        super(properties);
    }

    @Override
    protected MapCodec<TarBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return Shapes.empty();
    }

    @Override
    protected void entityInside(BlockState state, Level level, BlockPos pos, Entity entity) {
        entity.makeStuckInBlock(state, STICKINESS);
        if (!level.isClientSide && entity instanceof LivingEntity && entity.tickCount % CHOKING_INTERVAL == 0 && BlockPos.containing(entity.getEyePosition()).equals(pos)) {
            entity.hurt(level.damageSources().inWall(), 1.0F);
        }
    }

    /** Nobody walks into it on purpose. */
    @Override
    protected boolean isPathfindable(BlockState state, PathComputationType type) {
        return false;
    }
}
