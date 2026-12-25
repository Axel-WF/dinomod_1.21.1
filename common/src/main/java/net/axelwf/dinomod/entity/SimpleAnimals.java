package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.look;
import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Vector3f;

/** Every {@link SimpleAnimal}. A new one is one more entry here, its model with textures and animations, and a line in {@code world/simple_animals.py}. */
public final class SimpleAnimals {
    /** Wild cattle. The bulls are bigger, nearly black and have a hump, the cows give milk. */
    public static final SimpleAnimal AUROCHS = aurochs();
    /** Hops on two long legs and has a nose like a small trunk. */
    private static final SimpleAnimal LEPTICTIDIUM = leptictidium();
    /** Looks like a giant squirrel. */
    private static final SimpleAnimal AILURAVUS = ailuravus();
    /** A lizard with a crest that runs away on two legs. */
    private static final SimpleAnimal GEISELTALIELLUS = geiseltaliellus();

    public static final List<SimpleAnimal> ALL = List.of(AUROCHS, LEPTICTIDIUM, AILURAVUS, GEISELTALIELLUS);
    private static final Map<String, SimpleAnimal> BY_NAME = ALL.stream().collect(Collectors.toMap(SimpleAnimal::name, Function.identity()));

    private SimpleAnimals() {
    }

    static SimpleAnimal of(EntityType<?> type) {
        return BY_NAME.get(BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath());
    }

    private static SimpleAnimal aurochs() {
        float scale = 0.7F;
        float cow = 0.62F;
        float height = 3.0F / scale;
        return new SimpleAnimal.Builder("aurochs", scale)
            .box(1.7F, 2.9F, 2.25F, 4.0F)
            .strides(1.9F, 6.4F, 1.7F)
            .moves(0.17, 2.35F, 8.0F)
            .jumps(1.4F / scale)
            .body(1.13F, 1.64F, 33.0F)
            .life(45.0, 220.0F, 12.0F)
            .young(new Gestation(45, 0.05F), 60, 0.34F / cow,
                new NewbornShape.Parts(Map.of("head", 1.22F, "ear", 1.5F, "eye", 1.75F, "eyelid", 1.75F, "neck_lower", 0.86F, "horn_1", 0.22F, "thigh", 1.06F, "arm", 1.077F, "tail_1", 0.78F)))
            .trusts(5, 60)
            // Coat, muzzle, dark parts, stripe on the back, eyes, hoofs. The cow's first.
            .colors(ColorPalette.bySex(List.of(
                natural(new ColorPalette.Pair(look(RUST, CREAM, UMBER, TAN, WALNUT, BASALT), look(CHARCOAL, ASH, BLACK, DUNE, WALNUT, BASALT)), 50),
                natural(new ColorPalette.Pair(look(CHESTNUT, DUNE, UMBER, DUNE, WALNUT, BASALT), look(UMBER, DUNE, BLACK, FAWN, WALNUT, BASALT)), 30),
                natural(new ColorPalette.Pair(look(FAWN, IVORY, BROWN, CREAM, WALNUT, BASALT), look(WALNUT, DUNE, BLACK, DUNE, WALNUT, BASALT)), 16),
                natural(new ColorPalette.Pair(look(IVORY, UMBER, DUNE, IVORY, WALNUT, BASALT), look(WHITE, CHARCOAL, ASH, WHITE, WALNUT, BASALT)), 4))))
            .sexes(new Sexes(
                new Sexes.Look(Map.of(), 1.0F, List.of("udder"), Map.of(), Attacks.UPPERCUTS, false, null),
                new Sexes.Look(Map.of(Attributes.SCALE, (double) (cow / scale), Attributes.MAX_HEALTH, 0.8, Attributes.ATTACK_DAMAGE, 0.7), 1.0F, List.of("hump"),
                    Map.of("neck_lower", 0.92F, "head", 0.93F, "horn_1", 0.68F), Attacks.UPPERCUTS, false, null), 0.5F))
            .hits(HitRegion.HORN, "horn_*")
            .sounds(new DinosaurSounds(
                new Sound(SoundEvents.COW_STEP, 0.3F, 0.8F),
                new Sound(SoundEvents.GENERIC_SWIM, 0.4F, 0.9F),
                new Sound(SoundEvents.HORSE_BREATHE, 0.8F, 0.8F),
                new Sound(SoundEvents.COW_AMBIENT, 2.0F, 0.6F),
                new Sound(SoundEvents.PLAYER_ATTACK_SWEEP, 1.2F, 0.8F),
                new Sound(SoundEvents.HORSE_EAT, 0.8F, 0.9F),
                new Sound(SoundEvents.COW_HURT, 1.5F, 0.6F),
                new Sound(SoundEvents.HOSTILE_BIG_FALL, 1.6F, 0.8F),
                new Sound(SoundEvents.COW_AMBIENT, 1.5F, 0.7F),
                new Sound(SoundEvents.HORSE_BREATHE, 1.8F, 0.6F)),
                new SimpleAnimal.Voice(SoundEvents.COW_AMBIENT, SoundEvents.COW_HURT, SoundEvents.COW_DEATH, 0.7F))
            .spawnEgg(0x2A2A2E, 0xA8502E)
            .fights(Attacks.UPPERCUTS, new SimpleAnimal.Fight(7.0, new HuntGoal.Reach(1.8F, 3.8F), height))
            .carries(new Mount("torso", new Vector3f(0.0F, 43.2F, 3.0F), 1.3F, 2.35F, new Mount.BiteArea(0.8F / scale, 3.2F / scale, 2.8F / scale, height, 1.2F / scale), height, 1.6F, 6.0F / scale), 200.0F)
            .gives(Harvest.ofFemales(Items.BUCKET, () -> new ItemStack(Items.MILK_BUCKET), 60 * 20, SoundEvents.COW_MILK))
            .build();
    }

    private static SimpleAnimal leptictidium() {
        return new SimpleAnimal.Builder("leptictidium", 0.45F)
            .box(0.89F, 1.07F, 0.75F, 1.5F)
            .strides(0.94F, 2.27F, 0.9F)
            .moves(0.158, 2.05F, 16.0F)
            .body(0.14F, 0.6F, 7.5F)
            .life(5.0, 15.0F, 1.0F)
            .young(new Gestation(15, 0.3F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.45F, "eye", 1.5F, "eyelid", 1.5F, "ear", 1.2F, "neck_lower", 0.9F, "thigh", 0.85F, "arm", 0.9F, "tail_1", 0.7F)))
            .trusts(3, 20)
            // Coat, belly, back and ears, bare skin, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(FAWN, IVORY, WALNUT, DUNE, AMBER), 45),
                natural(look(CHESTNUT, IVORY, UMBER, TAN, AMBER), 27),
                natural(look(GREY, WHITE, CHARCOAL, DUNE, AMBER), 23),
                natural(look(WALNUT, TAN, BLACK, BROWN, HONEY), 5))))
            .hits(HitRegion.HEAD, "trunk*")
            .sounds(SoundEvents.RABBIT_JUMP, new SimpleAnimal.Voice(SoundEvents.RABBIT_AMBIENT, SoundEvents.RABBIT_HURT, SoundEvents.RABBIT_DEATH, 0.8F))
            .spawnEgg(0xA8844E, 0x4A3226)
            .build();
    }

    private static SimpleAnimal ailuravus() {
        return new SimpleAnimal.Builder("ailuravus", 0.5F)
            .box(0.9F, 0.9F, 0.57F, 1.4F)
            .strides(0.6F, 1.56F, 0.9F)
            .moves(0.15, 2.05F, 16.0F)
            .body(0.19F, 0.52F, 5.5F)
            .life(7.0, 20.0F, 1.0F)
            .young(new Gestation(15, 0.3F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.4F, "eye", 1.5F, "eyelid", 1.5F, "neck_lower", 0.9F, "thigh", 0.85F, "arm", 0.86F, "tail_1", 0.6F)))
            .trusts(3, 20)
            // Coat, belly and muzzle, back and paws, tail, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(CHESTNUT, CREAM, UMBER, ORANGE, AMBER), 45),
                natural(look(GREY, WHITE, CHARCOAL, SLATE, AMBER), 23),
                natural(look(UMBER, FAWN, BLACK, CHARCOAL, AMBER), 22),
                natural(look(FAWN, IVORY, WALNUT, CHESTNUT, HONEY), 10))))
            .sounds(SoundEvents.WOLF_STEP, new SimpleAnimal.Voice(SoundEvents.FOX_SNIFF, SoundEvents.FOX_HURT, SoundEvents.FOX_DEATH, 1.6F))
            .spawnEgg(0x7A4630, 0xD0682A)
            .build();
    }

    private static SimpleAnimal geiseltaliellus() {
        return new SimpleAnimal.Builder("geiseltaliellus", 0.5F)
            .box(0.8F, 0.8F, 0.49F, 1.4F)
            .strides(0.55F, 1.71F, 1.0F)
            .moves(0.145, 2.3F, 18.0F)
            .body(0.19F, 0.36F, 4.6F)
            .life(4.0, 12.0F, 1.0F)
            .young(new EggTraits(EggTraits.Size.SMALL, 15, 50.0F, 0.6F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.35F, "eye", 1.7F, "eyelid", 1.7F, "neck_lower", 0.9F, "thigh", 0.85F, "arm", 0.88F, "crest", 0.7F, "tail_1", 0.8F)))
            .trusts(2, 20)
            // Skin, belly, bands, crest, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(GREEN, CREAM, FOREST, ORANGE, YELLOW), 45),
                natural(look(MOSS, CREAM, SOOT, RUST, AMBER), 30),
                natural(look(BROWN, TAN, UMBER, GOLD, AMBER), 20),
                natural(look(TEAL, CREAM, NAVY, CORAL, ORANGE), 5))))
            .sounds(SoundEvents.CHICKEN_STEP, new SimpleAnimal.Voice(SoundEvents.TURTLE_AMBIENT_LAND, SoundEvents.TURTLE_HURT, SoundEvents.TURTLE_DEATH, 1.7F))
            .spawnEgg(0x3F7A2E, 0xC8602A)
            .build();
    }
}
