package net.axelwf.dinomod.mixin.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.axelwf.dinomod.client.compendium.Viewfinder;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Grasping;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.util.Mth;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GameRenderer.class)
abstract class GameRendererMixin {
    /** In degrees. */
    @Unique
    private static final float DINOMOD$SWAY = 9.0F;

    @Shadow
    @Final
    Minecraft minecraft;

    /** Now the world is there, also with shaders of other mods, and nothing else. */
    @Inject(method = "renderLevel", at = @At("TAIL"))
    private void dinomod$takePicture(DeltaTracker delta, CallbackInfo info) {
        Viewfinder.develop();
    }

    /** Whoever is rolled over in somebody's jaws sees the world sway a little, and never turn around. The setting for the tilt when hurt goes for this as well. */
    @Inject(method = "bobHurt", at = @At("HEAD"))
    private void dinomod$sway(PoseStack pose, float partialTick, CallbackInfo info) {
        if (minecraft.getCameraEntity() != null && Grasping.isInJaws(minecraft.getCameraEntity()) && minecraft.getCameraEntity().getVehicle() instanceof DinosaurEntity dinosaur) {
            float turned = dinosaur.drowning().turned(partialTick);
            pose.mulPose(Axis.ZP.rotationDegrees(Mth.sin(turned * Mth.TWO_PI) * DINOMOD$SWAY * minecraft.options.damageTiltStrength().get().floatValue()));
        }
    }
}
