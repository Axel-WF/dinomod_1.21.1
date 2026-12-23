package net.axelwf.dinomod.mixin.client;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(Camera.class)
abstract class CameraMixin {
    @Shadow
    private Entity entity;

    /** From vanilla's distance, a rider in third person would see nothing but the dinosaur's back. */
    @ModifyVariable(method = "getMaxZoom", at = @At("HEAD"), argsOnly = true)
    private float dinomod$stepBack(float distance) {
        return entity.getVehicle() instanceof DinosaurEntity dinosaur
            ? Math.max(distance, dinosaur.riding().mount().cameraDistance() * dinosaur.getScale()) : distance;
    }
}
