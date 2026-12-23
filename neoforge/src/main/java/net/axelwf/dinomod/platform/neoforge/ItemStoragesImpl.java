package net.axelwf.dinomod.platform.neoforge;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.items.IItemHandler;
import net.neoforged.neoforge.items.ItemHandlerHelper;

public final class ItemStoragesImpl {
    private ItemStoragesImpl() {
    }

    public static boolean exists(Level level, BlockPos pos, Direction side) {
        return level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side) != null;
    }

    public static ItemStack insert(Level level, BlockPos pos, Direction side, ItemStack stack) {
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        return items == null ? stack : ItemHandlerHelper.insertItemStacked(items, stack, false);
    }

    public static float fullness(Level level, BlockPos pos, Direction side) {
        IItemHandler items = level.getCapability(Capabilities.ItemHandler.BLOCK, pos, side);
        if (items == null || items.getSlots() == 0) {
            return 0.0F;
        }
        float full = 0.0F;
        for (int slot = 0; slot < items.getSlots(); slot++) {
            ItemStack stack = items.getStackInSlot(slot);
            full += stack.isEmpty() ? 0.0F : (float) stack.getCount() / Math.min(items.getSlotLimit(slot), stack.getMaxStackSize());
        }
        return full / items.getSlots();
    }
}
