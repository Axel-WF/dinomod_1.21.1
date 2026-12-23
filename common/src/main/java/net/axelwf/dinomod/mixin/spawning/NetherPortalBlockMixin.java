package net.axelwf.dinomod.mixin.spawning;

import net.axelwf.dinomod.spawning.VanillaMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.NetherPortalBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(NetherPortalBlock.class)
abstract class NetherPortalBlockMixin {
    /** Zombified piglins that step out of a portal. That is all it does in a random tick. */
    @Inject(method = "randomTick", at = @At("HEAD"), cancellable = true)
    private void dinomod$letPiglinThrough(BlockState state, ServerLevel level, BlockPos pos, RandomSource random, CallbackInfo info) {
        if (!VanillaMobs.mayAppear(level)) {
            info.cancel();
        }
    }
}
