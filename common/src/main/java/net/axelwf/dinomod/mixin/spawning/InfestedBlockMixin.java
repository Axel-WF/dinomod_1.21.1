package net.axelwf.dinomod.mixin.spawning;

import net.axelwf.dinomod.spawning.VanillaMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.InfestedBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(InfestedBlock.class)
abstract class InfestedBlockMixin {
    /** Silverfish in stone. */
    @Inject(method = "spawnInfestation", at = @At("HEAD"), cancellable = true)
    private void dinomod$breakOut(ServerLevel level, BlockPos pos, CallbackInfo info) {
        if (!VanillaMobs.mayAppear(level)) {
            info.cancel();
        }
    }
}
