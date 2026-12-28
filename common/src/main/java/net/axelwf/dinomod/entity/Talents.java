package net.axelwf.dinomod.entity;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntFunction;
import net.axelwf.dinomod.config.DinoModConfig;
import net.minecraft.Util;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.RandomSource;

/**
 * The points a dinosaur was born with. Its young ones inherit them, unlike those it was trained, see {@link Levels}.
 *
 * @param born by stat, only those it has any in
 * @param mutated the same for the points of mutations in its line. They stay with their stat
 */
public record Talents(Map<Stat, Integer> born, Map<Stat, Integer> mutated) {
    public static final Talents NONE = new Talents(Map.of(), Map.of());
    /** In one stat. */
    public static final int MOST_BORN = 100;
    /** In all of them together. */
    public static final int MOST_MUTATED = 30;
    /** Makes about half of the wild ones weaker than level 30, and 1 in 20 stronger than 80. With 1 every level would be as common. */
    private static final double RARITY = 1.9;
    public static final Codec<Talents> CODEC = RecordCodecBuilder.create(talents -> talents.group(
        Codec.unboundedMap(Stat.CODEC, Codec.intRange(0, MOST_BORN)).optionalFieldOf("born", Map.of()).forGetter(Talents::born),
        Codec.unboundedMap(Stat.CODEC, Codec.intRange(0, MOST_MUTATED)).optionalFieldOf("mutated", Map.of()).forGetter(Talents::mutated)
    ).apply(talents, Talents::new));
    private static final StreamCodec<ByteBuf, Map<Stat, Integer>> POINTS_CODEC = ByteBufCodecs.map((IntFunction<Map<Stat, Integer>>) HashMap::new, Stat.STREAM_CODEC, ByteBufCodecs.VAR_INT);
    public static final StreamCodec<ByteBuf, Talents> STREAM_CODEC = StreamCodec.composite(POINTS_CODEC, Talents::born, POINTS_CODEC, Talents::mutated, Talents::new);

    public Talents {
        born = Map.copyOf(born);
        mutated = Map.copyOf(mutated);
    }

    public int born(Stat stat) {
        return born.getOrDefault(stat, 0);
    }

    public int mutated(Stat stat) {
        return mutated.getOrDefault(stat, 0);
    }

    public int points(Stat stat) {
        return born(stat) + mutated(stat);
    }

    public int mutations() {
        return sum(mutated);
    }

    public int total() {
        return sum(born) + mutations();
    }

    private static int sum(Map<Stat, Integer> points) {
        int sum = 0;
        for (int amount : points.values()) {
            sum += amount;
        }
        return sum;
    }

    /** Of a wild one whose parents nobody knows. */
    public static Talents wild(Set<Stat> stats, RandomSource random) {
        double rank = 1.0 - Math.pow(1.0 - random.nextDouble(), 1.0 / RARITY);
        return roll(1 + (int) (rank * DinoModConfig.get().levels().highestWild()), stats, random);
    }

    /**
     * Deals out this many points. First it rolls how lucky it is with each stat, or everybody would have about the same in all of them.
     *
     * @param stats the ones its species uses
     */
    public static Talents roll(int points, Set<Stat> stats, RandomSource random) {
        if (stats.isEmpty()) {
            return NONE;
        }
        Stat[] all = stats.toArray(Stat[]::new);
        double[] luck = new double[all.length];
        double sum = 0.0;
        for (int i = 0; i < all.length; i++) {
            luck[i] = -Math.log((1.0 - random.nextDouble()) * (1.0 - random.nextDouble()));
            sum += luck[i];
        }
        Map<Stat, Integer> born = new EnumMap<>(Stat.class);
        for (int point = 0; point < points; point++) {
            double rolled = random.nextDouble() * sum;
            int i = 0;
            while (i < all.length - 1 && rolled >= luck[i]) {
                rolled -= luck[i++];
            }
            born.merge(all[i], 1, Integer::sum);
        }
        return new Talents(born, Map.of());
    }

    /** Each stat comes from one of the two, with everything that belongs to it. */
    public static Talents child(Talents mother, Talents father, RandomSource random) {
        return child(mother, father, random, EnumSet.noneOf(Stat.class));
    }

    /** @param paternal gets every stat that comes from the father */
    public static Talents child(Talents mother, Talents father, RandomSource random, Set<Stat> paternal) {
        Map<Stat, Integer> born = new EnumMap<>(Stat.class);
        Map<Stat, Integer> mutated = new EnumMap<>(Stat.class);
        for (Stat stat : Stat.values()) {
            boolean hers = random.nextBoolean();
            Talents parent = hers ? mother : father;
            if (!hers) {
                paternal.add(stat);
            }
            put(born, stat, parent.born(stat));
            put(mutated, stat, parent.mutated(stat));
        }
        // What is too much for one line is lost.
        for (int tooMany = sum(mutated) - MOST_MUTATED; tooMany > 0; tooMany--) {
            Stat stat = Util.getRandom(List.copyOf(mutated.keySet()), random);
            put(mutated, stat, mutated.get(stat) - 1);
        }
        return new Talents(born, mutated);
    }

    /** Whether there is room for one more mutation in its line. */
    public boolean mayMutate() {
        return mutations() < MOST_MUTATED;
    }

    /** With one more point in a stat by chance. */
    public Talents mutate(Set<Stat> stats, RandomSource random) {
        if (stats.isEmpty() || !mayMutate()) {
            return this;
        }
        Stat stat = Util.getRandom(List.copyOf(stats), random);
        return with(stat, born(stat), mutated(stat) + 1);
    }

    /** The same, but with these points in one stat. */
    public Talents with(Stat stat, int bornPoints, int mutatedPoints) {
        Map<Stat, Integer> changedBorn = new HashMap<>(born);
        Map<Stat, Integer> changedMutated = new HashMap<>(mutated);
        put(changedBorn, stat, bornPoints);
        put(changedMutated, stat, mutatedPoints);
        return new Talents(changedBorn, changedMutated);
    }

    private static void put(Map<Stat, Integer> points, Stat stat, int amount) {
        if (amount > 0) {
            points.put(stat, amount);
        } else {
            points.remove(stat);
        }
    }
}
