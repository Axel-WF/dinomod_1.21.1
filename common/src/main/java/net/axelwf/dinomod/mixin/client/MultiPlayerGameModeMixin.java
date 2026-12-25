package net.axelwf.dinomod.mixin.client;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    /** Vanilla shows whoever rides something the inventory of that. Guests may not look into it, so they would get none at all. */
    @Inject(method = "isServerControlledInventory", at = @At("HEAD"), cancellable = true)
    private void dinomod$keepOwnInventory(CallbackInfoReturnable<Boolean> info) {
        if (minecraft.player != null && minecraft.player.getVehicle() instanceof DinosaurEntity dinosaur && !dinosaur.isOwnedBy(minecraft.player)) {
            info.setReturnValue(false);
        }
    }
}
