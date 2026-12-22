package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ThrownPotion;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(ThrownPotion.class)
abstract class ThrownPotionMixin {
    /** Splashes weaken with distance from the dinosaur's body instead of from its feet. */
    @Redirect(method = {"applySplash", "applyWater"},
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/projectile/ThrownPotion;distanceToSqr(Lnet/minecraft/world/entity/Entity;)D"))
    private double dinomod$distanceToBody(ThrownPotion potion, Entity target) {
        return target instanceof DinosaurEntity dinosaur
            ? potion.distanceToSqr(dinosaur.closestPoint(potion.position()))
            : potion.distanceToSqr(target);
    }
}
