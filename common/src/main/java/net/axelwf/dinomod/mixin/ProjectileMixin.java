package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
abstract class ProjectileMixin {
    @Shadow
    protected abstract ProjectileDeflection hitTargetOrDeflectSelf(HitResult result);

    /** Lands the projectile on the dinosaur itself, so potion arrows, fire and knockback apply. */
    @Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), cancellable = true)
    private void dinomod$hitDinosaur(HitResult result, CallbackInfoReturnable<ProjectileDeflection> info) {
        if (result instanceof EntityHitResult hit && hit.getEntity() instanceof DinosaurPart part) {
            info.setReturnValue(part.dinosaur().strike(part,
                () -> hitTargetOrDeflectSelf(new EntityHitResult(part.dinosaur(), hit.getLocation()))));
        }
    }
}
