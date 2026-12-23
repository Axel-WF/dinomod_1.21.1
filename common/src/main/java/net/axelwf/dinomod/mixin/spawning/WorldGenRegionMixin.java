package net.axelwf.dinomod.mixin.spawning;

import net.axelwf.dinomod.spawning.VanillaMobs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.WorldGenRegion;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(WorldGenRegion.class)
abstract class WorldGenRegionMixin {
    @Shadow
    @Final
    private ServerLevel level;

    /** Whoever lives in a structure: villagers, golems, witches, guardians and so on. */
    @Inject(method = "addFreshEntity", at = @At("HEAD"), cancellable = true)
    private void dinomod$addInhabitant(Entity entity, CallbackInfoReturnable<Boolean> info) {
        if (!VanillaMobs.mayAppear(level, entity)) {
            info.setReturnValue(false);
        }
    }
}
