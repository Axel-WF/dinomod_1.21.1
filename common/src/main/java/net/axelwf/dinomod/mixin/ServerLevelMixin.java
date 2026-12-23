package net.axelwf.dinomod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.spawning.VanillaMobs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerLevel.class)
abstract class ServerLevelMixin {
    /** Resolves the part a client says it clicked. */
    @Inject(method = "getEntityOrPart", at = @At("RETURN"), cancellable = true)
    private void dinomod$findPart(int id, CallbackInfoReturnable<Entity> info) {
        if (info.getReturnValue() != null) {
            return;
        }
        for (DinosaurEntity dinosaur : ((DinosaurTracker) this).dinomod$dinosaurs()) {
            int index = id - dinosaur.getId() - 1;
            if (index >= 0 && index < dinosaur.parts().size()) {
                DinosaurPart part = dinosaur.parts().get(index);
                info.setReturnValue(part);
                return;
            }
        }
    }

    /** Skeleton horses that wait where lightning strikes. */
    @ModifyExpressionValue(method = "tickChunk", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean dinomod$setTrap(boolean allowed) {
        return allowed && VanillaMobs.mayAppear((ServerLevel) (Object) this);
    }
}
