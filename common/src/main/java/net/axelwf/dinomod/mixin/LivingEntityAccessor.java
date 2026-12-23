package net.axelwf.dinomod.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(LivingEntity.class)
public interface LivingEntityAccessor {
    /** Whether it wants to jump. For players, whether they hold the jump key. */
    @Accessor("jumping")
    boolean dinomod$isJumping();
}
