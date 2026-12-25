package net.axelwf.dinomod.mixin.spawning;

import com.llamalad7.mixinextras.injector.ModifyReceiver;
import net.axelwf.dinomod.spawning.Replacements;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Zombie.class)
abstract class ZombieMixin {
    /** The chicken that a small one brings along to ride on. */
    @ModifyReceiver(method = "finalizeSpawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;create(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/entity/Entity;"))
    private EntityType<?> dinomod$bringMount(EntityType<?> type, Level level) {
        return Replacements.insteadOf(type, level);
    }
}
