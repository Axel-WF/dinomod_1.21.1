package net.axelwf.dinomod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Grasping;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(EntityRenderDispatcher.class)
abstract class EntityRenderDispatcherMixin {
    /** What is in somebody's jaws is drawn together with them. */
    @Inject(method = "shouldRender", at = @At("HEAD"), cancellable = true)
    private void dinomod$leaveToJaws(Entity entity, Frustum frustum, double x, double y, double z, CallbackInfoReturnable<Boolean> info) {
        if (Grasping.isInJaws(entity)) {
            info.setReturnValue(false);
        }
    }

    /** Shows the parts with F3+B, coloured by how much damage they take. */
    @Inject(method = "renderHitbox", at = @At("TAIL"))
    private static void dinomod$renderParts(PoseStack pose, VertexConsumer lines, Entity entity, float partialTick, float red, float green, float blue, CallbackInfo info) {
        if (!(entity instanceof DinosaurEntity dinosaur)) {
            return;
        }
        for (DinosaurPart part : dinosaur.parts()) {
            int color = switch (part.region()) {
                case HEAD -> 0xFF3030;
                case BODY -> 0x30FF30;
                case LEG -> 0xFFD030;
                case TAIL -> 0x30A0FF;
                case WING -> 0xC050FF;
                case HORN -> 0xF0F0F0;
                case FRILL, PLATE, SHELL, CARAPACE -> 0xFF8020;
            };
            LevelRenderer.renderLineBox(pose, lines, part.getBoundingBox().move(entity.position().reverse()),
                (color >> 16 & 0xFF) / 255.0F, (color >> 8 & 0xFF) / 255.0F, (color & 0xFF) / 255.0F, 1.0F);
        }
    }
}
