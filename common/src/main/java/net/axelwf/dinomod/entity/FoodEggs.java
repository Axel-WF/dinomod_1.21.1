package net.axelwf.dinomod.entity;

import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;

/**
 * Eggs that a grown female lays now and then without a mate, see {@link FoodLaying}. Nothing hatches from them.
 *
 * @param egg what lies there then
 * @param shortest ticks between two of them
 * @param longest the same at most
 */
public record FoodEggs(Supplier<? extends Item> egg, int shortest, int longest, SoundEvent sound) {
}
