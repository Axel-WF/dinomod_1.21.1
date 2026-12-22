package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
abstract class MobMixin {
    @Shadow
    protected abstract AABB getAttackBoundingBox();

    /** Mobs can bite any part of a dinosaur, not just the small box between its legs. */
    @Inject(method = "isWithinMeleeAttackRange", at = @At("HEAD"), cancellable = true)
    private void dinomod$reachDinosaur(LivingEntity target, CallbackInfoReturnable<Boolean> info) {
        if (target instanceof DinosaurEntity dinosaur) {
            info.setReturnValue(dinosaur.touches(getAttackBoundingBox()));
        }
    }
}
