package net.axelwf.dinomod.entity;

import static net.axelwf.dinomod.entity.ColorPalette.look;
import static net.axelwf.dinomod.entity.ColorPalette.natural;
import static net.axelwf.dinomod.entity.DinosaurColor.*;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.axelwf.dinomod.animation.NewbornShape;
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

    public static final List<SimpleAnimal> ALL = List.of(AUROCHS);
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
            .hits(HitRegion.HEAD, "head", "jaw")
            .hits(HitRegion.BODY, "chest", "torso", "body", "neck_lower", "neck_upper")
            .hits(HitRegion.TAIL, "tail_1", "tail_2", "tail_3", "tail_4")
            .hits(HitRegion.HORN, "horn_1", "horn_2", "horn_3", "horn_4")
            .hits(HitRegion.LEG, "arm", "forearm", "hand", "pastern", "thigh", "shin", "metatarsus", "foot")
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
}
