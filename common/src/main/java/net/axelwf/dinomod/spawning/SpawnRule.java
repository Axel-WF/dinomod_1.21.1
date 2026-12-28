package net.axelwf.dinomod.spawning;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.axelwf.dinomod.compendium.Habitat;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.biome.Biome;
import org.jetbrains.annotations.Nullable;

/**
 * Where a species appears in the wild. One file each in {@code data/dinomod/spawns}, so data packs can change them. Whoever lives above the
 * ground as well as in caves has one for both.
 *
 * @param biomes names, or tags with a # in front
 * @param weight how common it is. Out of {@link Realm#rarity} when there is not much else of that size in a biome. 0 turns it off
 * @param group how many appear together
 * @param males how many of the grown ones are male, or nothing if that is up to chance
 * @param young who comes with a pair, or nothing for herds in which now and then one is young
 * @param realm how big it is, or that it lives in caves. That decides how many of them there are
 * @param place what it needs around it
 * @param depth only in the sea: between which depths it appears and swims around, or nothing if it likes all of them
 * @param grown how far all of them are grown, or nothing for everybody else. For young ones that live alone. Their species has another rule for the grown ones
 * @param home the land behind it in the {@link net.axelwf.dinomod.compendium.Compendium}, or nothing for the most common one of its biomes
 */
public record SpawnRule(EntityType<?> species, List<ExtraCodecs.TagOrElementLocation> biomes, int weight, Group group, Optional<Males> males, Optional<Young> young, Realm realm, Place place, Optional<Depth> depth, Optional<Grown> grown, Optional<Habitat> home) {
    private static final double TINY_NEAREST = 24.0;
    private static final double SEA_NEAREST = 16.0;
    public static final Codec<SpawnRule> CODEC = RecordCodecBuilder.create(rule -> rule.group(
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().validate(type -> DinosaurSpecies.of(type) == null ? DataResult.error(() -> type + " is no dinosaur") : DataResult.success(type))
            .fieldOf("species").forGetter(SpawnRule::species),
        ExtraCodecs.TAG_OR_ELEMENT_ID.listOf().fieldOf("biomes").forGetter(SpawnRule::biomes),
        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("weight").forGetter(SpawnRule::weight),
        Group.CODEC.fieldOf("group").forGetter(SpawnRule::group),
        Males.CODEC.optionalFieldOf("males").forGetter(SpawnRule::males),
        Young.CODEC.optionalFieldOf("young").forGetter(SpawnRule::young),
        StringRepresentable.fromEnum(Realm::values).fieldOf("realm").forGetter(SpawnRule::realm),
        StringRepresentable.fromEnum(Place::values).fieldOf("place").forGetter(SpawnRule::place),
        Depth.CODEC.optionalFieldOf("depth").forGetter(SpawnRule::depth),
        Grown.CODEC.optionalFieldOf("grown").forGetter(SpawnRule::grown),
        Habitat.CODEC.optionalFieldOf("home").forGetter(SpawnRule::home)
    ).apply(rule, SpawnRule::new));

    /** Who it shares its room with. */
    Crowd crowd() {
        return place.isSea() ? SeaCrowd.of(this) : realm;
    }

    public boolean livesIn(Holder<Biome> biome) {
        return biomes.stream().anyMatch(name -> name.tag() ? biome.is(TagKey.create(Registries.BIOME, name.id())) : biome.is(name.id()));
    }

    /** One of them, which is not in the world yet, or null if its species cannot be made. */
    @Nullable DinosaurEntity create(ServerLevel level) {
        if (!(species.create(level) instanceof DinosaurEntity dinosaur)) {
            return null;
        }
        grown.ifPresent(share -> dinosaur.growth().set(Mth.nextFloat(level.random, share.min, share.max)));
        return dinosaur;
    }

    /** Closer to a player than this nobody appears, in blocks. */
    double nearest() {
        return crowd().isFleeting() ? SEA_NEAREST : realm == Realm.TINY ? TINY_NEAREST : place.nearest();
    }

    /**
     * How deep the middle of its body is, in blocks below the surface. Where the water is not that deep, it stays as deep as it can.
     *
     * @param min close to 0 its back may be out of the water
     */
    public record Depth(float min, float max) {
        private static final Codec<Depth> CODEC = RecordCodecBuilder.<Depth>create(depth -> depth.group(
            Codec.floatRange(0.0F, Float.MAX_VALUE).fieldOf("min").forGetter(Depth::min),
            Codec.floatRange(0.0F, Float.MAX_VALUE).fieldOf("max").forGetter(Depth::max)
        ).apply(depth, Depth::new)).validate(depth -> depth.min > depth.max ? DataResult.error(() -> "A depth cannot have min " + depth.min + " and max " + depth.max) : DataResult.success(depth));

        /** A height within these depths, or the closest one to them between the other two. */
        public double choose(RandomSource random, double surface, double lowest, double highest) {
            return Mth.lerp(random.nextDouble(), Mth.clamp(surface - max, lowest, highest), Mth.clamp(surface - min, lowest, highest));
        }
    }

    /** Shares of an adult, from 0 to 1. */
    public record Grown(float min, float max) {
        private static final Codec<Grown> CODEC = RecordCodecBuilder.<Grown>create(grown -> grown.group(
            Codec.floatRange(0.0F, 1.0F).fieldOf("min").forGetter(Grown::min),
            Codec.floatRange(0.0F, 1.0F).fieldOf("max").forGetter(Grown::max)
        ).apply(grown, Grown::new)).validate(grown -> grown.min > grown.max ? DataResult.error(() -> "Nobody can be grown min " + grown.min + " and max " + grown.max) : DataResult.success(grown));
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
     * @param single whether a mother may also come alone with them
     */
    public record Young(float chance, Group count, float youngest, float oldest, boolean single) {
        private static final Codec<Young> CODEC = RecordCodecBuilder.create(young -> young.group(
            Codec.floatRange(0.0F, 1.0F).fieldOf("chance").forGetter(Young::chance),
            Group.CODEC.fieldOf("count").forGetter(Young::count),
            Codec.floatRange(0.0F, 1.0F).fieldOf("youngest").forGetter(Young::youngest),
            Codec.floatRange(0.0F, 1.0F).fieldOf("oldest").forGetter(Young::oldest),
            Codec.BOOL.optionalFieldOf("single", false).forGetter(Young::single)
        ).apply(young, Young::new));

        /** How many come with a group of this many grown ones. */
        int number(RandomSource random, int grown) {
            return grown >= (single ? 1 : 2) && random.nextFloat() < chance ? count.size(random) : 0;
        }
    }

    /**
     * The size of a species. Each has room of its own around a player, so there are always about 20 small ones for 5 of medium size and a large one,
     * whoever lives there. Everybody counts as one. A species that comes later only has to say which of them it is. Those that appear in the water
     * have room of their own as well, so at a coast nobody takes the place of the others. The sea has {@link SeaCrowd other numbers}.
     */
    public enum Realm implements StringRepresentable, Crowd {
        /** Insects, and whoever is hardly bigger. Nobody sees them from far away, so they come closer. */
        TINY(40, 3, 0.4F, 0.2F, 20, 12, 48.0),
        /** Up to a sheep, and cattle. */
        SMALL(120, 5, 0.8F, 0.5F, 20, 30, 96.0),
        /** Up to a horse, or not much more than that. */
        MEDIUM(28, 3, 0.35F, 0.25F, 20, 0, 96.0),
        /** Whoever makes everybody else look up. */
        LARGE(6, 1, 0.12F, 0.02F, 8, 0, 96.0),
        /** Whoever lives in the dark below, whatever its size. */
        CAVES(6, 100, 0.0F, 0.3F, 20, 0, 96.0);

        private final int room;
        private final int groups;
        private final float settled;
        private final float chance;
        private final int rarity;
        private final int near;
        private final double surroundings;

        /**
         * @param room how many there may be around a player
         * @param groups how many whole groups of the same kind. More, and the rare ones would pile up where nobody else lives. In caves there is
         *               rock between them, so a few of them somewhere do not mean that anybody ever meets one
         * @param settled how many groups live in a new square of land, on average
         * @param chance that a group comes with a look, as long as less than half of the room is taken
         * @param rarity together with nobody else, a species with this weight comes at the first opportunity. Rarer ones take longer
         * @param near how many there are at least close to a player who stays in one place, or 0 if that is up to chance
         * @param surroundings what counts as close for that, in blocks
         */
        Realm(int room, int groups, float settled, float chance, int rarity, int near, double surroundings) {
            this.room = room;
            this.groups = groups;
            this.settled = settled;
            this.chance = chance;
            this.rarity = rarity;
            this.near = near;
            this.surroundings = surroundings;
        }

        public int room() {
            return room;
        }

        @Override
        public int groups() {
            return groups;
        }

        @Override
        public float settled() {
            return settled;
        }

        @Override
        public float chance() {
            return chance;
        }

        @Override
        public int rarity() {
            return rarity;
        }

        @Override
        public int near() {
            return near;
        }

        @Override
        public double surroundings() {
            return surroundings;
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
        /** In the sea with nothing but water above it, as deep down as its {@link Depth} says. Only for those that dive. */
        SEA,
        /** On the ground of the sea, or right above it. */
        SEA_FLOOR,
        /** In water of any depth, like rivers and swamps, with its feet on the bottom where it is shallow. The bank may be under a part of its body. */
        SHALLOWS,
        /** The dark below the surface. Only while a player is down there as well. */
        CAVE,
        /** In shallow sea with land close by. */
        COAST;

        /** Whether that is in a river or a swamp. */
        boolean isWater() {
            return this == SHALLOWS;
        }

        boolean isSea() {
            return this == SEA || this == SEA_FLOOR || this == COAST;
        }

        /** See {@link SpawnRule#nearest}. Rock hides more than a hill does, and nobody gets far in a cave. */
        double nearest() {
            return this == CAVE ? 24.0 : this == OPEN ? 64.0 : 48.0;
        }

        /** How many places in a square of land are worth a try. Next to water that is a lot, because in a jungle only 2 of 100 fit. */
        int tries() {
            return this == SHORE || this == COAST ? 40 : 12;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
