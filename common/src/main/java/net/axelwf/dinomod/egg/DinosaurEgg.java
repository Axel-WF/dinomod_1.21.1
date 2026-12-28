package net.axelwf.dinomod.egg;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.ColorPalette;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.entity.Talents;
import net.axelwf.dinomod.family.Origin;
import net.axelwf.dinomod.family.Relative;
import net.axelwf.dinomod.registry.ModComponents;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.Util;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Who is inside an egg, or inside a mother that lays none. Decided when it is laid, so its shell can already show the colors of the baby.
 *
 * @param species a dinosaur
 * @param colors by color region, from 1. Only the ones its species uses, and those of a female, because nobody knows yet what it will be
 * @param size compared to the model of the egg. Only the egg has it, not the baby
 * @param talents what the baby inherits from its parents. Without any it is one of wild ones that nobody knows, and gets them when it hatches
 * @param origin its line, if one of its parents is tame
 */
public record DinosaurEgg(EntityType<?> species, Map<Integer, DinosaurColor> colors, float size, Optional<Talents> talents, Optional<Origin> origin) {
    public static final float MIN_SIZE = 0.9F;
    public static final float MAX_SIZE = 1.1F;
    /** What the region map of an egg can have: 1 is the shell and 2 the spots. */
    public static final int SHELL_REGIONS = 2;
    /** The shell has the color of the baby's belly, and the spots that of its pattern, which come one region later in every species. */
    private static final int BELLY = 2;
    /** How much stronger and faster perfect care makes the baby, for the rest of its life. */
    private static final double CARE_BONUS = 0.1;
    private static final ResourceLocation CARE = DinoMod.id("egg_care");
    /** Named like the colors that dinosaurs save. */
    public static final Codec<Map<Integer, DinosaurColor>> COLORS_CODEC = Codec.unboundedMap(
        Codec.stringResolver(String::valueOf, DinosaurEgg::region), DinosaurColor.CODEC);
    public static final Codec<DinosaurEgg> CODEC = RecordCodecBuilder.create(egg -> egg.group(
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("species").forGetter(DinosaurEgg::species),
        COLORS_CODEC.fieldOf("colors").forGetter(DinosaurEgg::colors),
        Codec.floatRange(MIN_SIZE, MAX_SIZE).fieldOf("size").forGetter(DinosaurEgg::size),
        Talents.CODEC.optionalFieldOf("talents").forGetter(DinosaurEgg::talents),
        Origin.CODEC.optionalFieldOf("origin").forGetter(DinosaurEgg::origin)
    ).apply(egg, DinosaurEgg::new));
    private static final DinosaurColor[] ALL_COLORS = DinosaurColor.values();
    public static final StreamCodec<RegistryFriendlyByteBuf, DinosaurEgg> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.registry(Registries.ENTITY_TYPE), DinosaurEgg::species,
        ByteBufCodecs.map(HashMap::new, ByteBufCodecs.VAR_INT, ByteBufCodecs.idMapper(id -> ALL_COLORS[id], DinosaurColor::ordinal)), DinosaurEgg::colors,
        ByteBufCodecs.FLOAT, DinosaurEgg::size,
        ByteBufCodecs.optional(Talents.STREAM_CODEC), DinosaurEgg::talents,
        ByteBufCodecs.optional(Origin.STREAM_CODEC), DinosaurEgg::origin,
        DinosaurEgg::new);

    public DinosaurEgg {
        colors = Map.copyOf(colors);
    }

    public DinosaurEgg(EntityType<?> species, Map<Integer, DinosaurColor> colors, float size) {
        this(species, colors, size, Optional.empty(), Optional.empty());
    }

    /** Null if there is no such region. */
    private static @Nullable Integer region(String name) {
        for (int region = 1; region <= ColorPalette.REGIONS; region++) {
            if (name.equals(Integer.toString(region))) {
                return region;
            }
        }
        return null;
    }

    /** The child of two dinosaurs of the same species. Each region has the color of one of them, and each stat the points of one of them. */
    public static DinosaurEgg of(DinosaurEntity mother, DinosaurEntity father, RandomSource random) {
        Map<Integer, DinosaurColor> colors = new HashMap<>(genes(mother));
        Set<Integer> paternalColors = new HashSet<>();
        genes(father).forEach((region, color) -> {
            if (random.nextBoolean()) {
                colors.put(region, color);
                paternalColors.add(region);
            }
        });
        float size = Mth.nextFloat(random, MIN_SIZE, MAX_SIZE);
        return of(mother, Optional.of(father), colors, size, father.levels().talents(), paternalColors, random);
    }

    /** Hers and one from a father nobody knows. */
    public static DinosaurEgg of(DinosaurEntity mother, RandomSource random) {
        boolean hers = random.nextBoolean();
        Map<Integer, DinosaurColor> colors = hers ? genes(mother) : mother.palette().randomColors(random, true);
        float size = Mth.nextFloat(random, MIN_SIZE, MAX_SIZE);
        return of(mother, Optional.empty(), colors, size, Talents.wild(mother.species().stats(), random), hers ? Set.of() : colors.keySet(), random);
    }

    private static DinosaurEgg of(DinosaurEntity mother, Optional<DinosaurEntity> father, Map<Integer, DinosaurColor> colors, float size, Talents his, Set<Integer> paternalColors, RandomSource random) {
        Set<Stat> paternal = EnumSet.noneOf(Stat.class);
        Talents talents = Talents.child(mother.levels().talents(), his, random, paternal);
        // Nobody asks for the line of wild ones.
        boolean known = mother.isTame() || father.filter(DinosaurEntity::isTame).isPresent();
        Optional<Origin> origin = known ? Optional.of(new Origin(father.map(Relative::of), Optional.of(Relative.of(mother)), paternal, paternalColors, Optional.empty(), Optional.empty())) : Optional.empty();
        return new DinosaurEgg(mother.getType(), colors, size, Optional.of(talents), origin);
    }

    /** The same with these points for the baby. */
    public DinosaurEgg with(Talents talents) {
        return new DinosaurEgg(species, colors, size, Optional.of(talents), origin);
    }

    /** Whether there may be another mutation in its line, see {@link Talents#MOST_MUTATED}. */
    public boolean mayMutate() {
        return talents.isEmpty() || talents.get().mayMutate();
    }

    /** What its colors would be on a female. */
    private static Map<Integer, DinosaurColor> genes(DinosaurEntity parent) {
        return parent.isFemale() ? parent.colors() : parent.palette().turned(parent.colors(), true);
    }

    /** The same egg, but one region has a color that its species never has there in the wild, and the baby has a point more. Only bred ones get this. */
    public DinosaurEgg mutated(RandomSource random) {
        DinosaurSpecies known = DinosaurSpecies.of(species);
        if (known == null || colors.isEmpty()) {
            return this;
        }
        int region = Util.getRandom(List.copyOf(colors.keySet()), random);
        List<DinosaurColor> strange = known.palette().strangeColors(region).stream().filter(color -> color != colors.get(region)).toList();
        Map<Integer, DinosaurColor> mutated = new HashMap<>(colors);
        mutated.put(region, Util.getRandom(strange, random));
        Optional<Talents> better = talents.map(inherited -> inherited.mutate(known.stats(), random));
        Optional<Stat> stat = better.flatMap(now -> known.stats().stream().filter(one -> now.mutated(one) > talents.get().mutated(one)).findFirst());
        return new DinosaurEgg(species, mutated, size, better, origin.map(line -> line.with(stat, region)));
    }

    /** Of nobody in particular, with colors like in the wild. */
    public static DinosaurEgg natural(EntityType<?> species, RandomSource random) {
        return painted(species, palette -> palette.randomColors(random, true), Mth.nextFloat(random, MIN_SIZE, MAX_SIZE));
    }

    /** With the most common colors. */
    public static DinosaurEgg plain(EntityType<?> species) {
        return painted(species, palette -> palette.defaultColors(true), 1.0F);
    }

    private static DinosaurEgg painted(EntityType<?> species, Function<ColorPalette, Map<Integer, DinosaurColor>> paint, float size) {
        DinosaurSpecies known = DinosaurSpecies.of(species);
        return new DinosaurEgg(species, known == null ? Map.of() : paint.apply(known.palette()), size);
    }

    /** What is in this item, or null if it is not an egg. */
    public static @Nullable DinosaurEgg from(ItemStack stack) {
        return stack.get(ModComponents.EGG.get());
    }

    public ItemStack toStack() {
        ItemStack stack = new ItemStack(ModItems.EGG.get());
        stack.set(ModComponents.EGG.get(), this);
        return stack;
    }

    public EggTraits traits() {
        DinosaurSpecies known = DinosaurSpecies.of(species);
        return known == null || known.eggs() == null ? EggTraits.UNKNOWN : known.eggs();
    }

    /** Compared to the model of the egg, with everything. */
    public float drawnSize() {
        return size * traits().scale();
    }

    /** @param region of the egg, from 1 to {@link #SHELL_REGIONS} */
    public DinosaurColor shellColor(int region) {
        return colors.getOrDefault(BELLY + region - 1, DinosaurColor.CREAM);
    }

    /** Share of females of its species, see {@link net.axelwf.dinomod.entity.Sexes}. */
    public float females() {
        DinosaurSpecies known = DinosaurSpecies.of(species);
        return known == null ? 0.0F : known.females();
    }

    /** Whether warmth makes females, see {@link net.axelwf.dinomod.entity.Sexes}. */
    public boolean warmFemales() {
        DinosaurSpecies known = DinosaurSpecies.of(species);
        return known != null && known.sexes() != null && known.sexes().warmFemales();
    }

    public Component name() {
        return Component.translatable("item.dinomod.egg.of", species.getDescription());
    }

    /** Puts a newborn there, male or female by chance. Null if this is not the egg of a dinosaur, which only commands can make. */
    public @Nullable DinosaurEntity hatch(ServerLevel level, Vec3 place, float care) {
        return hatch(level, place, baby -> baby.species().isBornFemale(level.random), care);
    }

    public @Nullable DinosaurEntity hatch(ServerLevel level, Vec3 place, boolean female, float care) {
        return hatch(level, place, baby -> female, care);
    }

    /** @param care share of the time in which it had everything it needs */
    private @Nullable DinosaurEntity hatch(ServerLevel level, Vec3 place, Predicate<DinosaurEntity> sex, float care) {
        if (!(species.create(level) instanceof DinosaurEntity baby)) {
            return null;
        }
        baby.moveTo(place.x, place.y, place.z, level.random.nextFloat() * 360.0F, 0.0F);
        boolean female = sex.test(baby);
        baby.setFemale(female);
        (female ? colors : baby.palette().turned(colors, false)).forEach((region, color) -> {
            if (baby.palette().uses(region)) {
                baby.setColor(region, color);
            }
        });
        baby.levels().inherit(talents.orElseGet(() -> Talents.child(Talents.wild(baby.species().stats(), level.random), Talents.wild(baby.species().stats(), level.random), level.random)));
        baby.breeding().setOrigin(origin.orElse(null));
        reward(baby, care);
        baby.growth().set(0.0F);
        baby.setHealth(baby.getMaxHealth());
        level.addFreshEntity(baby);
        return baby;
    }

    /** On top of these it grows like any other. */
    private static void reward(DinosaurEntity baby, float care) {
        double bonus = CARE_BONUS * care;
        strengthen(baby, Attributes.MAX_HEALTH, bonus);
        strengthen(baby, Attributes.ATTACK_DAMAGE, bonus);
        // Vanilla squares this one.
        strengthen(baby, Attributes.MOVEMENT_SPEED, Math.sqrt(1.0 + bonus) - 1.0);
    }

    /** What a hatched dinosaur still has of the care for its egg, see {@link #hatch}. */
    public static float careOf(DinosaurEntity dinosaur) {
        AttributeInstance health = dinosaur.getAttribute(Attributes.MAX_HEALTH);
        AttributeModifier bonus = health == null ? null : health.getModifier(CARE);
        return bonus == null ? 0.0F : (float) Mth.clamp(bonus.amount() / CARE_BONUS, 0.0, 1.0);
    }

    private static void strengthen(DinosaurEntity baby, Holder<Attribute> attribute, double bonus) {
        AttributeInstance instance = baby.getAttribute(attribute);
        if (instance != null && bonus > 0.0) {
            instance.addOrReplacePermanentModifier(new AttributeModifier(CARE, bonus, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
        }
    }
}
