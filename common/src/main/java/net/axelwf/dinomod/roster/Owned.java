package net.axelwf.dinomod.roster;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.entity.Talents;
import net.axelwf.dinomod.family.Origin;
import net.axelwf.dinomod.family.Relative;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.UUIDUtil;
import net.minecraft.world.level.Level;

/**
 * What a player knows of a tame dinosaur of his, wherever it is.
 *
 * @param member what every list shows of it
 * @param name the one he has given it
 * @param trained the points that he has given out
 * @param values what its stats come to, see {@link net.axelwf.dinomod.entity.Levels#value}
 * @param place where it was seen the last time
 * @param day when that was, from 1
 * @param expected those she carries
 */
public record Owned(Member member, Optional<String> name, Talents talents, Map<Stat, Integer> trained, Map<Stat, Integer> values, int level, GlobalPos place, int day, Optional<Origin> origin, Optional<Expected> expected) {
    private static final Codec<Map<Stat, Integer>> POINTS_CODEC = Codec.unboundedMap(Stat.CODEC, Codec.INT);
    public static final Codec<Owned> CODEC = RecordCodecBuilder.create(owned -> owned.group(
        Member.CODEC.fieldOf("member").forGetter(Owned::member),
        Codec.STRING.optionalFieldOf("name").forGetter(Owned::name),
        Talents.CODEC.fieldOf("talents").forGetter(Owned::talents),
        POINTS_CODEC.optionalFieldOf("trained", Map.of()).forGetter(Owned::trained),
        POINTS_CODEC.optionalFieldOf("values", Map.of()).forGetter(Owned::values),
        Codec.INT.fieldOf("level").forGetter(Owned::level),
        GlobalPos.CODEC.fieldOf("place").forGetter(Owned::place),
        Codec.INT.fieldOf("day").forGetter(Owned::day),
        Origin.CODEC.optionalFieldOf("origin").forGetter(Owned::origin),
        Expected.CODEC.optionalFieldOf("expected").forGetter(Owned::expected)
    ).apply(owned, Owned::new));

    /**
     * Young ones that are not born yet.
     *
     * @param father nothing if nobody knows him
     * @param colors those of the first one
     * @param progress from 0 to 1
     * @param minutes until they are there
     */
    public record Expected(Optional<UUID> father, int count, Map<Integer, DinosaurColor> colors, float progress, int minutes) {
        private static final Codec<Expected> CODEC = RecordCodecBuilder.create(expected -> expected.group(
            UUIDUtil.CODEC.optionalFieldOf("father").forGetter(Expected::father),
            Codec.INT.fieldOf("count").forGetter(Expected::count),
            DinosaurEgg.COLORS_CODEC.fieldOf("colors").forGetter(Expected::colors),
            Codec.FLOAT.fieldOf("progress").forGetter(Expected::progress),
            Codec.INT.fieldOf("minutes").forGetter(Expected::minutes)
        ).apply(expected, Expected::new));

        private static Optional<Expected> of(DinosaurEntity mother) {
            List<DinosaurEgg> young = mother.breeding().expected();
            return young.stream().findFirst().map(first -> new Expected(first.origin().flatMap(Origin::fatherId), young.size(), first.colors(), mother.breeding().progress(), mother.breeding().minutesLeft()));
        }
    }

    /** @param dinosaur a tame one */
    static Owned of(DinosaurEntity dinosaur) {
        Map<Stat, Integer> trained = new EnumMap<>(Stat.class);
        Map<Stat, Integer> values = new EnumMap<>(Stat.class);
        for (Stat stat : dinosaur.species().stats()) {
            values.put(stat, dinosaur.levels().value(stat));
            if (dinosaur.levels().trained(stat) > 0) {
                trained.put(stat, dinosaur.levels().trained(stat));
            }
        }
        return new Owned(Member.of(dinosaur), Relative.nameOf(dinosaur), dinosaur.levels().talents(), trained, values, dinosaur.levels().level(), GlobalPos.of(dinosaur.level().dimension(), dinosaur.blockPosition()),
            day(dinosaur.level()), dinosaur.breeding().origin(), Expected.of(dinosaur));
    }

    public static int day(Level level) {
        return (int) (level.getDayTime() / Level.TICKS_PER_DAY) + 1;
    }

    public UUID id() {
        return member.id();
    }

    /** With its parents and theirs. */
    public Relative relative() {
        return new Relative(id(), name, member.female(), member.colors(), talents, level, origin);
    }
}
