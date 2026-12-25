package net.axelwf.dinomod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axelwf.dinomod.client.RiderLean;
import net.axelwf.dinomod.entity.Grasping;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.client.renderer.entity.player.PlayerRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(PlayerRenderer.class)
abstract class PlayerRendererMixin {
    @Inject(method = "setupRotations(Lnet/minecraft/client/player/AbstractClientPlayer;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("HEAD"), cancellable = true)
    private void dinomod$leanWithSaddle(AbstractClientPlayer player, PoseStack stack, float bob, float bodyYaw, float partialTick, float scale, CallbackInfo info) {
        if (Grasping.isInJaws(player)) {
            // He is already turned the way he lies there, see LivingEntityRendererMixin.
            info.cancel();
            return;
        }
        RiderLean.apply(player, stack, bodyYaw, partialTick, scale);
    }
}
