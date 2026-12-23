package net.axelwf.dinomod.mixin.spawning;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.axelwf.dinomod.spawning.VanillaMobs;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.ThrowableItemProjectile;
import net.minecraft.world.entity.projectile.ThrownEnderpearl;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ThrownEnderpearl.class)
abstract class ThrownEnderpearlMixin extends ThrowableItemProjectile {
    private ThrownEnderpearlMixin(EntityType<? extends ThrowableItemProjectile> type, Level level) {
        super(type, level);
    }

    /** Endermites. */
    @ModifyExpressionValue(method = "onHit", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean dinomod$leaveEndermite(boolean allowed) {
        return allowed && VanillaMobs.mayAppear((ServerLevel) level());
    }
}
