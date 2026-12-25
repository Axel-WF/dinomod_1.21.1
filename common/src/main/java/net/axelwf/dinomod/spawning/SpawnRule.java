package net.axelwf.dinomod.spawning;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.axelwf.dinomod.animal.AnimalSpecies;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;

/**
 * Where a species appears in the wild. One file each in {@code data/dinomod/spawns}, so data packs can change them. Whoever lives above the
 * ground as well as in caves has one for both.
 *
 * @param biomes names, or tags with a # in front
 * @param weight how common it is. Out of {@link DinosaurSpawner#RARITY} when there is not much else in a biome. 0 turns it off
 * @param group how many appear together
 * @param males how many of the grown ones are male, or nothing if that is up to chance
 * @param young who comes with a pair, or nothing for herds in which now and then one is young
 * @param points how much of the room around a player each of them takes
 * @param realm which room that is
 * @param place what it needs around it
 */
public record SpawnRule(EntityType<?> species, List<ExtraCodecs.TagOrElementLocation> biomes, int weight, Group group, Optional<Males> males, Optional<Young> young, float points, Realm realm, Place place) {
    public static final Codec<SpawnRule> CODEC = RecordCodecBuilder.<SpawnRule>create(rule -> rule.group(
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().validate(type -> DinosaurSpecies.of(type) == null && AnimalSpecies.of(type) == null ? DataResult.error(() -> type + " is neither a dinosaur nor a remade animal") : DataResult.success(type))
            .fieldOf("species").forGetter(SpawnRule::species),
        ExtraCodecs.TAG_OR_ELEMENT_ID.listOf().fieldOf("biomes").forGetter(SpawnRule::biomes),
        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("weight").forGetter(SpawnRule::weight),
        Group.CODEC.fieldOf("group").forGetter(SpawnRule::group),
        Males.CODEC.optionalFieldOf("males").forGetter(SpawnRule::males),
        Young.CODEC.optionalFieldOf("young").forGetter(SpawnRule::young),
        ExtraCodecs.POSITIVE_FLOAT.fieldOf("points").forGetter(SpawnRule::points),
        StringRepresentable.fromEnum(Realm::values).fieldOf("realm").forGetter(SpawnRule::realm),
        StringRepresentable.fromEnum(Place::values).fieldOf("place").forGetter(SpawnRule::place)
    ).apply(rule, SpawnRule::new)).validate(rule -> DinosaurSpecies.of(rule.species) == null && rule.place.isForDinosaurs()
        ? DataResult.error(() -> "Only dinosaurs can have the place " + rule.place.getSerializedName()) : DataResult.success(rule));

    public boolean livesIn(Holder<Biome> biome) {
        return biomes.stream().anyMatch(name -> name.tag() ? biome.is(TagKey.create(Registries.BIOME, name.id())) : biome.is(name.id()));
    }

    /** @param even whether every size is as likely as the others. Otherwise small ones come more often */
    public record Group(int min, int max, boolean even) {
        private static final Codec<Group> CODEC = RecordCodecBuilder.<Group>create(group -> group.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("min").forGetter(Group::min),
            ExtraCodecs.POSITIVE_INT.fieldOf("max").forGetter(Group::max),
            Codec.BOOL.optionalFieldOf("even", false).forGetter(Group::even)
        ).apply(group, Group::new)).validate(group -> group.min > group.max ? DataResult.error(() -> "A group cannot have min " + group.min + " and max " + group.max) : DataResult.success(group));

        int size(RandomSource random) {
            int sizes = max - min + 1;
            return min + (even ? random.nextInt(sizes) : Math.min(random.nextInt(sizes), random.nextInt(sizes)));
        }
    }

    /**
     * For herds that follow one or two males. All others are female.
     *
     * @param count how many there always are
     * @param crowd in groups of at least this many there may be one more
     * @param chance for that, from 0 to 1
     */
    public record Males(int count, int crowd, float chance) {
        private static final Codec<Males> CODEC = RecordCodecBuilder.create(males -> males.group(
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("count").forGetter(Males::count),
            ExtraCodecs.POSITIVE_INT.fieldOf("crowd").forGetter(Males::crowd),
            Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(Males::chance)
        ).apply(males, Males::new));

        /** How many of this many grown ones are male. */
        int number(RandomSource random, int grown) {
            return grown >= crowd && random.nextFloat() < chance ? count + 1 : count;
        }
    }

    /**
     * The young ones of a pair, on top of the size of the group. Then nobody else in it is young, and the first two are male and female.
     *
     * @param chance that a group with a pair in it has any
     * @param count how many
     * @param youngest how far they are grown at least, from 0 to 1
     * @param oldest the same at most
     */
    public record Young(float chance, Group count, float youngest, float oldest) {
        private static final Codec<Young> CODEC = RecordCodecBuilder.create(young -> young.group(
            Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(Young::chance),
            Group.CODEC.fieldOf("count").forGetter(Young::count),
            Codec.floatRange(0.0F, 1.0F).fieldOf("youngest").forGetter(Young::youngest),
            Codec.floatRange(0.0F, 1.0F).fieldOf("oldest").forGetter(Young::oldest)
        ).apply(young, Young::new));

        /** How many come with a group of this many grown ones. */
        int number(RandomSource random, int grown) {
            return grown >= 2 && random.nextFloat() < chance ? count.size(random) : 0;
        }
    }

    /** They do not take each other's room, or a herd on the beach would keep the sea empty. */
    public enum Realm implements StringRepresentable {
        LAND(48.0F),
        SEA(18.0F),
        AIR(18.0F),
        CAVES(6.0F),
        /** Remade animals, but only as long as vanilla does not bring them, see {@link Replacements}. */
        SMALL(24.0F);

        private final float room;

        Realm(float room) {
            this.room = room;
        }

        /** Points of all wild ones around a player together. */
        public float room() {
            return room;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public enum Place implements StringRepresentable {
        LAND,
        /** Land with water close by. */
        SHORE,
        /** Land with room for a giant between the other animals and giant trees. It may slope a little, and small trees do not matter. */
        OPEN,
        /** Under water, where that is deep enough. */
        WATER,
        /** In water of any depth, like rivers and swamps, with its feet on the bottom where it is shallow. The bank may be under a part of its body. */
        SHALLOWS,
        /** The dark below the surface. Only while a player is down there as well. */
        CAVE;

        /** Whether it depends on what only dinosaurs have, like how deep they swim. */
        boolean isForDinosaurs() {
            return this == OPEN || this == SHALLOWS;
        }

        /** Closer to a player than this nobody appears, in blocks. Rock hides more than a hill does, and nobody gets far in a cave. */
        double nearest() {
            return this == CAVE ? 24.0 : this == OPEN ? 64.0 : 48.0;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
