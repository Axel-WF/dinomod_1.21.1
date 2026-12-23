package net.axelwf.dinomod.inventory;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.registry.ModMenus;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerData;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** A dinosaur's inventory, with its taming progress or health. */
public final class DinosaurMenu extends AbstractContainerMenu {
    public static final int FORCE_FEED_BUTTON = 0;
    /** Data values are sent as shorts, so shares go in thousandths. */
    private static final float SHARE_STEPS = 1000.0F;
    private static final int TAME_DATA = 0;
    private static final int KNOCKED_OUT_DATA = 1;
    private static final int SHARE_DATA = 2;
    private static final int DATA_COUNT = 3;
    private static final int COLUMNS = 9;
    private static final int ROWS = DinosaurEntity.INVENTORY_SIZE / COLUMNS;
    private static final int SLOT_SIZE = 18;
    private static final int LEFT = 8;
    private static final int DINOSAUR_TOP = 54;
    private static final int PLAYER_TOP = 122;
    private static final int HOTBAR_TOP = 180;

    private final Container container;
    private final ContainerData data;
    /** Null on the client. */
    private final @Nullable DinosaurEntity dinosaur;

    public DinosaurMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(DinosaurEntity.INVENTORY_SIZE), new SimpleContainerData(DATA_COUNT), null);
    }

    public DinosaurMenu(int id, Inventory playerInventory, DinosaurEntity dinosaur) {
        this(id, playerInventory, dinosaur.inventory(), dataOf(dinosaur), dinosaur);
    }

    private DinosaurMenu(int id, Inventory playerInventory, Container container, ContainerData data, @Nullable DinosaurEntity dinosaur) {
        super(ModMenus.DINOSAUR.get(), id);
        this.container = container;
        this.data = data;
        this.dinosaur = dinosaur;
        addSlots(container, 0, ROWS, DINOSAUR_TOP);
        addSlots(playerInventory, COLUMNS, 3, PLAYER_TOP);
        addSlots(playerInventory, 0, 1, HOTBAR_TOP);
        addDataSlots(data);
    }

    private void addSlots(Container container, int first, int rows, int top) {
        for (int row = 0; row < rows; row++) {
            for (int column = 0; column < COLUMNS; column++) {
                addSlot(new Slot(container, first + row * COLUMNS + column, LEFT + column * SLOT_SIZE, top + row * SLOT_SIZE));
            }
        }
    }

    private static ContainerData dataOf(DinosaurEntity dinosaur) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case TAME_DATA -> dinosaur.isTame() ? 1 : 0;
                    case KNOCKED_OUT_DATA -> dinosaur.isKnockedOut() ? 1 : 0;
                    default -> Math.round(SHARE_STEPS * (dinosaur.isTame()
                        ? dinosaur.getHealth() / dinosaur.getMaxHealth() : dinosaur.taming().progress()));
                };
            }

            @Override
            public void set(int index, int value) {
            }

            @Override
            public int getCount() {
                return DATA_COUNT;
            }
        };
    }

    public boolean isTame() {
        return data.get(TAME_DATA) != 0;
    }

    /** Taming progress of a wild dinosaur or health of a tame one, from 0 to 1. */
    public float share() {
        return data.get(SHARE_DATA) / SHARE_STEPS;
    }

    public boolean canForceFeed() {
        return data.get(KNOCKED_OUT_DATA) != 0 && container.hasAnyMatching(stack -> stack.is(ModItems.NARCOTIC.get()));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (button != FORCE_FEED_BUTTON || dinosaur == null || !canForceFeed()) {
            return false;
        }
        for (int slot = 0; slot < container.getContainerSize(); slot++) {
            if (container.getItem(slot).is(ModItems.NARCOTIC.get())) {
                dinosaur.forceFeed(container.removeItem(slot, 1));
                return true;
            }
        }
        return false;
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem();
        ItemStack before = stack.copy();
        int size = container.getContainerSize();
        boolean moved = index < size ? moveItemStackTo(stack, size, slots.size(), true) : moveItemStackTo(stack, 0, size, false);
        if (!moved) {
            return ItemStack.EMPTY;
        }
        if (stack.isEmpty()) {
            slot.setByPlayer(ItemStack.EMPTY);
        } else {
            slot.setChanged();
        }
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return dinosaur == null || dinosaur.canUseInventory(player);
    }
}
