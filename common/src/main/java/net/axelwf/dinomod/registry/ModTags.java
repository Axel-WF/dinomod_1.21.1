package net.axelwf.dinomod.registry;

import net.axelwf.dinomod.DinoMod;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

public final class ModTags {
    /** What covers an egg for a night. */
    public static final TagKey<Item> STRAW = TagKey.create(Registries.ITEM, DinoMod.id("straw"));
    /** Fires, as long as they burn. */
    public static final TagKey<Block> WARMS_EGGS = TagKey.create(Registries.BLOCK, DinoMod.id("warms_eggs"));
    public static final TagKey<Block> COOLS_EGGS = TagKey.create(Registries.BLOCK, DinoMod.id("cools_eggs"));

    /** Whoever has no blood to lose. */
    public static final TagKey<EntityType<?>> BLOODLESS = TagKey.create(Registries.ENTITY_TYPE, DinoMod.id("bloodless"));

    private ModTags() {
    }
}
