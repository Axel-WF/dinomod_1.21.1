package net.axelwf.dinomod.inventory;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import net.axelwf.dinomod.entity.Breeding;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.Levels;
import net.axelwf.dinomod.entity.Nature;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.item.DinosaurSaddleItem;
import net.axelwf.dinomod.mixin.SlotAccessor;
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

/** A dinosaur's inventory, with its taming progress, or its health and food, how far it has grown up, and its points. */
public final class DinosaurMenu extends AbstractContainerMenu {
    public static final int FORCE_FEED_BUTTON = 0;
    public static final int STAY_BUTTON = 1;
    public static final int BREED_BUTTON = 2;
    /** Gives it a level of the player. */
    public static final int LEVEL_BUTTON = 3;
    /** Gives it a point, one button for each {@link Stat}. */
    private static final int FIRST_STAT_BUTTON = 10;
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
    private static final int LEVEL_DATA = 13;
    private static final int NATURE_DATA = 14;
    /** What it has learned towards the next level, what that one costs, and whether it learns at all. */
    private static final int EXPERIENCE_DATA = 15;
    private static final int COST_DATA = 16;
    private static final int LEARNS_DATA = 17;
    /** Points it has left to give out. */
    private static final int POINTS_DATA = 18;
    /** One bit for each stat: which ones its species has, and which ones can take a point. */
    private static final int STATS_DATA = 19;
    private static final int OPEN_STATS_DATA = 20;
    /** Slots that its saddle would open. */
    private static final int BASKET_DATA = 21;
    private static final int FULL_STATS_DATA = 22;
    /** Then come four for each stat: its points from birth, from mutations and from training, and what it has with all that. */
    private static final int FIRST_STAT_DATA = 23;
    private static final int DATA_PER_STAT = 4;
    private static final Stat[] STATS = Stat.values();
    private static final Nature[] NATURES = Nature.values();
    private static final int DATA_COUNT = FIRST_STAT_DATA + STATS.length * DATA_PER_STAT;
    private static final Breeding.Status[] BREEDING = Breeding.Status.values();
    private static final int NEVER = -1;
    private static final int NO_ROOM = -2;
    public static final int COLUMNS = DinosaurEntity.INVENTORY_ROW;
    /** Rows of a dinosaur that has no points for more. The screen always has room for these. */
    public static final int ROWS = DinosaurEntity.INVENTORY_SIZE / COLUMNS;
    public static final int SLOT_SIZE = 18;
    public static final int LEFT = 8;
    public static final int DINOSAUR_TOP = 54;
    private static final int PLAYER_TOP = 122;
    private static final int HOTBAR_TOP = 180;
    /** Comes after the dinosaur's and the player's slots. */
    private static final int SADDLE_SLOT = DinosaurEntity.MOST_SLOTS + Inventory.INVENTORY_SIZE;
    /** For slots that are not on the screen. */
    private static final int NOWHERE = -10000;

    private final Container container;
    private final ContainerData data;
    /** Null on the client. */
    private final @Nullable DinosaurEntity dinosaur;

    public DinosaurMenu(int id, Inventory playerInventory) {
        this(id, playerInventory, new SimpleContainer(DinosaurEntity.MOST_SLOTS), new SimpleContainer(1), new SimpleContainerData(DATA_COUNT), null);
    }

    public DinosaurMenu(int id, Inventory playerInventory, DinosaurEntity dinosaur) {
        this(id, playerInventory, dinosaur.inventory(), dinosaur.riding().saddle(), dataOf(dinosaur), dinosaur);
    }

    private DinosaurMenu(int id, Inventory playerInventory, Container container, Container saddle, ContainerData data, @Nullable DinosaurEntity dinosaur) {
        super(ModMenus.DINOSAUR.get(), id);
        this.container = container;
        this.data = data;
        this.dinosaur = dinosaur;
        for (int slot = 0; slot < DinosaurEntity.MOST_SLOTS; slot++) {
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
        Levels levels = dinosaur.levels();
        return new ContainerData() {
            @Override
            public int get(int index) {
                if (index >= FIRST_STAT_DATA) {
                    return statData(dinosaur, STATS[(index - FIRST_STAT_DATA) / DATA_PER_STAT], (index - FIRST_STAT_DATA) % DATA_PER_STAT);
                }
                return switch (index) {
                    case TAME_DATA -> dinosaur.isTame() ? 1 : 0;
                    case KNOCKED_OUT_DATA -> dinosaur.isKnockedOut() ? 1 : 0;
                    case STAYING_DATA -> dinosaur.isOrderedToSit() || dinosaur.residing().hasSpot() ? 1 : 0;
                    case FEMALE_DATA -> dinosaur.isFemale() ? 1 : 0;
                    case BREEDING_DATA -> dinosaur.breeding().isPossible() ? dinosaur.breeding().status().ordinal() + 1 : 0;
                    case BREAK_DATA -> Math.min(dinosaur.breeding().minutesLeft(), Short.MAX_VALUE);
                    case CARRYING_DATA -> dinosaur.breeding().isCarrying() ? 1 : 0;
                    case SLOTS_DATA -> dinosaur.openSlots();
                    case LEVEL_DATA -> levels.level();
                    case NATURE_DATA -> levels.nature().ordinal();
                    case EXPERIENCE_DATA -> Math.min(levels.experience(), Short.MAX_VALUE);
                    case COST_DATA -> Math.min(levels.nextCost(), Short.MAX_VALUE);
                    case LEARNS_DATA -> levels.canLearn() ? 1 : 0;
                    case POINTS_DATA -> levels.pointsLeft();
                    case STATS_DATA -> bits(dinosaur.species().stats()::contains);
                    case OPEN_STATS_DATA -> bits(levels::canTrain);
                    case FULL_STATS_DATA -> bits(levels::isFull);
                    case BASKET_DATA -> dinosaur.openSlots(true) - dinosaur.openSlots();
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

    /** Nobody knows the points of a wild one. */
    private static int statData(DinosaurEntity dinosaur, Stat stat, int part) {
        if (!dinosaur.isTame() || !dinosaur.species().stats().contains(stat)) {
            return 0;
        }
        return switch (part) {
            case 0 -> dinosaur.levels().talents().born(stat);
            case 1 -> dinosaur.levels().talents().mutated(stat);
            case 2 -> dinosaur.levels().trained(stat);
            default -> dinosaur.levels().value(stat);
        };
    }

    private static int bits(Predicate<Stat> condition) {
        int bits = 0;
        for (Stat stat : STATS) {
            bits |= condition.test(stat) ? 1 << stat.ordinal() : 0;
        }
        return bits;
    }

    private int stat(Stat stat, int part) {
        return data.get(FIRST_STAT_DATA + stat.ordinal() * DATA_PER_STAT + part);
    }

    /** 0 if it has none, like the tiny ones. */
    public int level() {
        return data.get(LEVEL_DATA);
    }

    public Nature nature() {
        return NATURES[data.get(NATURE_DATA)];
    }

    public int experience() {
        return data.get(EXPERIENCE_DATA);
    }

    /** What the next level costs, or 0 if it has all of them. */
    public int nextCost() {
        return data.get(COST_DATA);
    }

    /** Whether it can use experience. */
    public boolean learns() {
        return data.get(LEARNS_DATA) != 0;
    }

    public int pointsLeft() {
        return data.get(POINTS_DATA);
    }

    /** Those its species has. */
    public List<Stat> stats() {
        return Arrays.stream(STATS).filter(stat -> bit(STATS_DATA, stat)).toList();
    }

    /** Whether there is a point left, and this stat can take it. */
    public boolean canTrain(Stat stat) {
        return bit(OPEN_STATS_DATA, stat);
    }

    /** Whether more points in it would change nothing. */
    public boolean isFull(Stat stat) {
        return bit(FULL_STATS_DATA, stat);
    }

    private boolean bit(int index, Stat stat) {
        return (data.get(index) >> stat.ordinal() & 1) != 0;
    }

    public int born(Stat stat) {
        return stat(stat, 0);
    }

    public int mutated(Stat stat) {
        return stat(stat, 1);
    }

    public int trained(Stat stat) {
        return stat(stat, 2);
    }

    /** See {@link Levels#value}. */
    public int value(Stat stat) {
        return stat(stat, 3);
    }

    public static int buttonFor(Stat stat) {
        return FIRST_STAT_BUTTON + stat.ordinal();
    }

    /** How many slots its saddle would open. */
    public int slotsInBasket() {
        return data.get(BASKET_DATA);
    }

    /** Where its slots and those of the player are on the screen. Only for clients. */
    public void arrange(int firstRow, int rows) {
        for (int i = 0; i < SADDLE_SLOT; i++) {
            int row = i / COLUMNS - firstRow;
            int y = i >= DinosaurEntity.MOST_SLOTS + Inventory.INVENTORY_SIZE - COLUMNS ? HOTBAR_TOP + (rows - ROWS) * SLOT_SIZE
                : i >= DinosaurEntity.MOST_SLOTS ? PLAYER_TOP + (rows - ROWS + (i - DinosaurEntity.MOST_SLOTS) / COLUMNS) * SLOT_SIZE
                : row >= 0 && row < rows ? DINOSAUR_TOP + row * SLOT_SIZE : NOWHERE;
            ((SlotAccessor) slots.get(i)).dinomod$setY(y);
        }
    }

    /** How many slots it has right now. The rest needs its saddle, or more points. */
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
        // The data arrives one value after the other, so it may be tame here before anybody knows what it is.
        DinosaurSpecies species = DinosaurSpecies.of(BuiltInRegistries.ENTITY_TYPE.byId(data.get(SPECIES_DATA)));
        return isTame() && data.get(KNOCKED_OUT_DATA) == 0 && species != null && !species.isTiny();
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
        if (button == LEVEL_BUTTON) {
            dinosaur.levels().takeLevel(player);
            return true;
        }
        if (button >= FIRST_STAT_BUTTON && button < FIRST_STAT_BUTTON + STATS.length) {
            dinosaur.levels().train(STATS[button - FIRST_STAT_BUTTON]);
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

    /** Closed while it needs its saddle or more points for that. */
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
