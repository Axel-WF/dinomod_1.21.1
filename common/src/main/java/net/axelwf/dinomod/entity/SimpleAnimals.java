package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.look;
import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.axelwf.dinomod.animation.NewbornShape;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSounds.Sound;
import net.axelwf.dinomod.entity.Sexes.Look;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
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
    /** A pig with two tusks and a beak, that digs and hits back. */
    private static final SimpleAnimal LYSTROSAURUS = lystrosaurus();
    /** A gopher with two horns on its nose. It hits back as well. */
    private static final SimpleAnimal CERATOGAULUS = ceratogaulus();
    /** A small goat with wool. */
    private static final SimpleAnimal MYOTRAGUS = myotragus();
    /** A giant rabbit, white where it snows. */
    private static final SimpleAnimal NURALAGUS = nuralagus();
    /** A lizard with a beak that loves the sun. */
    private static final SimpleAnimal PRIOSPHENODON = priosphenodon();
    /** Lies on the bottom of rivers with its head like a boomerang. */
    private static final SimpleAnimal DIPLOCAULUS = diplocaulus();
    /** The small fish that everybody eats, in shoals. */
    private static final SimpleAnimal LEPTOLEPIS = leptolepis();
    /** A fish without a jaw that digs in the ground of rivers with its horseshoe of a head. */
    private static final SimpleAnimal CEPHALASPIS = cephalaspis();
    /** A trilobite with a trident on its head. It rolls up when something hurts it. */
    private static final SimpleAnimal WALLISEROPS = walliserops();
    /** A dragonfly as big as a crow, close to the water. */
    private static final SimpleAnimal MEGANEURA = meganeura();
    /** Looks like a butterfly with eyes on its wings, long before there were any. */
    private static final SimpleAnimal KALLIGRAMMA = kalligramma();
    /** An ammonite. It swims backwards, with its shell first. */
    private static final SimpleAnimal DACTYLIOCERAS = dactylioceras();
    /** A belemnite, a squid with a pointed shell inside. It leaves ink behind when it gets away. */
    private static final SimpleAnimal PASSALOTEUTHIS = passaloteuthis();
    /** A sea scorpion. It walks on the ground of rivers, rows with two paddles, and pinches back. */
    private static final SimpleAnimal EURYPTERUS = eurypterus();
    /** A firefly. Its tail blinks by night, and by day it sits in the grass. */
    private static final SimpleAnimal PROTOLUCIOLA = protoluciola();
    /** The first bird with a beak. A flock flies up into the trees when somebody comes too close. */
    private static final SimpleAnimal CONFUCIUSORNIS = confuciusornis();
    /** A small shark. The males have an anvil full of teeth on their backs. */
    private static final SimpleAnimal STETHACANTHUS = stethacanthus();
    /** A fluffy pterosaur as small as a bat. It hunts insects by night and hangs on trunks by day. */
    private static final SimpleAnimal ANUROGNATHUS = anurognathus();
    /** The hunter of the first seas, with two spiny arms and a row of flaps that wave. */
    private static final SimpleAnimal ANOMALOCARIS = anomalocaris();
    /** A coelacanth. It lives deep down and hangs in the water with its head to the ground. */
    private static final SimpleAnimal MACROPOMA = macropoma();
    /** A giant ant. The workers walk in lines, and the few queens have wings. */
    private static final SimpleAnimal TITANOMYRMA = titanomyrma();
    /** A round toad with a mouth as wide as its body. It bites back. */
    private static final SimpleAnimal BEELZEBUFO = beelzebufo();
    /** A millipede as long as a wolf and a half. It rolls up when something hurts it. */
    private static final SimpleAnimal ARTHROPLEURA = arthropleura();
    /** A turtle with a spiny neck. It pulls everything into its shell when something hurts it. */
    private static final SimpleAnimal PROGANOCHELYS = proganochelys();
    /** A small swimmer with a long neck. Groups of them lie on the beach in the sun. */
    private static final SimpleAnimal KEICHOUSAURUS = keichousaurus();
    /** Five eyes, and a trunk with a claw that feeds it. It hovers over the ground of cold seas. */
    private static final SimpleAnimal OPABINIA = opabinia();
    /** A hairy hedgehog without spines, with a long face. It bites back. */
    private static final SimpleAnimal DEINOGALERIX = deinogalerix();

    public static final List<SimpleAnimal> ALL = List.of(AUROCHS, LEPTICTIDIUM, AILURAVUS, GEISELTALIELLUS, LYSTROSAURUS, CERATOGAULUS, MYOTRAGUS, NURALAGUS, PRIOSPHENODON, DIPLOCAULUS, LEPTOLEPIS, CEPHALASPIS, WALLISEROPS, MEGANEURA, KALLIGRAMMA, DACTYLIOCERAS, PASSALOTEUTHIS, EURYPTERUS, PROTOLUCIOLA, CONFUCIUSORNIS, STETHACANTHUS, ANUROGNATHUS, ANOMALOCARIS, MACROPOMA, TITANOMYRMA, BEELZEBUFO, ARTHROPLEURA, PROGANOCHELYS, KEICHOUSAURUS, OPABINIA, DEINOGALERIX);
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
            // Coat, muzzle, dark parts, stripe on the back, eyes, hoofs. Those of the cows, and what the bulls have instead.
            .colors(ColorPalette.oneOf(List.of(
                natural(look(RUST, CREAM, UMBER, TAN, WALNUT, BASALT), 50),
                natural(look(CHESTNUT, DUNE, UMBER, DUNE, WALNUT, BASALT), 30),
                natural(look(FAWN, IVORY, BROWN, CREAM, WALNUT, BASALT), 16),
                natural(look(IVORY, UMBER, DUNE, IVORY, WALNUT, BASALT), 4)))
                .his(1, RUST, CHARCOAL, CHESTNUT, UMBER, FAWN, WALNUT, IVORY, WHITE)
                .his(2, CREAM, ASH, DUNE, DUNE, IVORY, CREAM, UMBER, CHARCOAL)
                .his(3, UMBER, BLACK, BROWN, SOOT, DUNE, ASH)
                .his(4, TAN, DUNE, DUNE, FAWN, CREAM, SAND, IVORY, WHITE))
            .sexes(Sexes.of(Look.SAME.without("udder"),
                Look.scaled(cow / scale).with(Attributes.MAX_HEALTH, 0.8).with(Attributes.ATTACK_DAMAGE, 0.7).without("hump").sizes(Map.of("neck_lower", 0.92F, "head", 0.93F, "horn_1", 0.68F))))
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
            .gives(Harvest.ofFemales(Items.BUCKET, mother -> new ItemStack(Items.MILK_BUCKET), 60 * 20, SoundEvents.COW_MILK))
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
                natural(look(TEAL, CREAM, NAVY, CORAL, ORANGE), 5))).hers(4, ORANGE, OLIVE, RUST, WALNUT, GOLD, TAN, CORAL, STEEL))
            .sexes(Sexes.of(Look.SAME, Look.scaled(0.92).sizes(Map.of("crest", 0.55F))))
            .sounds(SoundEvents.CHICKEN_STEP, new SimpleAnimal.Voice(SoundEvents.TURTLE_AMBIENT_LAND, SoundEvents.TURTLE_HURT, SoundEvents.TURTLE_DEATH, 1.7F))
            .spawnEgg(0x3F7A2E, 0xC8602A)
            .build();
    }

    private static SimpleAnimal lystrosaurus() {
        return new SimpleAnimal.Builder("lystrosaurus", 0.6F)
            .box(1.25F, 1.08F, 0.88F, 1.8F)
            .strides(0.49F, 1.3F, 0.8F)
            .moves(0.143, 1.97F, 12.0F)
            .body(0.43F, 1.08F, 8.5F)
            .life(12.0, 35.0F, 1.5F)
            .young(new Gestation(20, 0.3F), 25, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.3F, "eye", 1.5F, "eyelid", 1.5F, "tusk", 0.4F)))
            .trusts(3, 30)
            // Hide, belly and face, bristles, beak and claws, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(TAN, IVORY, UMBER, BASALT, AMBER), 45),
                natural(look(FAWN, IVORY, WALNUT, UMBER, AMBER), 30),
                natural(look(RUST, DUNE, UMBER, CHARCOAL, HONEY), 20),
                natural(look(GREY, ASH, CHARCOAL, CHARCOAL, RUST), 5))))
            .sexes(Sexes.of(Look.SAME, Look.scaled(0.93).sizes(Map.of("tusk", 0.6F))))
            .hits(HitRegion.HEAD, "snout", "beak")
            .hits(HitRegion.HORN, "tusk")
            .fights(Attacks.uppercuts(0.15F), new SimpleAnimal.Fight(3.0, new HuntGoal.Reach(0.4F, 1.9F), 1.2F))
            .sounds(SoundEvents.PIG_STEP, new SimpleAnimal.Voice(SoundEvents.PIG_AMBIENT, SoundEvents.PIG_HURT, SoundEvents.PIG_DEATH, 0.8F))
            .spawnEgg(0xA08468, 0x4A3224)
            .build();
    }

    private static SimpleAnimal ceratogaulus() {
        return new SimpleAnimal.Builder("ceratogaulus", 0.45F)
            .box(0.89F, 0.89F, 0.49F, 1.4F)
            .strides(0.32F, 0.6F, 0.7F)
            .moves(0.13, 1.75F, 16.0F)
            .body(0.27F, 0.66F, 5.6F)
            .life(7.0, 20.0F, 1.0F)
            .young(new Gestation(15, 0.3F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.4F, "eye", 1.5F, "eyelid", 1.5F, "horn", 0.45F, "claws", 0.7F, "neck_lower", 0.9F)))
            .trusts(3, 20)
            // Coat, belly and muzzle, back and feet, horns and claws, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(BROWN, DUNE, UMBER, IVORY, AMBER), 45),
                natural(look(GREY, WHITE, CHARCOAL, IVORY, AMBER), 30),
                natural(look(FAWN, IVORY, WALNUT, IVORY, AMBER), 25))))
            .hits(HitRegion.HORN, "horn*")
            .fights(Attacks.uppercuts(0.25F), new SimpleAnimal.Fight(2.0, new HuntGoal.Reach(0.2F, 1.15F), 1.1F))
            .sounds(SoundEvents.WOLF_STEP, new SimpleAnimal.Voice(SoundEvents.RABBIT_AMBIENT, SoundEvents.RABBIT_HURT, SoundEvents.RABBIT_DEATH, 0.6F))
            .spawnEgg(0x6E4A32, 0xF4EBD2)
            .build();
    }

    private static SimpleAnimal myotragus() {
        return new SimpleAnimal.Builder("myotragus", 0.6F)
            .box(1.17F, 1.67F, 1.45F, 2.4F)
            .strides(0.56F, 1.02F, 0.8F)
            .moves(0.15, 1.8F, 14.0F)
            .body(0.21F, 0.84F, 12.0F)
            .life(10.0, 30.0F, 1.5F)
            .young(new Gestation(20, 0.2F), 25, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.35F, "eye", 1.4F, "eyelid", 1.4F, "horn", 0.4F, "beard", 0.4F, "neck_lower", 0.9F)))
            .trusts(3, 30)
            // Short coat, belly and muzzle, back and forelock, wool, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(BROWN, CREAM, UMBER, TAN, AMBER), 40),
                natural(look(SLATE, WHITE, CHARCOAL, ASH, AMBER), 25),
                natural(look(TAN, IVORY, WALNUT, IVORY, AMBER), 20),
                natural(look(UMBER, TAN, BLACK, WALNUT, HONEY), 15))))
            .sexes(Sexes.of(Look.SAME, Look.scaled(0.9).sizes(Map.of("horn", 0.6F))))
            .hits(HitRegion.HORN, "horn*")
            .gives(Harvest.ofWool(1, 3, 10 * 60 * 20, 4))
            .sounds(SoundEvents.GOAT_STEP, new SimpleAnimal.Voice(SoundEvents.GOAT_AMBIENT, SoundEvents.GOAT_HURT, SoundEvents.GOAT_DEATH, 1.1F))
            .spawnEgg(0xC4A27C, 0x5A3C28)
            .build();
    }

    private static SimpleAnimal nuralagus() {
        return new SimpleAnimal.Builder("nuralagus", 0.5F)
            .box(1.0F, 1.2F, 0.78F, 1.9F)
            .strides(0.43F, 0.75F, 0.7F)
            .moves(0.13, 1.8F, 14.0F)
            .body(0.3F, 0.84F, 8.0F)
            .life(7.0, 20.0F, 1.0F)
            .young(new Gestation(15, 0.4F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.4F, "eye", 1.5F, "eyelid", 1.5F, "ear", 1.05F, "neck_lower", 0.9F, "thigh", 0.85F, "arm", 0.9F)))
            .trusts(2, 20)
            // Coat, belly and feet, tips of the ears, tail, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(BROWN, DUNE, UMBER, IVORY, AMBER), 40),
                natural(look(GREY, WHITE, CHARCOAL, WHITE, AMBER), 30),
                natural(look(FAWN, IVORY, WALNUT, IVORY, AMBER), 30))).inSnow(look(WHITE, WHITE, CHARCOAL, WHITE, RUST)))
            .sounds(SoundEvents.RABBIT_JUMP, new SimpleAnimal.Voice(SoundEvents.RABBIT_AMBIENT, SoundEvents.RABBIT_HURT, SoundEvents.RABBIT_DEATH, 0.55F))
            .spawnEgg(0x8A6040, 0xF0F0EC)
            .build();
    }

    private static SimpleAnimal priosphenodon() {
        return new SimpleAnimal.Builder("priosphenodon", 0.5F)
            .box(1.0F, 0.7F, 0.46F, 1.2F)
            .strides(0.61F, 1.37F, 1.0F)
            .moves(0.135, 2.1F, 16.0F)
            .body(0.33F, 0.46F, 4.4F)
            .life(7.0, 20.0F, 1.0F)
            .young(new EggTraits(EggTraits.Size.SMALL, 15, 25.0F, 0.6F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.35F, "eye", 1.6F, "eyelid", 1.6F, "neck_lower", 0.95F, "thigh", 0.9F, "arm", 0.92F, "tail_1", 0.8F)))
            .trusts(3, 20)
            // Coat, belly, bands, crest, eyes, beak and claws
            .colors(ColorPalette.oneOf(List.of(
                natural(look(FAWN, CREAM, BROWN, IVORY, AMBER, CREAM), 40),
                natural(look(CHESTNUT, SAND, UMBER, CREAM, GOLD, CREAM), 25),
                natural(look(OLIVE, CREAM, SOOT, BONE, AMBER, CREAM), 20),
                natural(look(GREY, ASH, CHARCOAL, WHITE, ORANGE, ASH), 15))))
            .sounds(SoundEvents.CHICKEN_STEP, new SimpleAnimal.Voice(SoundEvents.TURTLE_AMBIENT_LAND, SoundEvents.TURTLE_HURT, SoundEvents.TURTLE_DEATH, 1.2F))
            .spawnEgg(0xB98A52, 0x5E3F2C)
            .build();
    }

    private static SimpleAnimal diplocaulus() {
        return new SimpleAnimal.Builder("diplocaulus", 0.53F)
            .box(1.13F, 0.47F, 0.25F, 1.0F)
            .strides(0.34F, 0.57F, 1.5F)
            .moves(0.117, 1.35F, 12.0F)
            .body(0.31F, 0.28F, 3.4F)
            .life(6.0, 18.0F, 1.0F)
            .young(new EggTraits(EggTraits.Size.SMALL, 15, 65.0F, 0.6F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.3F, "eye", 1.5F, "eyelid", 1.5F, "thigh", 0.9F, "arm", 0.9F, "tail_1", 0.85F)))
            .trusts(3, 20)
            // Skin, belly, spots, rim of head and tail, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(BROWN, CREAM, UMBER, FAWN, AMBER), 42),
                natural(look(SWAMP, CREAM, SOOT, OLIVE, GOLD), 34),
                natural(look(BASALT, ASH, BLACK, GREY, ORANGE), 21),
                natural(look(ROSE, WHITE, ROSE, IVORY, CRIMSON), 3))))
            .hits(HitRegion.HEAD, "horn*")
            .dives(new Dive(new FreeMotion(1.0F, 2.5F, 0.5F, 4.0F, 4.0F, 2.0F, 160.0F, 120.0F), 1.5F, 0.03F, 0.14F, 0.68F, 0.34F, 1.5F, 1.0F, false))
            .sounds(SoundEvents.FROG_STEP, new SimpleAnimal.Voice(SoundEvents.FROG_AMBIENT, SoundEvents.FROG_HURT, SoundEvents.FROG_DEATH, 0.8F))
            .spawnEgg(0x7A5438, 0xC8965C)
            .build();
    }

    private static SimpleAnimal leptolepis() {
        return new SimpleAnimal.Builder("leptolepis", 0.4F)
            .box(0.75F, 0.5F, 0.23F, 1.0F)
            .strides(0.0F, 0.0F, 1.25F)
            .moves(0.15, 1.0F, 20.0F)
            .body(0.0F, 0.3F, 5.6F)
            .life(2.0, 5.0F, 0.5F)
            .young(new Gestation(10, 0.5F), 10, 0.5F,
                new NewbornShape.Parts(Map.of("head", 1.2F, "eye", 1.4F)))
            .trusts(2, 10)
            // Back, belly, shimmer, fins, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(TEAL, WHITE, ICE, STEEL, YELLOW), 60),
                natural(look(MOSS, IVORY, BONE, OLIVE, GOLD), 28),
                natural(look(NAVY, WHITE, STEEL, SLATE, WHITE), 12))))
            .dives(new Dive(new FreeMotion(1.2F, 3.5F, 0.4F, 8.0F, 6.0F, 2.0F, 220.0F, 150.0F), 1.25F, 0.08F, 0.2F, 0.41F, 0.41F, 0.0F, 1.0F, true))
            .skips()
            .sounds(SoundEvents.COD_FLOP, new SimpleAnimal.Voice(SoundEvents.COD_AMBIENT, SoundEvents.COD_HURT, SoundEvents.COD_DEATH, 1.3F))
            .spawnEgg(0x2C807C, 0xDCE6E8)
            .build();
    }

    private static SimpleAnimal cephalaspis() {
        return new SimpleAnimal.Builder("cephalaspis", 0.4F)
            .box(0.7F, 0.45F, 0.2F, 0.9F)
            .strides(0.6F, 1.0F, 1.3F)
            .moves(0.12, 1.3F, 14.0F)
            .body(0.0F, 0.2F, 4.4F)
            .life(3.0, 7.0F, 0.5F)
            .young(new Gestation(10, 0.5F), 12, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.2F, "eye", 1.35F, "eyelid", 1.35F, "tail_1", 0.9F)))
            .trusts(2, 10)
            // Shield, rim and belly, bands, fins, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(CHESTNUT, WHEAT, WALNUT, ORANGE, GOLD), 45),
                natural(look(STEEL, ASH, SLATE, CORAL, YELLOW), 35),
                natural(look(MOSS, BONE, FOREST, OCHRE, AMBER), 20))))
            .hits(HitRegion.HEAD, "horn*")
            .dives(new Dive(new FreeMotion(0.7F, 2.5F, 0.4F, 5.0F, 5.0F, 2.0F, 180.0F, 130.0F), 1.3F, 0.02F, 0.15F, 0.5F, 0.39F, 0.0F, 1.0F, true))
            .crawls()
            .sounds(SoundEvents.COD_FLOP, new SimpleAnimal.Voice(SoundEvents.SALMON_AMBIENT, SoundEvents.SALMON_HURT, SoundEvents.SALMON_DEATH, 0.8F))
            .spawnEgg(0x945A3C, 0xECCC9E)
            .build();
    }

    private static SimpleAnimal walliserops() {
        return new SimpleAnimal.Builder("walliserops", 0.4F)
            .box(0.85F, 0.5F, 0.26F, 1.0F)
            .strides(0.5F, 0.88F, 0.5F)
            .moves(0.09, 1.7F, 10.0F)
            .body(0.0F, 0.6F, 5.0F)
            .life(5.0, 12.0F, 0.5F)
            .young(new Gestation(10, 0.5F), 15, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.2F, "eye", 1.4F, "trident", 0.5F, "horn", 0.6F)))
            .trusts(2, 15)
            // Shell, legs and belly, seams, spines and trident, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(CHESTNUT, DUNE, UMBER, AMBER, ICE), 45),
                natural(look(ABYSS, SAND, NAVY, CORAL, YELLOW), 28),
                natural(look(BASALT, ASH, CHARCOAL, BONE, ICE), 22),
                natural(look(VIOLET, ROSE, NAVY, GOLD, YELLOW), 5))))
            .sexes(Sexes.of(Look.SAME, Look.scaled(0.95).sizes(Map.of("trident", 0.6F))))
            .hits(HitRegion.HEAD, "eye")
            .hits(HitRegion.BODY, "rib_*")
            .hits(HitRegion.HORN, "trident*", "tine", "cheek")
            .dives(new Dive(new FreeMotion(0.35F, 1.0F, 0.2F, 3.0F, 4.0F, 3.0F, 160.0F, 90.0F), 0.5F, 0.06F, 0.2F, 0.96F, 0.54F, 0.0F, 1.0F, true))
            .crawls()
            .shelters()
            .sounds(SoundEvents.SILVERFISH_STEP, new SimpleAnimal.Voice(SoundEvents.SILVERFISH_STEP, SoundEvents.SILVERFISH_HURT, SoundEvents.SILVERFISH_DEATH, 1.6F))
            .spawnEgg(0x7A4A30, 0xDE9C2C)
            .build();
    }

    private static SimpleAnimal meganeura() {
        return new SimpleAnimal.Builder("meganeura", 0.4F)
            .box(0.87F, 0.55F, 0.25F, 1.25F)
            .strides(0.16F, 0.22F, 0.5F)
            .moves(0.08, 1.6F, 20.0F)
            .body(0.1F, 0.12F, 3.2F)
            .tiny(3.0)
            .young(new Gestation(10, 0.5F), 10, 0.5F,
                new NewbornShape.Parts(Map.of("head", 1.3F, "tail_1", 0.8F)))
            .trusts(2, 10)
            // Body, stripes and face, veins of the wings, their roots and tips, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(TEAL, YELLOW, ICE, AMBER, GREEN), 45),
                natural(look(RUST, SAND, IVORY, HONEY, CRIMSON), 30),
                natural(look(NAVY, ICE, ASH, STEEL, BLUE), 25))))
            .hits(HitRegion.LEG, "leg_*")
            // Darts, and stands in the air in between
            .flits(new Flit(new FreeMotion(3.0F, 7.0F, 1.5F, 14.0F, 14.0F, 4.0F, 400.0F, 300.0F), 1.0, 3.5, 6.0, 40, 0.0F, 45, 20, false, Set.of(Flit.Spot.PLANT, Flit.Spot.GROUND), ModTags.WATERSIDE, false))
            .sounds(SoundEvents.SPIDER_STEP, new SimpleAnimal.Voice(SoundEvents.BEE_LOOP, SoundEvents.SILVERFISH_HURT, SoundEvents.SILVERFISH_DEATH, 0.7F))
            .spawnEgg(0x1F7A72, 0xE8C040)
            .build();
    }

    private static SimpleAnimal kalligramma() {
        return new SimpleAnimal.Builder("kalligramma", 0.4F)
            .box(0.75F, 0.62F, 0.25F, 1.25F)
            .strides(0.17F, 0.22F, 0.4F)
            .moves(0.06, 1.5F, 20.0F)
            .body(0.07F, 0.11F, 2.7F)
            .tiny(2.0)
            .young(new Gestation(10, 0.5F), 10, 0.5F,
                new NewbornShape.Parts(Map.of("head", 1.3F, "tail_1", 0.85F)))
            .trusts(2, 10)
            // Fur, wings, their rims with legs and feelers, rings of the eye spots, and what is in them
            .colors(ColorPalette.oneOf(List.of(
                natural(look(BROWN, FAWN, UMBER, CREAM, TEAL), 40),
                natural(look(ASH, ORANGE, CHARCOAL, WHITE, CRIMSON), 30),
                natural(look(TAN, IVORY, CHESTNUT, AMBER, NAVY), 20),
                natural(look(CHARCOAL, VIOLET, BLACK, ICE, BLUE), 10))))
            .hits(HitRegion.LEG, "leg_*")
            // From flower to flower, never quite straight
            .flits(new Flit(new FreeMotion(1.4F, 3.5F, 0.6F, 5.0F, 5.0F, 3.0F, 240.0F, 160.0F), 0.4, 2.0, 5.0, 0, 30.0F, 25, 25, false, Set.of(Flit.Spot.PLANT), BlockTags.FLOWERS, false))
            .sounds(SoundEvents.SPIDER_STEP, new SimpleAnimal.Voice(SoundEvents.EMPTY, SoundEvents.SILVERFISH_HURT, SoundEvents.SILVERFISH_DEATH, 1.6F))
            .spawnEgg(0xC8965A, 0x2C9A94)
            .build();
    }

    private static SimpleAnimal dactylioceras() {
        return new SimpleAnimal.Builder("dactylioceras", 0.4F)
            .box(1.0F, 1.0F, 0.27F, 1.5F)
            .strides(0.0F, 0.0F, 0.9F)
            .moves(0.12, 1.0F, 14.0F)
            .body(0.0F, 0.6F, 13.7F)
            .life(5.0, 14.0F, 0.5F)
            .young(new Gestation(10, 0.5F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.25F, "eye", 1.3F)))
            .trusts(2, 15)
            // Shell, funnel and tips of the arms, bands, head and arms, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(FAWN, IVORY, RUST, CORAL, YELLOW), 42),
                natural(look(BONE, WHITE, SLATE, ROSE, GOLD), 28),
                natural(look(TEAL, WHEAT, NAVY, OCHRE, YELLOW), 25),
                natural(look(SLATE, ASH, GOLD, CRIMSON, WHITE), 5))))
            .hits(HitRegion.HEAD, "eye", "tentacle_*")
            .hits(HitRegion.BODY, "shell_*")
            .dives(new Dive(new FreeMotion(0.5F, 1.8F, 0.3F, 5.0F, 4.0F, 1.5F, 120.0F, 90.0F), 0.9F, 0.02F, 0.6F, 0.8F, 1.02F, 0.0F, 1.0F, true))
            .sounds(SoundEvents.COD_FLOP, new SimpleAnimal.Voice(SoundEvents.GENERIC_SWIM, SoundEvents.SQUID_HURT, SoundEvents.SQUID_DEATH, 1.6F))
            .spawnEgg(0xCC9C60, 0xD8583E)
            .build();
    }

    private static SimpleAnimal passaloteuthis() {
        return new SimpleAnimal.Builder("passaloteuthis", 0.4F)
            .box(1.0F, 0.55F, 0.25F, 1.0F)
            .strides(0.0F, 0.0F, 1.5F)
            .moves(0.15, 1.0F, 18.0F)
            .body(0.0F, 0.43F, 6.0F)
            .life(4.0, 9.0F, 0.5F)
            .young(new Gestation(10, 0.5F), 15, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.2F, "eye", 1.3F)))
            .trusts(2, 15)
            // Mantle and fins, belly and tips, blotches, head and arms, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(ROSE, IVORY, RUST, CORAL, YELLOW), 40),
                natural(look(ORANGE, WHEAT, CRIMSON, OCHRE, ICE), 28),
                natural(look(STEEL, WHITE, NAVY, VIOLET, GOLD), 27),
                natural(look(ICE, WHITE, TEAL, PINK, GOLD), 5))))
            .hits(HitRegion.HEAD, "eye", "tentacle_*")
            .hits(HitRegion.BODY, "tip_1", "tip_2")
            .dives(new Dive(new FreeMotion(1.2F, 4.0F, 0.4F, 9.0F, 6.0F, 1.5F, 200.0F, 140.0F), 1.5F, 0.09F, 0.23F, 0.83F, 0.36F, 0.0F, 1.0F, true))
            .inks()
            .sounds(SoundEvents.COD_FLOP, new SimpleAnimal.Voice(SoundEvents.SQUID_AMBIENT, SoundEvents.SQUID_HURT, SoundEvents.SQUID_DEATH, 1.7F))
            .spawnEgg(0xE8A89C, 0x96482A)
            .build();
    }

    private static SimpleAnimal eurypterus() {
        return new SimpleAnimal.Builder("eurypterus", 0.4F)
            .box(1.1F, 0.5F, 0.25F, 1.0F)
            .strides(0.45F, 0.75F, 1.4F)
            .moves(0.11, 1.6F, 14.0F)
            .body(0.0F, 0.34F, 4.4F)
            .life(7.0, 18.0F, 1.0F)
            .young(new Gestation(12, 0.4F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.2F, "eye", 1.3F, "paddle_1", 0.8F, "tail_5", 0.8F)))
            .trusts(3, 20)
            // Shell, legs and belly, seams, paddles and sting, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(SWAMP, SAND, SOOT, OCHRE, AMBER), 40),
                natural(look(BROWN, WHEAT, UMBER, ORANGE, YELLOW), 30),
                natural(look(SLATE, ASH, CHARCOAL, TEAL, ICE), 25),
                natural(look(CRIMSON, DUNE, UMBER, GOLD, YELLOW), 5))))
            .hits(HitRegion.HEAD, "claw", "eye")
            .hits(HitRegion.LEG, "leg_*", "low_*", "paddle_*")
            // It does not dry out, because it can go on land for a while
            .dives(new Dive(new FreeMotion(0.6F, 2.0F, 0.3F, 5.0F, 4.0F, 2.0F, 160.0F, 100.0F), 1.4F, 0.03F, 0.2F, 0.71F, 0.29F, 0.5F, 1.0F, false))
            .crawls()
            .fights(Attacks.NIPS, new SimpleAnimal.Fight(2.0, new HuntGoal.Reach(0.2F, 1.2F), 1.0F))
            .sounds(SoundEvents.SILVERFISH_STEP, new SimpleAnimal.Voice(SoundEvents.SILVERFISH_STEP, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH, 1.7F))
            .spawnEgg(0x6E6A4E, 0xECB66C)
            .build();
    }

    private static SimpleAnimal protoluciola() {
        return new SimpleAnimal.Builder("protoluciola", 0.4F)
            .box(0.5F, 0.3F, 0.15F, 0.87F)
            .strides(0.16F, 0.20F, 0.3F)
            .moves(0.05, 1.5F, 20.0F)
            .body(0.17F, 0.1F, 1.8F)
            .tiny(1.0)
            .young(new Gestation(5, 0.5F), 5, 0.5F,
                new NewbornShape.Parts(Map.of("head", 1.2F, "lantern", 0.8F)))
            .trusts(1, 10)
            // Wing cases, their rims and the wings, shield, lantern
            .colors(ColorPalette.oneOf(List.of(
                natural(look(CHARCOAL, SAND, RUST, FERN), 50),
                natural(look(UMBER, TAN, ORANGE, YELLOW), 35),
                natural(look(SLATE, ASH, CRIMSON, GREEN), 15))))
            .hits(HitRegion.BODY, "cover", "lantern")
            .hits(HitRegion.LEG, "leg_*")
            // Slowly, and low above the grass
            .flits(new Flit(new FreeMotion(0.5F, 2.0F, 0.4F, 3.0F, 3.0F, 2.0F, 160.0F, 100.0F), 0.4, 2.6, 4.0, 30, 12.0F, 90, 10, true, Set.of(Flit.Spot.PLANT, Flit.Spot.GROUND), null, false))
            .glows(new SimpleAnimal.Lantern(4, "lantern", 0.6F, 70))
            .sounds(SoundEvents.SPIDER_STEP, new SimpleAnimal.Voice(SoundEvents.EMPTY, SoundEvents.SILVERFISH_HURT, SoundEvents.SILVERFISH_DEATH, 2.0F))
            .spawnEgg(0x3A3A3E, 0xB8E04A)
            .build();
    }

    private static SimpleAnimal confuciusornis() {
        return new SimpleAnimal.Builder("confuciusornis", 0.4F)
            .box(0.75F, 1.0F, 0.85F, 1.4F)
            .strides(0.35F, 0.62F, 0.7F)
            .moves(0.13, 1.7F, 20.0F)
            .body(0.11F, 0.45F, 7.0F)
            .life(4.0, 8.0F, 0.5F)
            .young(new EggTraits(EggTraits.Size.SMALL, 15, 50.0F, 0.6F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.45F, "eye", 1.4F, "eyelid", 1.4F, "neck_lower", 0.9F, "wing", 0.7F, "thigh", 0.85F)))
            .trusts(2, 15)
            // Back and front edge of the wings, breast, flight feathers and ribbons, cap and ends of the ribbons, eyes, beak and legs. Those of the males
            .colors(ColorPalette.oneOf(List.of(
                natural(look(STEEL, WHITE, CHARCOAL, RUST, AMBER, BASALT), 45),
                natural(look(CHESTNUT, CREAM, UMBER, GOLD, AMBER, BASALT), 30),
                natural(look(CHARCOAL, WHITE, BLACK, WHITE, CRIMSON, BASALT), 20),
                natural(look(TEAL, IVORY, NAVY, ORANGE, YELLOW, BASALT), 5)))
                .hers(4, RUST, BROWN, GOLD, TAN, WHITE, GREY, ORANGE, STEEL))
            .sexes(Sexes.of(Look.SAME, Look.SAME.without("ribbon")))
            .hits(HitRegion.WING, "wing")
            .flits(new Flit(new FreeMotion(4.0F, 6.5F, 1.0F, 9.0F, 9.0F, 3.0F, 300.0F, 220.0F), 2.0, 6.0, 10.0, 0, 6.0F, 10, 25, false, Set.of(Flit.Spot.LEAVES), null, true))
            .sounds(SoundEvents.CHICKEN_STEP, new SimpleAnimal.Voice(SoundEvents.PARROT_AMBIENT, SoundEvents.PARROT_HURT, SoundEvents.PARROT_DEATH, 1.3F))
            .spawnEgg(0x8E9FB0, 0x96482A)
            .build();
    }

    private static SimpleAnimal stethacanthus() {
        return new SimpleAnimal.Builder("stethacanthus", 0.65F)
            .box(1.05F, 0.75F, 0.38F, 1.2F)
            .strides(0.0F, 0.0F, 2.2F)
            .moves(0.17, 1.4F, 12.0F)
            .body(0.0F, 0.3F, 8.5F)
            .life(12.0, 30.0F, 2.0F)
            .young(new Gestation(20, 0.5F), 25, 0.4F,
                new NewbornShape.Parts(Map.of("head", 1.15F, "eye", 1.4F, "anvil", 0.45F, "tail_3", 0.85F)))
            .trusts(4, 20)
            // Back, belly, saddles, anvil, eyes, fins
            .colors(ColorPalette.oneOf(List.of(
                natural(look(STEEL, WHITE, SLATE, CORAL, GOLD, SLATE), 50),
                natural(look(OLIVE, IVORY, UMBER, ORANGE, AMBER, UMBER), 30),
                natural(look(NAVY, ASH, ABYSS, YELLOW, GOLD, TEAL), 20))))
            .sexes(Sexes.of(Look.SAME.without("hen_fin"), Look.SAME.without("anvil", "brow")))
            .hits(HitRegion.BODY, "anvil")
            .dives(new Dive(new FreeMotion(1.6F, 4.5F, 0.4F, 5.0F, 5.0F, 2.0F, 140.0F, 100.0F), 2.2F, 0.13F, 0.32F, 0.84F, 0.9F, 0.0F, 1.0F, true))
            .fights(Attacks.NIPS, new SimpleAnimal.Fight(3.0, new HuntGoal.Reach(0.4F, 1.2F), 0.4F))
            .skips()
            .sounds(SoundEvents.COD_FLOP, new SimpleAnimal.Voice(SoundEvents.SALMON_AMBIENT, SoundEvents.SALMON_HURT, SoundEvents.SALMON_DEATH, 0.6F))
            .spawnEgg(0x8E9FB0, 0xF26C4E)
            .build();
    }

    private static SimpleAnimal anurognathus() {
        return new SimpleAnimal.Builder("anurognathus", 0.4F)
            .box(0.75F, 0.75F, 0.45F, 1.2F)
            .strides(0.24F, 0.38F, 0.6F)
            .moves(0.11, 1.6F, 20.0F)
            .body(0.16F, 0.5F, 4.2F)
            .tiny(3.0)
            .young(new Gestation(10, 0.5F), 10, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.35F, "eye", 1.2F, "eyelid", 1.2F, "wing", 0.75F, "thigh", 0.9F)))
            .trusts(2, 15)
            // Fluff, face and belly, skin of the wings, mask with fingers and feet, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(FAWN, IVORY, BROWN, WALNUT, AMBER), 40),
                natural(look(GREY, WHITE, SLATE, CHARCOAL, YELLOW), 28),
                natural(look(CHESTNUT, CREAM, UMBER, SOOT, GOLD), 25),
                natural(look(WHITE, WHITE, DUNE, TAN, CORAL), 7))))
            .hits(HitRegion.WING, "wing", "wing_tip")
            // Fast, with sharp turns
            .flits(new Flit(new FreeMotion(4.0F, 7.0F, 1.0F, 12.0F, 12.0F, 4.0F, 380.0F, 260.0F), 1.5, 6.0, 9.0, 0, 10.0F, 60, 15, true, Set.of(Flit.Spot.TRUNK), ModTags.WATERSIDE, false))
            .sounds(SoundEvents.CHICKEN_STEP, new SimpleAnimal.Voice(SoundEvents.BAT_AMBIENT, SoundEvents.BAT_HURT, SoundEvents.BAT_DEATH, 0.8F))
            .spawnEgg(0xCC9C60, 0x5E4234)
            .build();
    }

    private static SimpleAnimal anomalocaris() {
        return new SimpleAnimal.Builder("anomalocaris", 0.4F)
            .box(1.5F, 0.65F, 0.4F, 1.2F)
            .strides(0.0F, 0.0F, 1.7F)
            .moves(0.14, 1.0F, 14.0F)
            .body(0.0F, 0.6F, 7.0F)
            .life(10.0, 25.0F, 1.0F)
            .young(new Gestation(15, 0.3F), 25, 0.4F,
                new NewbornShape.Parts(Map.of("head", 1.2F, "eye", 1.3F, "claw_1", 0.85F, "tail_3", 0.85F)))
            .trusts(3, 20)
            // Back, belly and mouth, bands and gills, flaps and fan, eyes, arms
            .colors(ColorPalette.oneOf(List.of(
                natural(look(RUST, WHEAT, UMBER, CORAL, YELLOW, CRIMSON), 38),
                natural(look(ABYSS, ICE, NAVY, TEAL, GOLD, ORANGE), 30),
                natural(look(CARAMEL, IVORY, WALNUT, OCHRE, YELLOW, CHESTNUT), 27),
                natural(look(VIOLET, ROSE, NAVY, PINK, GOLD, GOLD), 5))))
            .hits(HitRegion.HEAD, "claw_*", "stalk", "eye")
            .dives(new Dive(new FreeMotion(0.7F, 2.2F, 0.3F, 4.0F, 3.0F, 1.2F, 130.0F, 90.0F), 1.7F, 0.17F, 0.32F, 1.5F, 0.42F, 0.0F, 1.0F, true))
            .fights(Attacks.NIPS, new SimpleAnimal.Fight(3.0, new HuntGoal.Reach(0.8F, 2.2F), 1.2F))
            .sounds(SoundEvents.COD_FLOP, new SimpleAnimal.Voice(SoundEvents.GENERIC_SWIM, SoundEvents.TURTLE_HURT, SoundEvents.TURTLE_DEATH, 1.3F))
            .spawnEgg(0x96482A, 0xF26C4E)
            .build();
    }

    private static SimpleAnimal macropoma() {
        return new SimpleAnimal.Builder("macropoma", 0.55F)
            .box(1.0F, 0.75F, 0.45F, 1.2F)
            .strides(0.0F, 0.0F, 1.2F)
            .moves(0.11, 1.2F, 10.0F)
            .body(0.0F, 0.3F, 8.4F)
            .life(7.0, 18.0F, 1.5F)
            .young(new Gestation(20, 0.5F), 25, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.15F, "eye", 1.4F, "tail_4", 0.8F)))
            .trusts(3, 20)
            // Body, flecks, head, fins, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(NAVY, ICE, NAVY, STEEL, YELLOW), 55),
                natural(look(UMBER, BONE, WALNUT, CHESTNUT, AMBER), 30),
                natural(look(ABYSS, IVORY, TEAL, FERN, GOLD), 15))))
            .hits(HitRegion.TAIL, "dorsal", "anal")
            .dives(new Dive(new FreeMotion(0.6F, 2.5F, 0.3F, 3.0F, 3.0F, 2.0F, 100.0F, 80.0F), 1.2F, 0.21F, 0.43F, 0.63F, 0.86F, 0.0F, 1.0F, true))
            .staysDeep()
            .sounds(SoundEvents.COD_FLOP, new SimpleAnimal.Voice(SoundEvents.COD_AMBIENT, SoundEvents.COD_HURT, SoundEvents.COD_DEATH, 0.6F))
            .spawnEgg(0x28386E, 0xD4F2FF)
            .build();
    }

    private static SimpleAnimal titanomyrma() {
        return new SimpleAnimal.Builder("titanomyrma", 0.4F)
            .box(0.75F, 0.42F, 0.25F, 1.0F)
            .strides(0.36F, 0.5F, 0.5F)
            .moves(0.12, 2.0F, 24.0F)
            .body(0.3F, 0.13F, 2.6F)
            .tiny(6.0)
            .young(new Gestation(5, 0.5F), 8, 0.5F,
                new NewbornShape.Parts(Map.of("head", 1.2F, "tail_2", 0.75F)))
            .trusts(2, 10)
            // Head and thorax, abdomen, legs with feelers and rings, veins of the wings
            .colors(ColorPalette.oneOf(List.of(
                natural(look(RUST, UMBER, CHESTNUT, CARAMEL), 45),
                natural(look(CHARCOAL, BLACK, BASALT, STEEL), 35),
                natural(look(HONEY, CHESTNUT, BROWN, WHEAT), 20))))
            // The workers are the males here, and the few queens the females. A worker differs from the start, or it would shrink at the end of its growth
            .sexes(Sexes.of(Look.SAME.with(Attributes.MAX_HEALTH, 0.34).without("wing_1", "wing_2").sizes(Map.of("tail_2", 0.82F)),
                Look.scaled(1.4).sizes(Map.of("tail_2", 1.18F, "head", 0.9F))).from(0.0F).withFemales(0.125F))
            .hits(HitRegion.HEAD, "tong")
            .hits(HitRegion.LEG, "leg_*")
            .fights(Attacks.uppercuts(0.02F), new SimpleAnimal.Fight(1.4, new HuntGoal.Reach(0.1F, 1.0F), 0.6F))
            .marches()
            .sounds(SoundEvents.SILVERFISH_STEP, new SimpleAnimal.Voice(SoundEvents.SILVERFISH_AMBIENT, SoundEvents.SILVERFISH_HURT, SoundEvents.SILVERFISH_DEATH, 1.7F))
            .spawnEgg(0x96482A, 0x3A2620)
            .build();
    }

    private static SimpleAnimal beelzebufo() {
        return new SimpleAnimal.Builder("beelzebufo", 0.5F)
            .box(1.0F, 0.9F, 0.6F, 1.5F)
            .strides(0.50F, 1.0F, 0.7F)
            .moves(0.12, 2.0F, 14.0F)
            .body(0.41F, 0.76F, 6.5F)
            .life(8.0, 22.0F, 1.0F)
            .young(new EggTraits(EggTraits.Size.SMALL, 15, 65.0F, 0.6F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.2F, "eye", 1.3F, "eyelid", 1.3F, "horn", 0.6F, "thigh", 0.85F, "arm", 0.9F)))
            .trusts(3, 20)
            // Skin, belly and lips, blotches, their rims and the horns, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(MOSS, CREAM, UMBER, GOLD, AMBER), 45),
                natural(look(BROWN, DUNE, UMBER, FAWN, AMBER), 32),
                natural(look(GREEN, IVORY, FOREST, YELLOW, CORAL), 18),
                natural(look(RUST, CREAM, BLACK, ORANGE, YELLOW), 5))))
            .sexes(Sexes.of(Look.scaled(0.9), Look.SAME))
            .hits(HitRegion.HEAD, "tongue", "throat", "horn")
            .fights(Attacks.NIPS, new SimpleAnimal.Fight(3.0, new HuntGoal.Reach(0.2F, 0.75F), 0.7F))
            .sounds(SoundEvents.FROG_STEP, new SimpleAnimal.Voice(SoundEvents.FROG_AMBIENT, SoundEvents.FROG_HURT, SoundEvents.FROG_DEATH, 0.55F))
            .spawnEgg(0x6E7A3C, 0xD6B03C)
            .build();
    }

    private static SimpleAnimal arthropleura() {
        return new SimpleAnimal.Builder("arthropleura", 0.5F)
            .box(1.2F, 0.44F, 0.26F, 1.2F)
            .strides(0.34F, 0.47F, 0.9F)
            .moves(0.09, 1.7F, 10.0F)
            .body(0.44F, 0.36F, 3.8F)
            .life(12.0, 25.0F, 1.0F)
            .young(new Gestation(15, 0.4F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.3F, "eye", 1.5F)))
            .trusts(3, 20)
            // Middle of the plates and head, side lobes, front edges and feet, legs and feelers, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(RUST, CARAMEL, CHARCOAL, TAN, AMBER), 45),
                natural(look(SOOT, HONEY, BLACK, FAWN, RED), 25),
                natural(look(MOSS, SAND, FOREST, OLIVE, GOLD), 20),
                natural(look(CRIMSON, ROSE, UMBER, DUNE, WHITE), 10))))
            .shelters()
            .winds()
            .sounds(SoundEvents.SPIDER_STEP, new SimpleAnimal.Voice(SoundEvents.SILVERFISH_AMBIENT, SoundEvents.SPIDER_HURT, SoundEvents.SPIDER_DEATH, 0.6F))
            .spawnEgg(0x7A3A22, 0xD09860)
            .build();
    }

    private static SimpleAnimal proganochelys() {
        return new SimpleAnimal.Builder("proganochelys", 0.5F)
            .box(1.3F, 0.75F, 0.48F, 2.1F)
            .strides(0.42F, 0.58F, 0.8F)
            .moves(0.07, 1.4F, 7.0F)
            .body(0.47F, 0.61F, 6.6F)
            .life(16.0, 28.0F, 1.0F)
            .young(new EggTraits(EggTraits.Size.SMALL, 25, 70.0F, 0.6F), 30, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.4F, "eye", 1.4F, "eyelid", 1.4F, "neck_lower", 0.95F, "tail_1", 0.8F, "thigh", 0.95F, "arm", 0.95F)))
            .trusts(4, 25)
            // Shell, belly, seams of the shell, skin, eyes, beak with points and claws
            .colors(ColorPalette.oneOf(List.of(
                natural(look(OLIVE, CREAM, SOOT, BASALT, AMBER, BONE), 42),
                natural(look(SAND, IVORY, WALNUT, FAWN, AMBER, IVORY), 30),
                natural(look(CHESTNUT, DUNE, UMBER, WALNUT, GOLD, DUNE), 22),
                natural(look(FOREST, CREAM, BLACK, SLATE, YELLOW, BONE), 6))))
            .hits(HitRegion.SHELL, "shell", "spike_*")
            .shelters()
            .sounds(SoundEvents.TURTLE_SHAMBLE, new SimpleAnimal.Voice(SoundEvents.TURTLE_AMBIENT_LAND, SoundEvents.TURTLE_HURT, SoundEvents.TURTLE_DEATH, 0.7F))
            .spawnEgg(0x6B5E3C, 0xD8C8A0)
            .build();
    }

    private static SimpleAnimal keichousaurus() {
        return new SimpleAnimal.Builder("keichousaurus", 0.45F)
            .box(0.9F, 0.55F, 0.5F, 1.0F)
            .strides(0.34F, 0.57F, 1.6F)
            .moves(0.13, 1.5F, 16.0F)
            .body(0.31F, 0.2F, 3.6F)
            .life(5.0, 12.0F, 1.0F)
            .young(new Gestation(12, 0.5F), 15, 0.4F,
                new NewbornShape.Parts(Map.of("head", 1.35F, "eye", 1.2F, "eyelid", 1.2F, "neck_lower", 0.9F, "tail_1", 0.85F)))
            .trusts(3, 15)
            // Back, belly, bands, stripe, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(FERN, CREAM, FOREST, OCHRE, AMBER), 45),
                natural(look(FAWN, IVORY, WALNUT, RUST, GOLD), 35),
                natural(look(STEEL, WHITE, NAVY, YELLOW, ORANGE), 20))))
            .dives(new Dive(new FreeMotion(1.4F, 3.5F, 0.4F, 5.0F, 5.0F, 2.0F, 170.0F, 130.0F), 1.6F, 0.03F, 0.14F, 0.88F, 0.3F, 1.5F, 1.0F, false))
            .staysDeep()
            .basks()
            .sounds(SoundEvents.FROG_STEP, new SimpleAnimal.Voice(SoundEvents.TURTLE_AMBIENT_LAND, SoundEvents.TURTLE_HURT_BABY, SoundEvents.TURTLE_DEATH_BABY, 1.4F))
            .spawnEgg(0x91B749, 0x425C40)
            .build();
    }

    private static SimpleAnimal opabinia() {
        return new SimpleAnimal.Builder("opabinia", 0.4F)
            .box(0.8F, 0.65F, 0.45F, 1.0F)
            .strides(0.0F, 0.0F, 1.1F)
            .moves(0.12, 1.3F, 16.0F)
            .body(0.0F, 0.2F, 6.6F)
            .life(3.0, 6.0F, 0.5F)
            .young(new Gestation(10, 0.5F), 12, 0.5F,
                new NewbornShape.Parts(Map.of("stalk", 1.25F, "stalk_front", 1.2F, "stalk_middle", 1.25F, "trunk_1", 0.85F)))
            .trusts(2, 10)
            // Back, belly, flaps, trunk, eyes
            .colors(ColorPalette.oneOf(List.of(
                natural(look(ABYSS, WHEAT, TEAL, CORAL, ICE), 45),
                natural(look(CRIMSON, ROSE, CORAL, WHEAT, WHITE), 30),
                natural(look(SWAMP, CREAM, FERN, OCHRE, IVORY), 25))))
            .hits(HitRegion.HEAD, "eye*", "stalk*", "trunk_*", "claw")
            .dives(new Dive(new FreeMotion(0.8F, 2.5F, 0.4F, 5.0F, 5.0F, 2.0F, 180.0F, 130.0F), 1.1F, 0.05F, 0.27F, 0.95F, 0.68F, 0.0F, 1.0F, true))
            .staysDeep()
            .sounds(SoundEvents.TROPICAL_FISH_FLOP, new SimpleAnimal.Voice(SoundEvents.SQUID_AMBIENT, SoundEvents.SQUID_HURT, SoundEvents.SQUID_DEATH, 1.7F))
            .spawnEgg(0x24707A, 0xF26C4E)
            .build();
    }

    private static SimpleAnimal deinogalerix() {
        return new SimpleAnimal.Builder("deinogalerix", 0.4F)
            .box(0.85F, 0.8F, 0.5F, 2.0F)
            .strides(0.54F, 1.19F, 0.7F)
            .moves(0.14, 1.9F, 16.0F)
            .body(0.2F, 0.48F, 6.6F)
            .life(8.0, 16.0F, 1.0F)
            .young(new Gestation(12, 0.4F), 20, 0.45F,
                new NewbornShape.Parts(Map.of("head", 1.25F, "eye", 1.5F, "eyelid", 1.5F, "ear", 0.8F, "tail_1", 0.7F, "thigh", 0.9F, "arm", 0.9F)))
            .trusts(3, 20)
            // Hair, face and belly, stripe on back and head, bare skin, eyes, nose
            .colors(ColorPalette.oneOf(List.of(
                natural(look(BROWN, CREAM, SOOT, DUNE, BLACK, PINK), 45),
                natural(look(GREY, WHITE, CHARCOAL, DUNE, BLACK, PINK), 28),
                natural(look(RUST, CREAM, UMBER, TAN, BLACK, PINK), 20),
                natural(look(CREAM, WHITE, TAN, DUNE, CRIMSON, PINK), 7))))
            .hits(HitRegion.HEAD, "ear", "tooth")
            .fights(Attacks.NIPS, new SimpleAnimal.Fight(2.5, new HuntGoal.Reach(0.35F, 1.3F), 0.6F))
            .sounds(SoundEvents.WOLF_STEP, new SimpleAnimal.Voice(SoundEvents.FOX_SNIFF, SoundEvents.FOX_HURT, SoundEvents.FOX_DEATH, 1.3F))
            .spawnEgg(0x8A6040, 0xE080A8)
            .build();
    }
}
