package net.axelwf.dinomod.inventory;

import net.axelwf.dinomod.entity.Breeding;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.item.DinosaurSaddleItem;
import net.axelwf.dinomod.registry.ModItems;
import net.axelwf.dinomod.registry.ModMenus;
import net.minecraft.core.registries.BuiltInRegistries;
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

/** A dinosaur's inventory, with its taming progress, or its health and food, and how far it has grown up. */
public final class DinosaurMenu extends AbstractContainerMenu {
    public static final int FORCE_FEED_BUTTON = 0;
    public static final int STAY_BUTTON = 1;
    public static final int BREED_BUTTON = 2;
    public static final int SADDLE_X = 152;
    public static final int SADDLE_Y = 33;
    /** Data values are sent as shorts, so shares go in thousandths. */
    private static final float SHARE_STEPS = 1000.0F;
    private static final int TAME_DATA = 0;
    private static final int KNOCKED_OUT_DATA = 1;
    private static final int SHARE_DATA = 2;
    private static final int STAYING_DATA = 3;
    private static final int SPECIES_DATA = 4;
    private static final int FOOD_DATA = 5;
    private static final int GROWN_DATA = 6;
    /** Minutes until it is grown up, {@link #NEVER} or {@link #NO_ROOM}. */
    private static final int GROWING_DATA = 7;
    private static final int FEMALE_DATA = 8;
    private static final int SLOTS_DATA = 9;
    /** Position of a {@link Breeding.Status} plus one, or 0 if it cannot breed. */
    private static final int BREEDING_DATA = 10;
    /** Minutes until she is ready again, or until her young ones are there. */
    private static final int BREAK_DATA = 11;
    private static final int CARRYING_DATA = 12;
    private static final int DATA_COUNT = 13;
    private static final Breeding.Status[] BREEDING = Breeding.Status.values();
    private static final int NEVER = -1;
    private static final int NO_ROOM = -2;
    public static final int COLUMNS = 9;
    public static final int ROWS = DinosaurEntity.INVENTORY_SIZE / COLUMNS;
    public static final int SLOT_SIZE = 18;
    public static final int LEFT = 8;
    public static final int DINOSAUR_TOP = 54;
    private static final int PLAYER_TOP = 122;
    private static final int HOTBAR_TOP = 180;
    /** Comes after the dinosaur's and the player's slots. */
    private static final int SADDLE_SLOT = DinosaurEntity.INVENTORY_SIZE + Inventory.INVENTORY_SIZE;

    private final Container container;
    private final ContainerData data;
    /** Null on the client. */
    private final @Nullable DinosaurEntity dinosaur;

    public DinosaurMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(DinosaurEntity.INVENTORY_SIZE), new SimpleContainer(1), new SimpleContainerData(DATA_COUNT), null);
    }

    public DinosaurMenu(int id, Inventory playerInventory, DinosaurEntity dinosaur) {
        this(id, playerInventory, dinosaur.inventory(), dinosaur.riding().saddle(), dataOf(dinosaur), dinosaur);
    }

    private DinosaurMenu(int id, Inventory playerInventory, Container container, Container saddle, ContainerData data, @Nullable DinosaurEntity dinosaur) {
        super(ModMenus.DINOSAUR.get(), id);
        this.container = container;
        this.data = data;
        this.dinosaur = dinosaur;
        for (int slot = 0; slot < DinosaurEntity.INVENTORY_SIZE; slot++) {
            addSlot(new Pocket(container, slot));
        }
        addSlots(playerInventory, COLUMNS, 3, PLAYER_TOP);
        addSlots(playerInventory, 0, 1, HOTBAR_TOP);
        addSlot(new SaddleSlot(saddle));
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
                    case STAYING_DATA -> dinosaur.isOrderedToSit() || dinosaur.residing().hasSpot() ? 1 : 0;
                    case FEMALE_DATA -> dinosaur.isFemale() ? 1 : 0;
                    case BREEDING_DATA -> dinosaur.breeding().isPossible() ? dinosaur.breeding().status().ordinal() + 1 : 0;
                    case BREAK_DATA -> Math.min(dinosaur.breeding().minutesLeft(), Short.MAX_VALUE);
                    case CARRYING_DATA -> dinosaur.breeding().isCarrying() ? 1 : 0;
                    case SLOTS_DATA -> dinosaur.openSlots();
                    case SPECIES_DATA -> BuiltInRegistries.ENTITY_TYPE.getId(dinosaur.getType());
                    case FOOD_DATA -> Math.round(SHARE_STEPS * dinosaur.food().share());
                    // Rounded down, so it never looks older than it is.
                    case GROWN_DATA -> (int) (SHARE_STEPS * dinosaur.growth().share());
                    case GROWING_DATA -> dinosaur.growth().hasRoom() ? Math.min(dinosaur.growth().minutesLeft(), Short.MAX_VALUE) : NO_ROOM;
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

    /** How many slots it has right now. The rest needs its saddle. */
    public int openSlots() {
        return data.get(SLOTS_DATA);
    }

    /** Its name in the registry, without the mod's. */
    public String species() {
        return BuiltInRegistries.ENTITY_TYPE.getKey(BuiltInRegistries.ENTITY_TYPE.byId(data.get(SPECIES_DATA))).getPath();
    }

    /** Whether it is tame and there is a saddle or a basket for its species. */
    public boolean takesSaddle() {
        DinosaurSpecies species = DinosaurSpecies.of(BuiltInRegistries.ENTITY_TYPE.byId(data.get(SPECIES_DATA)));
        return isTame() && (species == null || species.wearsSaddle());
    }

    public boolean isRideable() {
        DinosaurSpecies species = DinosaurSpecies.of(BuiltInRegistries.ENTITY_TYPE.byId(data.get(SPECIES_DATA)));
        return species == null || !species.mount().seats().isEmpty();
    }

    public boolean isTame() {
        return data.get(TAME_DATA) != 0;
    }

    /** Taming progress of a wild dinosaur or health of a tame one, from 0 to 1. */
    public float share() {
        return data.get(SHARE_DATA) / SHARE_STEPS;
    }

    /** How full its stomach is, from 0 to 1. */
    public float food() {
        return data.get(FOOD_DATA) / SHARE_STEPS;
    }

    public boolean isFemale() {
        return data.get(FEMALE_DATA) != 0;
    }

    /** How far it has grown up, from 0 to 1. */
    public float grown() {
        return data.get(GROWN_DATA) / SHARE_STEPS;
    }

    /** Whether it is growing right now. */
    public boolean isGrowing() {
        return data.get(GROWING_DATA) >= 0;
    }

    public boolean lacksRoom() {
        return data.get(GROWING_DATA) == NO_ROOM;
    }

    public int minutesToGrow() {
        return data.get(GROWING_DATA);
    }

    /** Whether it is tame and awake, so it can be told to stay or follow. */
    public boolean takesOrders() {
        return isTame() && data.get(KNOCKED_OUT_DATA) == 0 && !DinosaurSpecies.of(BuiltInRegistries.ENTITY_TYPE.byId(data.get(SPECIES_DATA))).isTiny();
    }

    /** Whether it stays or wanders, so that the next click makes it follow. */
    public boolean isStaying() {
        return data.get(STAYING_DATA) != 0;
    }

    /** Null if it has no breed mode. */
    public @Nullable Breeding.Status breeding() {
        int status = data.get(BREEDING_DATA);
        return status == 0 ? null : BREEDING[status - 1];
    }

    /** Whether she carries young ones. Then her breed mode does not matter. */
    public boolean isCarrying() {
        return data.get(CARRYING_DATA) != 0;
    }

    public int minutesToBreed() {
        return data.get(BREAK_DATA);
    }

    public boolean hasSaddle() {
        return slots.get(SADDLE_SLOT).hasItem();
    }

    public boolean canForceFeed() {
        return data.get(KNOCKED_OUT_DATA) != 0 && container.hasAnyMatching(stack -> stack.is(ModItems.NARCOTIC.get()));
    }

    @Override
    public boolean clickMenuButton(Player player, int button) {
        if (dinosaur == null) {
            return false;
        }
        if (button == STAY_BUTTON && takesOrders()) {
            dinosaur.toggleStaying(player);
            return true;
        }
        if (button == BREED_BUTTON && dinosaur.breeding().isPossible()) {
            dinosaur.breeding().toggle();
            return true;
        }
        if (button != FORCE_FEED_BUTTON || !canForceFeed()) {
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
        boolean fromPlayer = index >= size && index < SADDLE_SLOT;
        boolean moved = fromPlayer
            ? moveItemStackTo(stack, SADDLE_SLOT, SADDLE_SLOT + 1, false) || moveItemStackTo(stack, 0, size, false)
            : moveItemStackTo(stack, size, SADDLE_SLOT, true);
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

    /** Closed while it needs its saddle for that. */
    private final class Pocket extends Slot {
        private Pocket(Container container, int slot) {
            super(container, slot, LEFT + slot % COLUMNS * SLOT_SIZE, DINOSAUR_TOP + slot / COLUMNS * SLOT_SIZE);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isActive();
        }

        @Override
        public boolean isActive() {
            return getContainerSlot() < openSlots();
        }
    }

    /** Only for tame dinosaurs. The client cannot tell the species, so there it takes any saddle until the server corrects it. */
    private final class SaddleSlot extends Slot {
        private SaddleSlot(Container saddle) {
            super(saddle, 0, SADDLE_X, SADDLE_Y);
        }

        @Override
        public boolean mayPlace(ItemStack stack) {
            return isTame() && (dinosaur == null ? stack.getItem() instanceof DinosaurSaddleItem : dinosaur.riding().accepts(stack));
        }

        @Override
        public boolean isActive() {
            return takesSaddle();
        }
    }
}
