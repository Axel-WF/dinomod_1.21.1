package net.axelwf.dinomod.entity;

import java.util.UUID;
import net.axelwf.dinomod.compendium.Compendiums;
import net.axelwf.dinomod.config.DinoModConfig;
import net.axelwf.dinomod.roster.OwnedDinosaurs;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Feeding. A wild dinosaur that is knocked out eats what players put in its inventory, and is tamed once it had enough.
 * Waking up before that undoes everything. Species that need no meals to be tamed do not do this at all: they only come from eggs. How a tame one eats is up to {@link Food}.
 */
public final class Taming {
    private static final int MEAL_TICKS = 600;
    private static final int FIRST_MEAL_TICKS = 100;
    /** How often it looks for food again after finding none. */
    private static final int RETRY_TICKS = 20;
    private static final String PROGRESS_TAG = "TamingProgress";
    private static final String TAMER_TAG = "Tamer";
    private static final String GROWN_TAG = "TamedGrown";

    private final DinosaurEntity dinosaur;
    private final Diet diet;
    private float progress;
    private int nextMeal;
    private @Nullable UUID tamer;
    private boolean tamedGrown;

    Taming(DinosaurEntity dinosaur, Diet diet) {
        this.dinosaur = dinosaur;
        this.diet = diet;
    }

    /** Whether feeding it while it is out makes it trust somebody. */
    public boolean isPossible() {
        return diet.mealsToTame() > 0;
    }

    /** From 0 to 1. */
    public float progress() {
        return progress;
    }

    /** Whether it was already grown when it began to belong to somebody, so he has not raised it. Nobody knows that any more of those from before there was a compendium. */
    public boolean wasGrown() {
        return tamedGrown;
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
        if (isPossible() && dinosaur.isAlive() && !dinosaur.isTame() && dinosaur.isLyingDown() && --nextMeal <= 0) {
            float meal = dinosaur.food().eatFromInventory();
            nextMeal = meal > 0.0F ? MEAL_TICKS : RETRY_TICKS;
            if (meal > 0.0F) {
                progress += meal * DinoModConfig.get().taming().speed() / diet.mealsToTame();
                TorporLog.report(dinosaur, "ate", Mth.floor(progress * 100.0F));
                // Allows for rounding, so 30 meals of 1/30 are enough.
                if (progress >= 0.999F && tamer != null) {
                    finish(tamer);
                }
            }
        }
    }

    /** Makes it belong to a player from now on. */
    public void finish(UUID owner) {
        reset();
        tamedGrown = dinosaur.growth().isAdult();
        dinosaur.setTame(true, true);
        dinosaur.setOwnerUUID(owner);
        dinosaur.levels().tamed();
        if (dinosaur.getServer() != null) {
            Compendiums.wonOver(dinosaur.getServer(), owner, dinosaur);
            OwnedDinosaurs.update(dinosaur);
        }
        dinosaur.torpor().set(0.0F);
        dinosaur.territory().settle();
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
        if (tamedGrown) {
            tag.putBoolean(GROWN_TAG, true);
        }
        if (tamer != null) {
            tag.putUUID(TAMER_TAG, tamer);
        }
    }

    void load(CompoundTag tag) {
        // Old ones may come from a time in which their species could still be tamed like this.
        progress = isPossible() ? tag.getFloat(PROGRESS_TAG) : 0.0F;
        tamedGrown = tag.getBoolean(GROWN_TAG);
        tamer = tag.hasUUID(TAMER_TAG) ? tag.getUUID(TAMER_TAG) : null;
    }
}
