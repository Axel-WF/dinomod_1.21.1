package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.entity.projectile.ProjectileDeflection;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Projectile.class)
abstract class ProjectileMixin {
    @Shadow
    public abstract @Nullable Entity getOwner();

    @Shadow
    protected abstract ProjectileDeflection hitTargetOrDeflectSelf(HitResult result);

    /** Riders cannot shoot their own mount, even though its head is far enough away for vanilla to allow it. */
    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void dinomod$flyPastMount(Entity target, CallbackInfoReturnable<Boolean> info) {
        if (target instanceof DinosaurPart && getOwner() != null && getOwner().isPassengerOfSameVehicle(target)) {
            info.setReturnValue(false);
        }
    }

    /** Lands the projectile on the dinosaur itself, so potion arrows, fire and knockback apply. Vanilla handles what bounces off. */
    @Inject(method = "hitTargetOrDeflectSelf", at = @At("HEAD"), cancellable = true)
    private void dinomod$hitDinosaur(HitResult result, CallbackInfoReturnable<ProjectileDeflection> info) {
        if (result instanceof EntityHitResult hit && hit.getEntity() instanceof DinosaurPart part && !part.deflects((Projectile) (Object) this)) {
            info.setReturnValue(part.dinosaur().strike(part,
                () -> hitTargetOrDeflectSelf(new EntityHitResult(part.dinosaur(), hit.getLocation()))));
        }
    }
}
