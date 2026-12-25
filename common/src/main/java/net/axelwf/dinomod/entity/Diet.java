package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.DinoMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What a species eats.
 *
 * @param favorites count as a whole meal
 * @param foods count as half a meal
 * @param mealsToTame whole meals until it trusts whoever feeds it while it is knocked out, or 0 if it never does
 * @param grazes whether it lives on grass. Everyone else fills up on what they kill
 */
public record Diet(TagKey<Item> favorites, TagKey<Item> foods, int mealsToTame, boolean grazes) {
    private static final float OTHER_FOOD_VALUE = 0.5F;

    /** Reads the item tags {@code dinomod:<species>_favorites} and {@code dinomod:<species>_foods}. */
    public static Diet of(String species, int mealsToTame, boolean grazes) {
        return new Diet(favorites(species), tag(species + "_foods"), mealsToTame, grazes);
    }

    /** For clients, which know the tags but not what a species does with them. */
    public static TagKey<Item> favorites(String species) {
        return tag(species + "_favorites");
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, DinoMod.id(name));
    }

    /** In whole meals, 0 for anything it does not eat. */
    public float value(ItemStack stack) {
        return stack.is(favorites) ? 1.0F : stack.is(foods) ? OTHER_FOOD_VALUE : 0.0F;
    }
}
