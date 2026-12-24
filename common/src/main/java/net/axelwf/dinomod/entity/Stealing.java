package net.axelwf.dinomod.entity;

import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.IntStream;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Taking a piece of food from a player with a leap, and running away with it in its mouth. It drops it when it is hurt, or eats it after a
 * while. Only wild ones that are hungry and not alone do that. {@link Steal} has the numbers of a species. Whom to go for is up to its goals,
 * which ask {@link #wants} and {@link #dares}. Apart from what is in its mouth, all of this is only known on the server.
 */
public final class Stealing {
    /** How close the others have to be to count, in blocks. */
    private static final double TOGETHER = 16.0;
    /** With less health than this share, a player counts as badly hurt. */
    private static final float WEAK = 0.5F;
    private static final String ITEM_TAG = "Stolen";
    private static final String TIME_TAG = "StolenFor";
    /** Until when nobody steals from a player again, in game time. */
    private static final Map<Player, Long> ROBBED = new WeakHashMap<>();

    private final DinosaurEntity dinosaur;
    private int ticks;

    Stealing(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** What it has in its mouth, or nothing. Known on every side. */
    public ItemStack loot() {
        return dinosaur.loot();
    }

    private boolean isTogether(int least) {
        return dinosaur.pack().mates(TOGETHER).size() + 1 >= least;
    }

    /** Whether it would like to steal from this player. */
    public boolean wants(Player player) {
        return dinosaur.steal() != null && !dinosaur.isTame() && loot().isEmpty() && dinosaur.food().isHungry() && player.canBeSeenAsEnemy()
            && player.level().getGameTime() >= ROBBED.getOrDefault(player, 0L) && isTogether(dinosaur.steal().company()) && !food(player).isEmpty();
    }

    /** Whether there are enough of them to really attack this player, who is hardly able to defend himself. */
    public boolean dares(Player player) {
        return dinosaur.steal() != null && !dinosaur.isTame() && player.getHealth() < player.getMaxHealth() * WEAK && isTogether(dinosaur.steal().swarm());
    }

    /** Whether it is only out to steal from its target, so it does not bite. */
    public boolean isAfter(@Nullable LivingEntity target) {
        return dinosaur.steal() != null && !dinosaur.isTame() && target instanceof Player player && !dares(player);
    }

    /** The slots of a player with something to eat. */
    private static List<Integer> food(Player player) {
        Inventory inventory = player.getInventory();
        return IntStream.range(0, inventory.getContainerSize()).filter(slot -> inventory.getItem(slot).has(DataComponents.FOOD)).boxed().toList();
    }

    /** Its leap has hit somebody. Takes something if that is what it wanted, and returns whether it was. A raised shield keeps it off. */
    boolean snatch(LivingEntity victim, DamageSource source) {
        if (!isAfter(victim)) {
            return false;
        }
        Player player = (Player) victim;
        if (player.isDamageSourceBlocked(source)) {
            player.level().playSound(null, player, SoundEvents.SHIELD_BLOCK, SoundSource.PLAYERS, 1.0F, 1.2F);
        } else if (wants(player)) {
            List<Integer> slots = food(player);
            ItemStack stolen = player.getInventory().removeItem(slots.get(dinosaur.getRandom().nextInt(slots.size())), 1);
            player.displayClientMessage(Component.translatable("stealing.dinomod.stolen", dinosaur.getName(), stolen.getHoverName()), true);
            player.level().playSound(null, player, SoundEvents.ITEM_PICKUP, SoundSource.HOSTILE, 0.8F, 0.6F);
            ROBBED.put(player, player.level().getGameTime() + dinosaur.steal().pause());
            dinosaur.setLoot(stolen);
            ticks = 0;
            dinosaur.fleeFrom(player);
        }
        return true;
    }

    /** Runs on the server. */
    void tick() {
        if (!loot().isEmpty() && ++ticks >= dinosaur.steal().feast() && !dinosaur.isActing()) {
            ItemStack food = loot();
            dinosaur.setLoot(ItemStack.EMPTY);
            dinosaur.food().eat(food);
        }
    }

    /** Lets go of what it has in its mouth. */
    void drop() {
        ItemStack stolen = loot();
        if (!stolen.isEmpty()) {
            dinosaur.setLoot(ItemStack.EMPTY);
            dinosaur.spawnAtLocation(stolen);
        }
    }

    void save(CompoundTag tag) {
        if (!loot().isEmpty()) {
            tag.put(ITEM_TAG, loot().save(dinosaur.registryAccess()));
            tag.putInt(TIME_TAG, ticks);
        }
    }

    void load(CompoundTag tag) {
        dinosaur.setLoot(ItemStack.parseOptional(dinosaur.registryAccess(), tag.getCompound(ITEM_TAG)));
        ticks = tag.getInt(TIME_TAG);
    }
}
