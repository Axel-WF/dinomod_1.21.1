package net.axelwf.dinomod.mixin;

import net.axelwf.dinomod.compendium.Compendiums;
import net.minecraft.advancements.critereon.InventoryChangeTrigger;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Vanilla calls this for its advancements, once for each slot of an inventory that has something else in it. So nobody has to look through all of them again and again. */
@Mixin(InventoryChangeTrigger.class)
abstract class InventoryChangeTriggerMixin {
    @Inject(method = "trigger(Lnet/minecraft/server/level/ServerPlayer;Lnet/minecraft/world/entity/player/Inventory;Lnet/minecraft/world/item/ItemStack;)V", at = @At("HEAD"))
    private void dinomod$receive(ServerPlayer player, Inventory inventory, ItemStack stack, CallbackInfo info) {
        Compendiums.received(player, stack);
    }
}
