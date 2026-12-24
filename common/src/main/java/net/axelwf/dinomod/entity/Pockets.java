package net.axelwf.dinomod.entity;

import java.util.function.Consumer;
import java.util.function.IntSupplier;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;

/** The inventory of a dinosaur. Some species have all of it only with their saddle on. */
final class Pockets extends SimpleContainer {
    private final IntSupplier open;

    /** @param open how many slots can be used right now, from the first one */
    Pockets(int size, IntSupplier open) {
        super(size);
        this.open = open;
    }

    private boolean isFullyOpen() {
        return open.getAsInt() >= getContainerSize();
    }

    @Override
    public boolean canPlaceItem(int slot, ItemStack stack) {
        return slot < open.getAsInt() && super.canPlaceItem(slot, stack);
    }

    /** Vanilla would also use the closed slots. */
    @Override
    public ItemStack addItem(ItemStack stack) {
        if (isFullyOpen()) {
            return super.addItem(stack);
        }
        ItemStack left = stack.copy();
        for (int slot = 0; slot < open.getAsInt() && !left.isEmpty(); slot++) {
            ItemStack inside = getItem(slot);
            if (ItemStack.isSameItemSameComponents(inside, left)) {
                int moved = Math.min(left.getCount(), getMaxStackSize(inside) - inside.getCount());
                inside.grow(moved);
                left.shrink(moved);
            }
        }
        for (int slot = 0; slot < open.getAsInt() && !left.isEmpty(); slot++) {
            if (getItem(slot).isEmpty()) {
                setItem(slot, left.split(getMaxStackSize(left)));
            }
        }
        setChanged();
        return left;
    }

    @Override
    public boolean canAddItem(ItemStack stack) {
        if (isFullyOpen()) {
            return super.canAddItem(stack);
        }
        for (int slot = 0; slot < open.getAsInt(); slot++) {
            ItemStack inside = getItem(slot);
            if (inside.isEmpty() || ItemStack.isSameItemSameComponents(inside, stack) && inside.getCount() < getMaxStackSize(inside)) {
                return true;
            }
        }
        return false;
    }

    /** Empties the slots that have just closed, first into the others. */
    void close(Consumer<ItemStack> spill) {
        for (int slot = open.getAsInt(); slot < getContainerSize(); slot++) {
            ItemStack left = addItem(removeItemNoUpdate(slot));
            if (!left.isEmpty()) {
                spill.accept(left);
            }
        }
        setChanged();
    }
}
