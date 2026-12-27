package net.axelwf.dinomod.entity;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.axelwf.dinomod.work.Job;
import net.axelwf.dinomod.work.WorkAntennaBlockEntity;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Where a tame dinosaur works, and what it carries from there. That is apart from its inventory, which belongs to its owner. Only known on the server. */
public final class Work {
    /** Then it brings back even a few. */
    private static final int LONGEST_TRIP = 5 * 60 * 20;
    private static final int CHECK_INTERVAL = 20;
    private static final String PLACE_TAG = "WorkPlace";
    private static final String BAG_TAG = "Bag";

    private final DinosaurEntity dinosaur;
    private final List<ItemStack> bag = new ArrayList<>();
    private @Nullable GlobalPos place;
    private Activity activity = Activity.LOOKING;
    private int trip;

    Work(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    public boolean isEmployed() {
        return place != null;
    }

    public boolean isAt(WorkAntennaBlockEntity antenna) {
        return place != null && antenna.getLevel() != null && place.dimension() == antenna.getLevel().dimension() && place.pos().equals(antenna.getBlockPos());
    }

    /** Whether nothing keeps it from working. */
    public boolean isReady() {
        return isEmployed() && dinosaur.job() != null && dinosaur.isAlive() && !dinosaur.isKnockedOut() && !dinosaur.isOrderedToSit() && !dinosaur.isVehicle()
            && dinosaur.getTarget() == null && dinosaur.threat() == null;
    }

    /** Null while it is not loaded. */
    public @Nullable WorkAntennaBlockEntity antenna() {
        if (place == null || dinosaur.level().getServer() == null) {
            return null;
        }
        ServerLevel level = dinosaur.level().getServer().getLevel(place.dimension());
        return level != null && level.isLoaded(place.pos()) && level.getBlockEntity(place.pos()) instanceof WorkAntennaBlockEntity antenna ? antenna : null;
    }

    /** Leaves its old place for this one. */
    public void start(WorkAntennaBlockEntity antenna) {
        leave();
        dinosaur.herding().leave();
        dinosaur.residing().leave();
        place = GlobalPos.of(antenna.getLevel().dimension(), antenna.getBlockPos());
        activity = Activity.LOOKING;
        dinosaur.setOrderedToSit(false);
        dinosaur.getNavigation().stop();
    }

    /** Follows its owner again. What it still carries goes into its inventory, or on the ground when that is full. */
    public void leave() {
        WorkAntennaBlockEntity antenna = antenna();
        place = null;
        if (antenna != null) {
            antenna.forget(dinosaur);
        }
        bag.forEach(stack -> {
            ItemStack left = dinosaur.isAlive() ? dinosaur.inventory().addItem(stack) : stack;
            if (!left.isEmpty()) {
                dinosaur.spawnAtLocation(left);
            }
        });
        bag.clear();
        trip = 0;
        showHaul();
    }

    /** Shows the first log it carries, if its species does that, or none. */
    public void showHaul() {
        Job job = dinosaur.job();
        if (job != null && job.haul() != null) {
            dinosaur.setHaul(bag.stream().filter(stack -> stack.is(ItemTags.LOGS)).findFirst().map(stack -> stack.copyWithCount(1)).orElse(ItemStack.EMPTY));
        }
    }

    /** Runs on the server. */
    void tick() {
        if (place == null) {
            return;
        }
        trip = bag.isEmpty() ? 0 : trip + 1;
        if (dinosaur.tickCount % CHECK_INTERVAL != 0) {
            return;
        }
        WorkAntennaBlockEntity antenna = antenna();
        ServerLevel level = (ServerLevel) dinosaur.level();
        if (place.dimension() != level.dimension() || (antenna == null ? level.isLoaded(place.pos()) : !antenna.employs(dinosaur))) {
            leave();
        }
    }

    public void carry(ItemStack found) {
        for (ItemStack stack : bag) {
            if (ItemStack.isSameItemSameComponents(stack, found)) {
                int moved = Math.min(found.getCount(), stack.getMaxStackSize() - stack.getCount());
                stack.grow(moved);
                found.shrink(moved);
            }
        }
        if (!found.isEmpty()) {
            bag.add(found);
        }
    }

    public boolean carriesAnything() {
        return !bag.isEmpty();
    }

    public boolean hasRoom() {
        return room() > 0;
    }

    /** For how many more things. */
    private int room() {
        Job job = dinosaur.job();
        return job == null ? 0 : (int) ((dinosaur.isSaddled() ? job.saddleBag() : job.bag()) * dinosaur.levels().factor(Stat.WORK)) - bag.stream().mapToInt(ItemStack::getCount).sum();
    }

    /** Puts these into the bag, and returns what does not fit. */
    public ItemStack stow(ItemStack stack) {
        ItemStack part = stack.split(Math.max(room(), 0));
        if (!part.isEmpty()) {
            carry(part);
        }
        return stack;
    }

    /** Whether it is time to bring everything home. */
    public boolean isTripOver() {
        return !hasRoom() || trip >= LONGEST_TRIP;
    }

    /** Empties its bag into the container, as far as it fits. */
    public void unload(WorkAntennaBlockEntity antenna) {
        bag.replaceAll(antenna::store);
        bag.removeIf(ItemStack::isEmpty);
        trip = 0;
        showHaul();
    }

    /** What it could eat from what it carries. */
    List<ItemStack> bag() {
        return bag;
    }

    public void setActivity(Activity activity) {
        this.activity = activity;
    }

    /** For the screen of the antenna. */
    public Component status() {
        Activity now = dinosaur.isOrderedToSit() ? Activity.STAYING : !isReady() ? Activity.BUSY : activity;
        return Component.translatable("work.dinomod.activity." + now.name().toLowerCase(Locale.ROOT));
    }

    void save(CompoundTag tag) {
        if (place != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, place).result().ifPresent(pos -> tag.put(PLACE_TAG, pos));
        }
        if (!bag.isEmpty()) {
            ListTag items = new ListTag();
            bag.forEach(stack -> items.add(stack.save(dinosaur.registryAccess())));
            tag.put(BAG_TAG, items);
        }
    }

    void load(CompoundTag tag) {
        place = tag.contains(PLACE_TAG) ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(PLACE_TAG)).result().orElse(null) : null;
        bag.clear();
        for (Tag item : tag.getList(BAG_TAG, Tag.TAG_COMPOUND)) {
            ItemStack.parse(dinosaur.registryAccess(), item).ifPresent(bag::add);
        }
        showHaul();
    }

    /** What it is doing at work. */
    public enum Activity {
        LOOKING,
        DIGGING,
        COLLECTING,
        FELLING,
        DELIVERING,
        /** Everything around is dug up or picked up. */
        NOTHING_LEFT,
        CONTAINER_FULL,
        /** It cannot get close enough to the container. */
        NO_WAY,
        STAYING,
        /** Fights, flees, carries somebody or sleeps. */
        BUSY,
        MINING
    }
}
