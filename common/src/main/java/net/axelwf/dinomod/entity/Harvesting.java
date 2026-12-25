package net.axelwf.dinomod.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUtils;

/** Getting something from a tame, grown one again and again, like venom with a glass bottle. {@link Harvest} says what. It only recovers while it is loaded. */
public final class Harvesting {
    private static final int TICKS_PER_MINUTE = 60 * 20;
    /** Above this share of a full stomach it counts as well fed. */
    private static final float WELL_FED = 0.6F;
    private static final String TAG = "HarvestPause";

    private final DinosaurEntity dinosaur;
    private int pause;

    Harvesting(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Whether somebody took it and there is no more yet. Known on every side, so the model can show it. */
    public boolean isEmpty() {
        return dinosaur.isHarvested();
    }

    /** Whether there is something to get right now. */
    public boolean isReady() {
        return dinosaur.harvest() != null && !isEmpty() && dinosaur.growth().isAdult();
    }

    /** Its owner uses something on it. Returns whether that was meant for this, also when there is nothing to get. Runs on the server. */
    boolean use(Player player, InteractionHand hand) {
        Harvest harvest = dinosaur.harvest();
        ItemStack stack = player.getItemInHand(hand);
        if (harvest == null || !stack.is(harvest.tool()) || harvest.onlyFemales() && !dinosaur.isFemale()) {
            return false;
        }
        if (!isReady()) {
            player.displayClientMessage(dinosaur.growth().isAdult() ? Component.translatable("harvest.dinomod.pause", dinosaur.getName(), Mth.ceil((float) pause / TICKS_PER_MINUTE))
                : Component.translatable("harvest.dinomod.too_young", dinosaur.getName()), true);
            return true;
        }
        setPause(harvest.pause());
        dinosaur.playSound(harvest.sound(), 1.0F, 1.0F);
        dinosaur.animate(DinosaurAction.SHAKE);
        ItemStack yield = harvest.yield().apply(dinosaur);
        if (stack.isDamageableItem()) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(hand));
            player.getInventory().placeItemBackInInventory(yield);
        } else {
            player.setItemInHand(hand, ItemUtils.createFilledResult(stack, player, yield));
        }
        return true;
    }

    /** Runs on the server. */
    void tick() {
        if (pause > 0) {
            boolean faster = dinosaur.tickCount % 2 == 0 && dinosaur.harvest() != null && dinosaur.harvest().needsFood() && dinosaur.food().share() >= WELL_FED;
            setPause(Math.max(pause - (faster ? 2 : 1), 0));
        }
    }

    private void setPause(int ticks) {
        pause = ticks;
        dinosaur.setHarvested(ticks > 0);
    }

    void save(CompoundTag tag) {
        if (pause > 0) {
            tag.putInt(TAG, pause);
        }
    }

    void load(CompoundTag tag) {
        setPause(tag.getInt(TAG));
    }
}
