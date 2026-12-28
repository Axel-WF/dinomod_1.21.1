package net.axelwf.dinomod.mixin.client;

import net.axelwf.dinomod.client.compendium.Viewfinder;
import net.axelwf.dinomod.registry.ModEffects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.AbstractClientPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractClientPlayer.class)
abstract class AbstractClientPlayerMixin {
    /** Vanilla zooms in the slower a player is. Whoever is held down needs to see what is biting them. */
    @Inject(method = "getFieldOfViewModifier", at = @At("HEAD"), cancellable = true)
    private void dinomod$keepView(CallbackInfoReturnable<Float> info) {
        if (ModEffects.isHeld((AbstractClientPlayer) (Object) this)) {
            info.setReturnValue(1.0F);
        }
    }

    /** Not a step of vanilla's, because walking and running do not count while one looks through a camera. */
    @Inject(method = "getFieldOfViewModifier", at = @At("HEAD"), cancellable = true)
    private void dinomod$zoom(CallbackInfoReturnable<Float> info) {
        if ((Object) this == Minecraft.getInstance().player && Viewfinder.isActive()) {
            info.setReturnValue(Viewfinder.fieldOfView());
        }
    }
}
