package net.axelwf.dinomod.spawning;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Locale;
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
 * Where a species appears in the wild. One file each in {@code data/dinomod/spawns}, so data packs can change them.
 *
 * @param biomes names, or tags with a # in front
 * @param weight how common it is. Out of {@link DinosaurSpawner#RARITY} when there is not much else in a biome. 0 turns it off
 * @param group how many appear together
 * @param points how much of the room around a player each of them takes
 * @param realm which room that is
 * @param place what it needs around it
 */
public record SpawnRule(EntityType<?> species, List<ExtraCodecs.TagOrElementLocation> biomes, int weight, Group group, float points, Realm realm, Place place) {
    public static final Codec<SpawnRule> CODEC = RecordCodecBuilder.create(rule -> rule.group(
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().validate(type -> DinosaurSpecies.of(type) == null ? DataResult.error(() -> type + " is no dinosaur") : DataResult.success(type))
            .fieldOf("species").forGetter(SpawnRule::species),
        ExtraCodecs.TAG_OR_ELEMENT_ID.listOf().fieldOf("biomes").forGetter(SpawnRule::biomes),
        ExtraCodecs.NON_NEGATIVE_INT.fieldOf("weight").forGetter(SpawnRule::weight),
        Group.CODEC.fieldOf("group").forGetter(SpawnRule::group),
        ExtraCodecs.POSITIVE_FLOAT.fieldOf("points").forGetter(SpawnRule::points),
        StringRepresentable.fromEnum(Realm::values).fieldOf("realm").forGetter(SpawnRule::realm),
        StringRepresentable.fromEnum(Place::values).fieldOf("place").forGetter(SpawnRule::place)
    ).apply(rule, SpawnRule::new));

    public boolean livesIn(Holder<Biome> biome) {
        return biomes.stream().anyMatch(name -> name.tag() ? biome.is(TagKey.create(Registries.BIOME, name.id())) : biome.is(name.id()));
    }

    public record Group(int min, int max) {
        private static final Codec<Group> CODEC = RecordCodecBuilder.<Group>create(group -> group.group(
            ExtraCodecs.POSITIVE_INT.fieldOf("min").forGetter(Group::min),
            ExtraCodecs.POSITIVE_INT.fieldOf("max").forGetter(Group::max)
        ).apply(group, Group::new)).validate(group -> group.min > group.max ? DataResult.error(() -> "A group cannot have min " + group.min + " and max " + group.max) : DataResult.success(group));

        /** Rather a small one than a big one. */
        int size(RandomSource random) {
            int sizes = max - min + 1;
            return min + Math.min(random.nextInt(sizes), random.nextInt(sizes));
        }
    }

    /** They do not take each other's room, or a herd on the beach would keep the sea empty. */
    public enum Realm implements StringRepresentable {
        LAND(48.0F),
        SEA(18.0F),
        AIR(18.0F),
        CAVES(6.0F);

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
        /** Under water, where that is deep enough. */
        WATER,
        /** The dark below the surface. Only while a player is down there as well. */
        CAVE;

        /** Closer to a player than this nobody appears, in blocks. Rock hides more than a hill does, and nobody gets far in a cave. */
        double nearest() {
            return this == CAVE ? 24.0 : 48.0;
        }

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }
}
