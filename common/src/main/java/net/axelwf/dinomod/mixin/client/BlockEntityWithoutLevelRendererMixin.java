package net.axelwf.dinomod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axelwf.dinomod.client.renderer.MetalSkullRenderer;
import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.zoo.MetalSkull;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla asks this for every item that has no model of its own. Fabric and NeoForge each have another way to add one, but both still come here. */
@Mixin(BlockEntityWithoutLevelRenderer.class)
abstract class BlockEntityWithoutLevelRendererMixin {
    @Inject(method = "renderByItem", at = @At("HEAD"), cancellable = true)
    private void dinomod$renderSkull(ItemStack stack, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay, CallbackInfo info) {
        if (stack.is(ModItems.METAL_SKULL.get())) {
            MetalSkullRenderer.renderItem(MetalSkull.from(stack), context, pose, buffers, light, overlay);
            info.cancel();
        }
    }
}
