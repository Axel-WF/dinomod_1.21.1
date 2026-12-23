package net.axelwf.dinomod.mixin.spawning;

import net.axelwf.dinomod.spawning.VanillaMobs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(TrialSpawner.class)
abstract class TrialSpawnerMixin {
    /** Trial spawners stay asleep, like on peaceful. */
    @Inject(method = "canSpawnInLevel", at = @At("HEAD"), cancellable = true)
    private void dinomod$startTrial(Level level, CallbackInfoReturnable<Boolean> info) {
        if (level instanceof ServerLevel server && !VanillaMobs.mayAppear(server)) {
            info.setReturnValue(false);
        }
    }
}
