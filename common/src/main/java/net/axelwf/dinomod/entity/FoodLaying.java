package net.axelwf.dinomod.entity;

import net.minecraft.nbt.CompoundTag;

/** Lays eggs to eat. {@link FoodEggs} says which ones and how often. Those with a baby inside come from {@link Breeding}. On the server only. */
public final class FoodLaying {
    /** It sits down this long before, in ticks. */
    private static final int BROODING = 80;
    private static final String TAG = "NextFoodEgg";

    private final DinosaurEntity dinosaur;
    /** Ticks until the next one, or 0 before the first. */
    private int left;

    FoodLaying(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Whether there is about to be an egg. */
    public boolean isBrooding() {
        return left > 0 && left < BROODING && isPossible();
    }

    private boolean isPossible() {
        return dinosaur.foodEggs() != null && dinosaur.isFemale() && dinosaur.isAlive() && dinosaur.growth().isAdult() && !dinosaur.isKnockedOut() && !dinosaur.isBundled() && !dinosaur.food().isWeak();
    }

    void tick() {
        FoodEggs eggs = dinosaur.foodEggs();
        if (eggs == null || !isPossible()) {
            return;
        }
        if (left > 0 && --left == 0) {
            dinosaur.spawnAtLocation(eggs.egg().get());
            dinosaur.playSound(eggs.sound(), 1.0F, dinosaur.getVoicePitch());
        }
        if (left == 0) {
            left = dinosaur.getRandom().nextIntBetweenInclusive(eggs.shortest(), eggs.longest());
        }
    }

    void save(CompoundTag tag) {
        if (left > 0) {
            tag.putInt(TAG, left);
        }
    }

    void load(CompoundTag tag) {
        left = tag.getInt(TAG);
    }
}
