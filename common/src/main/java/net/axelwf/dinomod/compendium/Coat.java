package net.axelwf.dinomod.compendium;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import net.axelwf.dinomod.entity.ColorPalette;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.random.WeightedEntry;

/**
 * The two colors by which one tells the looks of a species apart: that of its body, and that of the region with the most different ones.
 *
 * @param strange whether it has a color anywhere that its species never has in the wild, so it comes from a mutation
 */
public record Coat(DinosaurColor body, DinosaurColor accent, boolean strange) {
    public static final Codec<Coat> CODEC = RecordCodecBuilder.create(coat -> coat.group(
        DinosaurColor.CODEC.fieldOf("body").forGetter(Coat::body),
        DinosaurColor.CODEC.fieldOf("accent").forGetter(Coat::accent),
        Codec.BOOL.optionalFieldOf("strange", false).forGetter(Coat::strange)
    ).apply(coat, Coat::new));
    private static final StreamCodec<ByteBuf, DinosaurColor> COLOR = ByteBufCodecs.idMapper(ByIdMap.continuous(DinosaurColor::ordinal, DinosaurColor.values(), ByIdMap.OutOfBoundsStrategy.ZERO), DinosaurColor::ordinal);
    public static final StreamCodec<ByteBuf, Coat> STREAM_CODEC = StreamCodec.composite(
        COLOR, Coat::body, COLOR, Coat::accent, ByteBufCodecs.BOOL, Coat::strange, Coat::new);
    /** What a page has room for. */
    public static final int MOST = 6;
    private static final int BODY = 1;
    private static final Map<String, Natural> NATURAL = new ConcurrentHashMap<>();

    /**
     * What a species looks like in the wild.
     *
     * @param accent the region
     * @param coats the most common ones first
     */
    private record Natural(int accent, List<Coat> coats) {
        private static Natural of(ColorPalette palette) {
            List<WeightedEntry.Wrapper<ColorPalette>> looks = palette.looks().isEmpty() ? List.of(ColorPalette.natural(palette, 1)) : palette.looks();
            int accent = BODY;
            long most = 0;
            for (int region = BODY + 1; region <= ColorPalette.REGIONS; region++) {
                int number = region;
                long different = looks.stream().filter(look -> look.data().uses(number)).flatMap(look -> colors(look.data(), number)).map(WeightedEntry.Wrapper::data).distinct().count();
                if (different >= most && different > 0) {
                    accent = region;
                    most = different;
                }
            }
            Map<Coat, Double> shares = new HashMap<>();
            for (WeightedEntry.Wrapper<ColorPalette> look : looks) {
                double all = look.getWeight().asInt() / (weight(look.data(), BODY) * weight(look.data(), accent));
                for (WeightedEntry.Wrapper<DinosaurColor> body : colors(look.data(), BODY).toList()) {
                    for (WeightedEntry.Wrapper<DinosaurColor> other : colors(look.data(), accent).toList()) {
                        shares.merge(new Coat(body.data(), other.data(), false), all * body.getWeight().asInt() * other.getWeight().asInt(), Double::sum);
                    }
                }
            }
            return new Natural(accent, shares.entrySet().stream().sorted(Map.Entry.<Coat, Double>comparingByValue().reversed()
                .thenComparing(Map.Entry::getKey, Comparator.comparing(Coat::body).thenComparing(Coat::accent))).map(Map.Entry::getKey).toList());
        }

        private static Stream<WeightedEntry.Wrapper<DinosaurColor>> colors(ColorPalette look, int region) {
            return look.regions().get(region - 1).stream();
        }

        private static double weight(ColorPalette look, int region) {
            return colors(look, region).collect(Collectors.summingInt(color -> color.getWeight().asInt()));
        }
    }

    private static Natural natural(DinosaurSpecies species) {
        return NATURAL.computeIfAbsent(species.name(), name -> Natural.of(species.palette()));
    }

    /**
     * @param colors by region, as {@link net.axelwf.dinomod.entity.DinosaurEntity#colors} says
     * @param wild whether it cannot have any from a mutation
     */
    public static Coat of(DinosaurSpecies species, Map<Integer, DinosaurColor> colors, boolean wild) {
        DinosaurColor body = colors.getOrDefault(BODY, DinosaurColor.CREAM);
        boolean strange = !wild && colors.entrySet().stream().anyMatch(color -> species.palette().uses(color.getKey()) && species.palette().strangeColors(color.getKey()).contains(color.getValue()));
        return new Coat(body, colors.getOrDefault(natural(species).accent(), body), strange);
    }

    /** Both colors by name. */
    public Component title() {
        return body == accent ? name(body) : Component.translatable("compendium.dinomod.coat", name(body), name(accent));
    }

    private static Component name(DinosaurColor color) {
        String name = color.getSerializedName().replace('_', ' ');
        return Component.literal(name.substring(0, 1).toUpperCase(Locale.ROOT) + name.substring(1));
    }

    /** The usual colors of a species, with these two instead. */
    public Map<Integer, DinosaurColor> on(DinosaurSpecies species, boolean female) {
        Map<Integer, DinosaurColor> colors = new HashMap<>(species.palette().defaultColors(female));
        colors.put(natural(species).accent(), accent);
        colors.put(BODY, body);
        return colors;
    }

    /** These and then the most common ones in the wild, as many as there is room for. */
    public static List<Coat> fill(DinosaurSpecies species, List<Coat> seen) {
        List<Coat> all = new ArrayList<>(seen);
        for (Coat coat : natural(species).coats()) {
            if (all.size() < MOST && !all.contains(coat)) {
                all.add(coat);
            }
        }
        return all;
    }
}
