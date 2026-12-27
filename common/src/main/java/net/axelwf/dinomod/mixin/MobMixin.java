package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Levels;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.SpawnGroupData;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(Mob.class)
abstract class MobMixin {
    @Shadow
    protected abstract AABB getAttackBoundingBox();

    /** So that nobody trains his dinosaurs in front of a spawner, see {@link Levels}. */
    @Inject(method = "finalizeSpawn", at = @At("HEAD"))
    private void dinomod$rememberSpawner(ServerLevelAccessor level, DifficultyInstance difficulty, MobSpawnType type, SpawnGroupData group, CallbackInfoReturnable<SpawnGroupData> info) {
        if (type == MobSpawnType.SPAWNER || type == MobSpawnType.TRIAL_SPAWNER) {
            ((Mob) (Object) this).addTag(Levels.FROM_SPAWNER);
        }
    }

    /** Mobs can bite any part of a dinosaur, not just the small box between its legs. */
    @Inject(method = "isWithinMeleeAttackRange", at = @At("HEAD"), cancellable = true)
    private void dinomod$reachDinosaur(LivingEntity target, CallbackInfoReturnable<Boolean> info) {
        if (target instanceof DinosaurEntity dinosaur) {
            info.setReturnValue(dinosaur.touches(getAttackBoundingBox()));
        }
    }
}
