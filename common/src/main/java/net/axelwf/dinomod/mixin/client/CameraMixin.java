package net.axelwf.dinomod.mixin.client;

import net.axelwf.dinomod.client.CameraShake;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    private Entity entity;

    @Shadow
    private float xRot;

    @Shadow
    private float yRot;

    @Shadow
    protected abstract void setRotation(float yaw, float pitch);

    @Inject(method = "setup", at = @At("TAIL"))
    private void dinomod$shake(BlockGetter level, Entity entity, boolean detached, boolean mirrored, float partialTick, CallbackInfo info) {
        float pitch = CameraShake.pitch(partialTick);
        if (pitch != 0.0F) {
            setRotation(yRot, xRot + pitch);
        }
    }

    /** From vanilla's distance, a rider in third person would see nothing but the dinosaur's back. */
    @ModifyVariable(method = "getMaxZoom", at = @At("HEAD"), argsOnly = true)
    private float dinomod$stepBack(float distance) {
        return entity.getVehicle() instanceof DinosaurEntity dinosaur
            ? Math.max(distance, dinosaur.riding().mount().cameraDistance() * dinosaur.getScale()) : distance;
    }
}
