package net.axelwf.dinomod.mixin.spawning;

import java.util.Optional;
import net.axelwf.dinomod.spawning.VanillaMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.SpawnUtil;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(SpawnUtil.class)
abstract class SpawnUtilMixin {
    /** Wardens called by shriekers, and iron golems called by villagers. */
    @Inject(method = "trySpawnMob", at = @At("HEAD"), cancellable = true)
    private static <T extends Mob> void dinomod$answerCall(EntityType<T> type, MobSpawnType reason, ServerLevel level, BlockPos pos, int attempts, int range, int height,
                                                           SpawnUtil.Strategy strategy, CallbackInfoReturnable<Optional<T>> info) {
        if (!VanillaMobs.mayAppear(level)) {
            info.setReturnValue(Optional.empty());
        }
    }
}
