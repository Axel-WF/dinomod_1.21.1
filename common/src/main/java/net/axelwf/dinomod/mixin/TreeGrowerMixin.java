package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.world.RedwoodFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.grower.TreeGrower;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TreeGrower.class)
abstract class TreeGrowerMixin {
    /** Vanilla makes a large spruce out of 2 x 2 saplings, and 3 x 3 make a redwood. */
    @Inject(method = "growTree", at = @At("HEAD"), cancellable = true)
    private void dinomod$growGiant(ServerLevel level, ChunkGenerator generator, BlockPos pos, BlockState state, RandomSource random, CallbackInfoReturnable<Boolean> info) {
        if (state.is(Blocks.SPRUCE_SAPLING) && RedwoodFeature.growFrom(level, pos, random)) {
            info.setReturnValue(true);
        }
    }
}
