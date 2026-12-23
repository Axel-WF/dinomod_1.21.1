package net.axelwf.dinomod.mixin.spawning;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import java.util.Optional;
import net.axelwf.dinomod.spawning.VanillaMobs;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.BaseSpawner;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BaseSpawner.class)
abstract class BaseSpawnerMixin {
    /** A spawner that may not spawn its creature acts as if it was empty, so nothing is created only to be thrown away. */
    @ModifyExpressionValue(method = "serverTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/EntityType;by(Lnet/minecraft/nbt/CompoundTag;)Ljava/util/Optional;"))
    private Optional<EntityType<?>> dinomod$chooseCreature(Optional<EntityType<?>> type, ServerLevel level, BlockPos pos) {
        return type.filter(chosen -> VanillaMobs.mayAppear(level, chosen));
    }
}
