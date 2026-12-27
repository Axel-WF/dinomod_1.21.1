package net.axelwf.dinomod.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.axelwf.dinomod.nest.TurtleNestBlock;
import net.axelwf.dinomod.nest.TurtleNestBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BrushItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(BrushItem.class)
abstract class BrushItemMixin {
    /** Vanilla only brushes its own suspicious blocks. */
    @ModifyExpressionValue(method = "onUseTick", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getBlockEntity(Lnet/minecraft/core/BlockPos;)Lnet/minecraft/world/level/block/entity/BlockEntity;"))
    private @Nullable BlockEntity dinomod$brushNest(@Nullable BlockEntity original, Level level, LivingEntity user, ItemStack stack, int ticksLeft, @Local BlockPos pos) {
        TurtleNestBlockEntity nest = TurtleNestBlock.at(level, pos);
        if (nest != null && user instanceof Player player && nest.brush(player)) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(player.getUsedItemHand()));
        }
        return original;
    }
}
