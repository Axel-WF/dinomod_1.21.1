package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Entity.class)
abstract class EntityMixin {
    /** The only method that every way out of a level goes through, and nobody can override it. */
    @Inject(method = "setRemoved", at = @At("TAIL"))
    private void dinomod$forget(Entity.RemovalReason reason, CallbackInfo info) {
        if ((Object) this instanceof DinosaurEntity dinosaur) {
            ((DinosaurTracker) dinosaur.level()).dinomod$forget();
        }
    }
}
