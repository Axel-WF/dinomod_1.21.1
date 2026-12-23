package net.axelwf.dinomod.platform.fabric;

import net.fabricmc.fabric.api.transfer.v1.item.ItemStorage;
import net.fabricmc.fabric.api.transfer.v1.item.ItemVariant;
import net.fabricmc.fabric.api.transfer.v1.storage.Storage;
import net.fabricmc.fabric.api.transfer.v1.storage.StorageView;
import net.fabricmc.fabric.api.transfer.v1.transaction.Transaction;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public final class ItemStoragesImpl {
    private ItemStoragesImpl() {
    }

    public static boolean exists(Level level, BlockPos pos, Direction side) {
        return ItemStorage.SIDED.find(level, pos, side) != null;
    }

    public static ItemStack insert(Level level, BlockPos pos, Direction side, ItemStack stack) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        if (storage == null || stack.isEmpty()) {
            return stack;
        }
        try (Transaction transaction = Transaction.openOuter()) {
            long inserted = storage.insert(ItemVariant.of(stack), stack.getCount(), transaction);
            transaction.commit();
            return stack.copyWithCount(stack.getCount() - (int) inserted);
        }
    }

    public static float fullness(Level level, BlockPos pos, Direction side) {
        Storage<ItemVariant> storage = ItemStorage.SIDED.find(level, pos, side);
        if (storage == null) {
            return 0.0F;
        }
        float full = 0.0F;
        int slots = 0;
        for (StorageView<ItemVariant> slot : storage) {
            full += slot.getCapacity() == 0 ? 1.0F : (float) slot.getAmount() / slot.getCapacity();
            slots++;
        }
        return slots == 0 ? 0.0F : full / slots;
    }
}
