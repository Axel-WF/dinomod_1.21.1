package net.axelwf.dinomod.mixin.client;

import net.axelwf.dinomod.registry.ModEffects;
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
        if (((AbstractClientPlayer) (Object) this).hasEffect(ModEffects.pinned())) {
            info.setReturnValue(1.0F);
        }
    }
}
