package net.axelwf.dinomod.mixin.client;

import net.axelwf.dinomod.client.BallRunner;
import net.axelwf.dinomod.client.RiderLean;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Grasping;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.AbstractClientPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(HumanoidModel.class)
abstract class HumanoidModelMixin {
    @Shadow
    @Final
    public ModelPart head;

    @Shadow
    @Final
    public ModelPart hat;

    /** Vanilla never rolls a head, so it does not undo that for the next frame either. */
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("HEAD"))
    private void dinomod$resetRoll(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, CallbackInfo info) {
        if (entity instanceof AbstractClientPlayer) {
            head.zRot = 0.0F;
        }
        if (entity.getVehicle() instanceof DinosaurEntity dinosaur && (dinosaur.grasping().holdsUpright(entity) || dinosaur.grasping().holdsInJaws(entity) || dinosaur.stations().isInBed(entity))) {
            // Nobody sits in a trunk or in a bed, or swims in a mouth.
            HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
            model.riding = false;
            model.swimAmount = dinosaur.grasping().holdsInJaws(entity) ? 0.0F : model.swimAmount;
        }
        if (BallRunner.isStanding(entity)) {
            ((HumanoidModel<?>) (Object) this).riding = false;
        }
    }

    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void dinomod$keepLooking(LivingEntity entity, float limbSwing, float limbSwingAmount, float age, float headYaw, float headPitch, CallbackInfo info) {
        if (Grasping.isInJaws(entity)) {
            dinomod$struggle(entity.isAlive() ? age : 0.0F);
        }
        BallRunner.run((HumanoidModel<?>) (Object) this, entity, age);
        if (entity instanceof AbstractClientPlayer) {
            RiderLean.straighten(entity, head);
            hat.copyFrom(head);
        }
    }

    /** Hangs out of the jaws on both sides, and kicks as long as he can. */
    @Unique
    private void dinomod$struggle(float age) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        float kick = age == 0.0F ? 0.0F : Mth.sin(age * 0.7F);
        float beat = age == 0.0F ? 0.0F : Mth.cos(age * 0.9F);
        head.setRotation(0.35F, 0.2F * kick, 0.0F);
        model.rightArm.setRotation(-2.7F + 0.35F * beat, 0.0F, 0.25F);
        model.leftArm.setRotation(-2.7F - 0.35F * beat, 0.0F, -0.25F);
        model.rightLeg.setRotation(0.45F * kick, 0.0F, 0.08F);
        model.leftLeg.setRotation(-0.45F * kick, 0.0F, -0.08F);
        hat.copyFrom(head);
    }
}
