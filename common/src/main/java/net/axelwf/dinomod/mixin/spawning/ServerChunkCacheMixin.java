package net.axelwf.dinomod.mixin.spawning;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.axelwf.dinomod.spawning.VanillaMobs;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ServerChunkCache.class)
abstract class ServerChunkCacheMixin {
    @Shadow
    @Final
    ServerLevel level;

    /** Everything that spawns over time: animals, monsters, fish, phantoms, patrols, village cats, sieges and the wandering trader. */
    @ModifyExpressionValue(method = "tickChunks", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/GameRules;getBoolean(Lnet/minecraft/world/level/GameRules$Key;)Z"))
    private boolean dinomod$spawnOverTime(boolean allowed) {
        return allowed && VanillaMobs.mayAppear(level);
    }
}
