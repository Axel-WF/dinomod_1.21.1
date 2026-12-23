package net.axelwf.dinomod.entity;

import java.util.UUID;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * Feeding. A wild dinosaur that is knocked out eats what players put in its inventory, and is tamed once it had enough.
 * Waking up before that undoes everything. A tame one eats to heal.
 */
public final class Taming {
    private static final int MEAL_TICKS = 600;
    private static final int FIRST_MEAL_TICKS = 100;
    private static final int HEAL_TICKS = 100;
    private static final float HEALTH_PER_MEAL = 10.0F;
    /** How often it looks for food again after finding none. */
    private static final int RETRY_TICKS = 20;
    private static final String PROGRESS_TAG = "TamingProgress";
    private static final String TAMER_TAG = "Tamer";

    private final DinosaurEntity dinosaur;
    private final Diet diet;
    private float progress;
    private int nextMeal;
    private @Nullable UUID tamer;

    Taming(DinosaurEntity dinosaur, Diet diet) {
        this.dinosaur = dinosaur;
        this.diet = diet;
    }

    /** From 0 to 1. */
    public float progress() {
        return progress;
    }

    /** Whoever tended to it last gets to keep it. */
    void tendedBy(Player player) {
        tamer = player.getUUID();
    }

    /** Called when it passes out or wakes up. */
    void reset() {
        progress = 0.0F;
        nextMeal = FIRST_MEAL_TICKS;
        tamer = null;
    }

    void tick() {
        if (!dinosaur.isAlive()) {
            return;
        }
        if (dinosaur.isTame()) {
            if (dinosaur.getHealth() < dinosaur.getMaxHealth() && isHungry()) {
                float meal = eat();
                nextMeal = meal > 0.0F ? HEAL_TICKS : RETRY_TICKS;
                dinosaur.heal(meal * HEALTH_PER_MEAL);
            }
        } else if (dinosaur.isLyingDown() && isHungry()) {
            float meal = eat();
            nextMeal = meal > 0.0F ? MEAL_TICKS : RETRY_TICKS;
            if (meal > 0.0F) {
                progress += meal / diet.mealsToTame();
                TorporLog.report(dinosaur, "ate", Mth.floor(progress * 100.0F));
                // Allows for rounding, so 30 meals of 1/30 are enough.
                if (progress >= 0.999F && tamer != null) {
                    finish(tamer);
                }
            }
        }
    }

    private boolean isHungry() {
        return --nextMeal <= 0;
    }

    /** Eats one item, the best there is, and returns its worth in whole meals. */
    private float eat() {
        Container inventory = dinosaur.inventory();
        int bestSlot = -1;
        float best = 0.0F;
        for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
            float value = diet.value(inventory.getItem(slot));
            if (value > best) {
                best = value;
                bestSlot = slot;
            }
        }
        if (bestSlot >= 0) {
            ItemStack food = inventory.removeItem(bestSlot, 1);
            dinosaur.chew(food);
        }
        return best;
    }

    /** Makes it belong to a player from now on. */
    public void finish(UUID owner) {
        reset();
        dinosaur.setTame(true, true);
        dinosaur.setOwnerUUID(owner);
        dinosaur.torpor().set(0.0F);
        dinosaur.level().broadcastEntityEvent(dinosaur, (byte) 7);
        if (dinosaur.getOwner() instanceof ServerPlayer player) {
            CriteriaTriggers.TAME_ANIMAL.trigger(player, dinosaur);
            player.sendSystemMessage(Component.translatable("taming.dinomod.done", dinosaur.getName()));
        }
    }

    /** Pain makes it trust less. */
    void hurt(float amount) {
        progress = Math.max(progress - amount / dinosaur.getMaxHealth(), 0.0F);
    }

    void save(CompoundTag tag) {
        tag.putFloat(PROGRESS_TAG, progress);
        if (tamer != null) {
            tag.putUUID(TAMER_TAG, tamer);
        }
    }

    void load(CompoundTag tag) {
        progress = tag.getFloat(PROGRESS_TAG);
        tamer = tag.hasUUID(TAMER_TAG) ? tag.getUUID(TAMER_TAG) : null;
    }
}
