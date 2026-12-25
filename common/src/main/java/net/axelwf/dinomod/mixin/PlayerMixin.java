package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Grasping;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.registry.ModEffects;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Passes hits and clicks on a part to its dinosaur, so enchantments, durability and items treat it as a normal mob. Also puts held down players on the ground, and keeps riders in the saddle while they fly. */
@Mixin(Player.class)
abstract class PlayerMixin {
    @Shadow
    public abstract void attack(Entity target);

    @Shadow
    public abstract InteractionResult interactOn(Entity target, InteractionHand hand);

    /** Whoever is held down by a dinosaur lies on the ground, and in its mouth he lies as well. Both sides know, so it does not flicker. */
    @Inject(method = "updatePlayerPose", at = @At("HEAD"), cancellable = true)
    private void dinomod$lieDown(CallbackInfo info) {
        Player player = (Player) (Object) this;
        if (player.hasEffect(ModEffects.pinned()) || Grasping.isInJaws(player)) {
            player.setPose(Pose.SWIMMING);
            info.cancel();
        }
    }

    /** Sneaking in the air would be a long way down, and nobody just gets out of a trunk. */
    @Inject(method = "wantsToStopRiding", at = @At("HEAD"), cancellable = true)
    private void dinomod$holdOn(CallbackInfoReturnable<Boolean> info) {
        if (((Player) (Object) this).getVehicle() instanceof DinosaurEntity dinosaur
            && (dinosaur.isAirborne() || dinosaur.grasping().holds((Player) (Object) this))) {
            info.setReturnValue(false);
        }
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void dinomod$attackDinosaur(Entity target, CallbackInfo info) {
        if (target instanceof DinosaurPart part) {
            info.cancel();
            part.dinosaur().strike(part, () -> {
                attack(part.dinosaur());
                return null;
            });
        }
    }

    @Inject(method = "interactOn", at = @At("HEAD"), cancellable = true)
    private void dinomod$interactWithDinosaur(Entity target, InteractionHand hand, CallbackInfoReturnable<InteractionResult> info) {
        if (target instanceof DinosaurPart part) {
            info.setReturnValue(interactOn(part.dinosaur(), hand));
        }
    }
}
