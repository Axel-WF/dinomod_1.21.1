package net.axelwf.dinomod.mixin.client;

import net.axelwf.dinomod.client.renderer.MetalSkullRenderer;
import net.axelwf.dinomod.client.renderer.SkeletonStandRenderer;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlockEntityRenderDispatcher.class)
abstract class BlockEntityRenderDispatcherMixin {
    /** The game calls this once in every frame, before it draws any block entity. */
    @Inject(method = "prepare", at = @At("HEAD"))
    private void dinomod$startFrame(Level level, Camera camera, HitResult target, CallbackInfo info) {
        SkeletonStandRenderer.startFrame();
        MetalSkullRenderer.startFrame();
    }
}
