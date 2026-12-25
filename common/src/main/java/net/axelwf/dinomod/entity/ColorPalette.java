package net.axelwf.dinomod.entity;

import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandom;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * The colors a species has in the wild, for regions 1 to {@link #REGIONS}. What a region covers is up to the species:
 * it is drawn in its region map. The first color of a region is the default. A region without colors is unused.
 *
 * @param looks palettes of which a wild one has just one, for colors that only go together. Empty if every region is on its own
 * @param males what a color turns into on a grown male, for each region from 1. Everybody has and inherits the colors of a female, and those that
 *              are not in here look the same on both
 * @param snow what wild ones look like where it snows, or null if that makes no difference. Their young inherit it like any other colors
 */
public record ColorPalette(List<List<WeightedEntry.Wrapper<DinosaurColor>>> regions, List<WeightedEntry.Wrapper<ColorPalette>> looks, Map<Integer, Map<DinosaurColor, DinosaurColor>> males,
                           @Nullable ColorPalette snow) {
    public static final int REGIONS = 6;

    public ColorPalette {
        if (regions.size() > REGIONS) {
            throw new IllegalArgumentException("Dinosaurs have at most " + REGIONS + " color regions");
        }
    }

    public ColorPalette(List<List<WeightedEntry.Wrapper<DinosaurColor>>> regions) {
        this(regions, List.of(), Map.of(), null);
    }

    /** The first one is the default. All of them use the same regions. */
    public static ColorPalette oneOf(List<WeightedEntry.Wrapper<ColorPalette>> looks) {
        return new ColorPalette(looks.getFirst().data().regions(), looks, Map.of(), null);
    }

    /** The same for species whose males have colors of their own. */
    static ColorPalette bySex(List<WeightedEntry.Wrapper<Pair>> looks) {
        ColorPalette females = oneOf(looks.stream().map(look -> WeightedEntry.wrap(look.data().female(), look.weight().asInt())).toList());
        Map<Integer, Map<DinosaurColor, DinosaurColor>> males = new HashMap<>();
        for (WeightedEntry.Wrapper<Pair> look : looks) {
            Map<Integer, DinosaurColor> his = look.data().male().defaultColors();
            look.data().female().defaultColors().forEach((region, hers) -> {
                DinosaurColor known = males.computeIfAbsent(region, any -> new EnumMap<>(DinosaurColor.class)).putIfAbsent(hers, his.get(region));
                if (known != null && known != his.get(region)) {
                    throw new IllegalArgumentException(hers + " in region " + region + " cannot be both " + known + " and " + his.get(region) + " on a male");
                }
            });
        }
        return new ColorPalette(females.regions(), females.looks(), males, null);
    }

    /** The same species with a winter coat. */
    ColorPalette inSnow(ColorPalette snow) {
        return new ColorPalette(regions, looks, males, snow);
    }

    /** One look of a female and a male, each made with {@link #look}. */
    record Pair(ColorPalette female, ColorPalette male) {
    }

    /** What this color looks like on a grown male. */
    DinosaurColor onMale(int region, DinosaurColor color) {
        return males.getOrDefault(region, Map.of()).getOrDefault(color, color);
    }

    /** One color for each region, in their order. For {@link #oneOf}. */
    static ColorPalette look(DinosaurColor... colors) {
        return new ColorPalette(Arrays.stream(colors).map(color -> List.of(natural(color, 1))).toList());
    }

    public static <T> WeightedEntry.Wrapper<T> natural(T colors, int weight) {
        return WeightedEntry.wrap(colors, weight);
    }

    /** @param region from 1 */
    public boolean uses(int region) {
        return region <= regions.size() && !regions.get(region - 1).isEmpty();
    }

    public DinosaurColor defaultColor(int region) {
        return regions.get(region - 1).getFirst().data();
    }

    public Map<Integer, DinosaurColor> defaultColors() {
        return IntStream.rangeClosed(1, REGIONS).filter(this::uses).boxed().collect(Collectors.toMap(region -> region, this::defaultColor));
    }

    /** Every color this region never has in the wild, apart from those that look nearly like one it does have. */
    public List<DinosaurColor> strangeColors(int region) {
        Stream<DinosaurColor> common = Stream.concat(all(), snow == null ? Stream.empty() : snow.all())
            .flatMap(look -> look.regions().get(region - 1).stream()).map(WeightedEntry.Wrapper::data);
        List<DinosaurColor> natural = Stream.concat(common, males.getOrDefault(region, Map.of()).values().stream()).toList();
        return Arrays.stream(DinosaurColor.values()).filter(color -> natural.stream().noneMatch(color::resembles)).toList();
    }

    private Stream<ColorPalette> all() {
        return looks.isEmpty() ? Stream.of(this) : looks.stream().map(WeightedEntry.Wrapper::data);
    }

    /** The same for a wild one in this place. */
    public Map<Integer, DinosaurColor> randomColors(RandomSource random, Level level, BlockPos pos) {
        return (snow != null && level.getBiome(pos).value().coldEnoughToSnow(pos) ? snow : this).randomColors(random);
    }

    /** One for each region it uses. */
    public Map<Integer, DinosaurColor> randomColors(RandomSource random) {
        if (!looks.isEmpty()) {
            return WeightedRandom.getRandomItem(random, looks).orElseThrow().data().randomColors(random);
        }
        Map<Integer, DinosaurColor> colors = new HashMap<>();
        for (int region = 1; region <= REGIONS; region++) {
            if (uses(region)) {
                colors.put(region, WeightedRandom.getRandomItem(random, regions.get(region - 1)).orElseThrow().data());
            }
        }
        return colors;
    }
}
