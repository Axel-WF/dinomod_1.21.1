package net.axelwf.dinomod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axelwf.dinomod.entity.Grasping;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntityRenderer.class)
abstract class LivingEntityRendererMixin {
    /** Prey in somebody's jaws is already turned the way it lies there. */
    @Inject(method = "setupRotations(Lnet/minecraft/world/entity/LivingEntity;Lcom/mojang/blaze3d/vertex/PoseStack;FFFF)V", at = @At("HEAD"), cancellable = true)
    private void dinomod$lieInJaws(LivingEntity entity, PoseStack stack, float bob, float bodyYaw, float partialTick, float scale, CallbackInfo info) {
        if (Grasping.isInJaws(entity)) {
            info.cancel();
        }
    }
}
