package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.AreaEffectCloud;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** Lingering clouds measure to the dinosaur's body instead of to its centre. */
@Mixin(AreaEffectCloud.class)
abstract class AreaEffectCloudMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getX()D"))
    private double dinomod$bodyX(LivingEntity target) {
        return target instanceof DinosaurEntity dinosaur ? dinosaur.closestPoint(((AreaEffectCloud) (Object) this).position()).x : target.getX();
    }

    @Redirect(method = "tick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getZ()D"))
    private double dinomod$bodyZ(LivingEntity target) {
        return target instanceof DinosaurEntity dinosaur ? dinosaur.closestPoint(((AreaEffectCloud) (Object) this).position()).z : target.getZ();
    }
}
