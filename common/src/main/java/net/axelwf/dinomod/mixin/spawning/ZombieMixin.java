package net.axelwf.dinomod.mixin.spawning;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.axelwf.dinomod.spawning.ReplacedAnimals;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Zombie.class)
abstract class ZombieMixin {
    /** The chicken that a small one brings along to ride on. Without it, it walks. */
    @WrapOperation(method = "finalizeSpawn", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;create(Lnet/minecraft/world/level/Level;)Lnet/minecraft/world/entity/Entity;"))
    private @Nullable Entity dinomod$bringMount(EntityType<?> type, Level level, Operation<Entity> create) {
        return ReplacedAnimals.contains(type, level) ? null : create.call(type, level);
    }
}
