package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(LivingEntity.class)
abstract class LivingEntityMixin {
    /** The bed on a saddle is no block, so vanilla would wake everybody in it. */
    @Inject(method = "checkBedExists", at = @At("HEAD"), cancellable = true)
    private void dinomod$sleepOnSaddle(CallbackInfoReturnable<Boolean> info) {
        LivingEntity sleeper = (LivingEntity) (Object) this;
        if (sleeper.getVehicle() instanceof DinosaurEntity dinosaur && dinosaur.stations().isInBed(sleeper)) {
            info.setReturnValue(true);
        }
    }
}
