package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(LeavesBlock.class)
abstract class LeavesBlockMixin extends Block {
    private LeavesBlockMixin(Properties properties) {
        super(properties);
    }

    /** Treetops start at the height of a dinosaur's chest, so it could not take a step in a forest. */
    @Override
    protected VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean givesWay = context instanceof EntityCollisionContext who && who.getEntity() instanceof DinosaurEntity dinosaur && dinosaur.trees().brushesAside(state);
        return givesWay ? Shapes.empty() : super.getCollisionShape(state, level, pos, context);
    }
}
