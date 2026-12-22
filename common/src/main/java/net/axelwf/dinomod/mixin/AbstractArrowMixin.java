package net.axelwf.dinomod.mixin;

import it.unimi.dsi.fastutil.ints.IntOpenHashSet;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.AbstractArrow;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractArrow.class)
abstract class AbstractArrowMixin {
    @Shadow
    private @Nullable IntOpenHashSet piercingIgnoreEntityIds;

    /** A piercing arrow hits a dinosaur once, not once per part. */
    @Inject(method = "canHitEntity", at = @At("HEAD"), cancellable = true)
    private void dinomod$pierceOnce(Entity target, CallbackInfoReturnable<Boolean> info) {
        if (piercingIgnoreEntityIds != null && target instanceof DinosaurPart part && piercingIgnoreEntityIds.contains(part.dinosaur().getId())) {
            info.setReturnValue(false);
        }
    }
}
