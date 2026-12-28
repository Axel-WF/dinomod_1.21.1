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
    /** Plants under water behind which nobody finds a diver, and between which young ones hide. */
    public static final TagKey<Block> HIDES_DIVERS = TagKey.create(Registries.BLOCK, DinoMod.id("hides_divers"));

    /** Whoever has no blood to lose. */
    public static final TagKey<EntityType<?>> BLOODLESS = TagKey.create(Registries.ENTITY_TYPE, DinoMod.id("bloodless"));

    /** Natural ground, where wild dinosaurs appear. */
    public static final TagKey<Block> DINOSAURS_APPEAR_ON = TagKey.create(Registries.BLOCK, DinoMod.id("dinosaurs_appear_on"));
    /** Dark caves have these floors. What players build with is not among them. */
    public static final TagKey<Block> CAVE_DINOSAURS_APPEAR_ON = TagKey.create(Registries.BLOCK, DinoMod.id("cave_dinosaurs_appear_on"));

    /** Where a scorpion buries itself. */
    public static final TagKey<Block> SCORPIONS_DIG_INTO = TagKey.create(Registries.BLOCK, DinoMod.id("scorpions_dig_into"));

    /** Beaches, where turtles bury their eggs. They only leave tracks on this. */
    public static final TagKey<Block> TURTLES_NEST_IN = TagKey.create(Registries.BLOCK, DinoMod.id("turtles_nest_in"));

    /** What there is in land where nobody has built anything. Nobody digs next to anything else. */
    /** What insects of the water like to fly over. */
    public static final TagKey<Block> WATERSIDE = TagKey.create(Registries.BLOCK, DinoMod.id("waterside"));
    public static final TagKey<Block> NATURAL = TagKey.create(Registries.BLOCK, DinoMod.id("natural"));
    /** What players put into a pit without giving it up, like torches. */
    public static final TagKey<Block> PIT_FITTINGS = TagKey.create(Registries.BLOCK, DinoMod.id("pit_fittings"));

    /** Whoever does not run from hunters, so that even the smallest ones dare to attack it. */
    public static final TagKey<EntityType<?>> EASY_PREY = TagKey.create(Registries.ENTITY_TYPE, DinoMod.id("easy_prey"));

    /** What swimmers catch on the way and swallow whole. Vanilla's fish and those of other mods count without being in here. */
    public static final TagKey<EntityType<?>> FISH = TagKey.create(Registries.ENTITY_TYPE, DinoMod.id("fish"));

    /** They leap out of the water without a rider, so there is a place for a picture of that in the compendium. */
    public static final TagKey<EntityType<?>> LEAPS_BY_ITSELF = TagKey.create(Registries.ENTITY_TYPE, DinoMod.id("leaps_by_itself"));

    /** Glass that a dinosaur from the size of a raptor on breaks to get at somebody. That of the zoo is not among it. */
    public static final TagKey<Block> SMASHED_BY_DINOSAURS = TagKey.create(Registries.BLOCK, DinoMod.id("smashed_by_dinosaurs"));
    /** What dinosaurs see through although it is solid. */
    /** Blocks that grow like that. Water with mostly these around it is no {@link net.axelwf.dinomod.zoo.Tank}. */
    public static final TagKey<Block> NATURAL_GROUND = TagKey.create(Registries.BLOCK, DinoMod.id("natural_ground"));
    public static final TagKey<Block> SEEN_THROUGH = TagKey.create(Registries.BLOCK, DinoMod.id("seen_through"));

    /** Fences that no dinosaur steps or jumps onto by itself, however big it is. */
    public static final TagKey<Block> NOT_STEPPED_ON = TagKey.create(Registries.BLOCK, DinoMod.id("not_stepped_on"));

    private ModTags() {
    }
}
