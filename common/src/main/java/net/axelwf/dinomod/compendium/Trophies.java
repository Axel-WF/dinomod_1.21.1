package net.axelwf.dinomod.compendium;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.registry.ModEntityTypes;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What some species leave behind. Which items those are is said by the item tags {@code dinomod:trophies/<group>}, in the order of the book. Each is named like its species. */
public enum Trophies {
    TEETH,
    CLAWS,
    CURIOUS,
    HORNS;

    /** Of all groups. */
    public static final TagKey<Item> ALL = tag("trophies");

    private final TagKey<Item> items = tag("trophies/" + key());

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, DinoMod.id(name));
    }

    public String key() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** Known on both sides. */
    public List<Item> items() {
        List<Item> all = new ArrayList<>();
        for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(items)) {
            all.add(item.value());
        }
        return all;
    }

    /** Whose trophy that is, or null if it is none. */
    public static @Nullable EntityType<?> species(ItemStack stack) {
        return stack.is(ALL) ? species(stack.getItem()) : null;
    }

    public static @Nullable EntityType<?> species(Item trophy) {
        String name = BuiltInRegistries.ITEM.getKey(trophy).getPath();
        return ModEntityTypes.dinosaurs().stream().filter(type -> name.startsWith(type.getId().getPath() + "_")).map(type -> (EntityType<?>) type.get()).findFirst().orElse(null);
    }

    /** What this species leaves, or null. */
    public static @Nullable Item of(EntityType<?> species) {
        String start = BuiltInRegistries.ENTITY_TYPE.getKey(species).getPath() + "_";
        for (Holder<Item> item : BuiltInRegistries.ITEM.getTagOrEmpty(ALL)) {
            if (BuiltInRegistries.ITEM.getKey(item.value()).getPath().startsWith(start)) {
                return item.value();
            }
        }
        return null;
    }
}
