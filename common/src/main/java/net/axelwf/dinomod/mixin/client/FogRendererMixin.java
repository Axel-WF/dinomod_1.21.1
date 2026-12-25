package net.axelwf.dinomod.mixin.client;

import net.axelwf.dinomod.client.MistyValleyFog;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.FogRenderer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(FogRenderer.class)
abstract class FogRendererMixin {
    @Inject(method = "setupFog", at = @At("TAIL"))
    private static void dinomod$thickenFog(Camera camera, FogRenderer.FogMode mode, float farPlane, boolean thick, float partialTick, CallbackInfo info) {
        MistyValleyFog.apply(camera);
    }
}
