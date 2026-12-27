package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.entity.Levels;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.animal.Animal;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Animal.class)
abstract class AnimalMixin {
    /** So that nobody trains his dinosaurs with animals he has bred himself, see {@link Levels}. */
    @Inject(method = "finalizeSpawnChildFromBreeding", at = @At("HEAD"))
    private void dinomod$rememberBreeding(ServerLevel level, Animal mate, AgeableMob child, CallbackInfo info) {
        if (child != null) {
            child.addTag(Levels.BRED);
        }
    }
}
