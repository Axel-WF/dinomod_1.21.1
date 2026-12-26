package net.axelwf.dinomod.zoo;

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

/** The slot of a {@link SkeletonStandBlockEntity}, and buttons for how it shows what is in there. */
public final class SkeletonStandMenu extends AbstractContainerMenu {
    public static final int SKELETON_BUTTON = 0;
    public static final int EMBALMED_BUTTON = 1;
    public static final int POSE_BACK_BUTTON = 2;
    public static final int POSE_FORWARD_BUTTON = 3;
    public static final int TURN_LEFT_BUTTON = 4;
    public static final int TURN_RIGHT_BUTTON = 5;
    /** The same, but by a quarter. */
    public static final int QUARTER_LEFT_BUTTON = 6;
    public static final int QUARTER_RIGHT_BUTTON = 7;
    public static final int PLACE_BUTTON = 8;
    private static final int QUARTER = SkeletonStandBlockEntity.TURNS / 4;
    private static final int EMBALMED_DATA = 0;
    private static final int POSE_DATA = 1;
    private static final int TURN_DATA = 2;
    private static final int HANGING_DATA = 3;
    private static final int BEHIND_DATA = 4;
    private static final int DATA_COUNT = 5;
    public static final int SLOT_X = 99;
    public static final int SLOT_Y = 20;
    public static final int INVENTORY_X = 18;
    public static final int INVENTORY_Y = 104;
    private static final int HOTBAR_Y = INVENTORY_Y + 58;
    private static final int COLUMNS = 9;
    private static final int SLOT_SIZE = 18;

    private final ContainerData data;
    /** Null on the client. */
    private final @Nullable SkeletonStandBlockEntity stand;

    public SkeletonStandMenu(int id, Inventory inventory) {
        this(id, inventory, new SimpleContainer(1), new SimpleContainerData(DATA_COUNT), null);
    }

    SkeletonStandMenu(int id, Inventory inventory, SkeletonStandBlockEntity stand) {
        this(id, inventory, new Place(stand), dataOf(stand), stand);
    }

    private SkeletonStandMenu(int id, Inventory inventory, Container place, ContainerData data, @Nullable SkeletonStandBlockEntity stand) {
        super(ModMenus.SKELETON_STAND.get(), id);
        this.data = data;
        this.stand = stand;
        addSlot(new Slot(place, 0, SLOT_X, SLOT_Y) {
            @Override
            public boolean mayPlace(ItemStack stack) {
                return SkeletonStandBlockEntity.accepts(stack, isHanging());
            }

            @Override
            public int getMaxStackSize() {
                return 1;
            }
        });
        for (int slot = COLUMNS; slot < Inventory.INVENTORY_SIZE; slot++) {
            addSlot(new Slot(inventory, slot, INVENTORY_X + slot % COLUMNS * SLOT_SIZE, INVENTORY_Y + (slot / COLUMNS - 1) * SLOT_SIZE));
        }
        for (int slot = 0; slot < COLUMNS; slot++) {
            addSlot(new Slot(inventory, slot, INVENTORY_X + slot * SLOT_SIZE, HOTBAR_Y));
        }
        addDataSlots(data);
    }

    private static ContainerData dataOf(SkeletonStandBlockEntity stand) {
        return new ContainerData() {
            @Override
            public int get(int index) {
                return switch (index) {
                    case EMBALMED_DATA -> stand.isEmbalmed() ? 1 : 0;
                    case POSE_DATA -> stand.pose().ordinal();
                    case TURN_DATA -> stand.turn();
                    case HANGING_DATA -> stand.isHanging() ? 1 : 0;
                    default -> stand.isBehind() ? 1 : 0;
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

    public ItemStack item() {
        return slots.getFirst().getItem();
    }

    public boolean isEmbalmed() {
        return data.get(EMBALMED_DATA) != 0;
    }

    public StandPose pose() {
        return StandPose.byId(data.get(POSE_DATA));
    }

    public int turn() {
        return data.get(TURN_DATA);
    }

    public boolean isHanging() {
        return data.get(HANGING_DATA) != 0;
    }

    public boolean isBehind() {
        return data.get(BEHIND_DATA) != 0;
    }

    /** Vanilla has checked by then that the player is still there. */
    @Override
    public boolean clickMenuButton(Player player, int button) {
        return stand != null && switch (button) {
            case SKELETON_BUTTON -> stand.setEmbalmed(false);
            case EMBALMED_BUTTON -> stand.setEmbalmed(true);
            case POSE_BACK_BUTTON -> stand.changePose(-1);
            case POSE_FORWARD_BUTTON -> stand.changePose(1);
            case TURN_LEFT_BUTTON -> stand.turn(-1);
            case TURN_RIGHT_BUTTON -> stand.turn(1);
            case QUARTER_LEFT_BUTTON -> stand.turn(-QUARTER);
            case QUARTER_RIGHT_BUTTON -> stand.turn(QUARTER);
            case PLACE_BUTTON -> stand.changePlace();
            default -> false;
        };
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        Slot slot = slots.get(index);
        if (!slot.hasItem()) {
            return ItemStack.EMPTY;
        }
        ItemStack stack = slot.getItem().copy();
        ItemStack before = stack.copy();
        if (!(index == 0 ? moveItemStackTo(stack, 1, slots.size(), true) : moveItemStackTo(stack, 0, 1, false))) {
            return ItemStack.EMPTY;
        }
        slot.setByPlayer(stack);
        return before;
    }

    @Override
    public boolean stillValid(Player player) {
        return stand == null || Container.stillValidBlockEntity(stand, player);
    }

    /** What is on a stand, as something that menus understand. Only they get to see it. */
    private record Place(SkeletonStandBlockEntity stand) implements Container {
        @Override
        public int getContainerSize() {
            return 1;
        }

        @Override
        public boolean isEmpty() {
            return stand.item().isEmpty();
        }

        @Override
        public ItemStack getItem(int slot) {
            return stand.item();
        }

        @Override
        public ItemStack removeItem(int slot, int amount) {
            return amount > 0 ? removeItemNoUpdate(slot) : ItemStack.EMPTY;
        }

        @Override
        public ItemStack removeItemNoUpdate(int slot) {
            ItemStack stack = stand.item();
            if (!stack.isEmpty()) {
                stand.setItem(ItemStack.EMPTY);
            }
            return stack;
        }

        @Override
        public void setItem(int slot, ItemStack stack) {
            stand.setItem(stack);
        }

        @Override
        public int getMaxStackSize() {
            return 1;
        }

        @Override
        public void setChanged() {
            stand.setChanged();
        }

        @Override
        public boolean stillValid(Player player) {
            return Container.stillValidBlockEntity(stand, player);
        }

        @Override
        public void clearContent() {
            stand.setItem(ItemStack.EMPTY);
        }
    }
}
