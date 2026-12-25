package net.axelwf.dinomod.entity;

import java.util.Arrays;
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
 * @param pairs which of these colors look different on the other sex, or null if none does
 * @param snow what wild ones look like where it snows, or null if that makes no difference. Their young inherit it like any other colors
 */
public record ColorPalette(List<List<WeightedEntry.Wrapper<DinosaurColor>>> regions, List<WeightedEntry.Wrapper<ColorPalette>> looks, @Nullable ColorPairs pairs, @Nullable ColorPalette snow) {
    public static final int REGIONS = 6;

    public ColorPalette {
        if (regions.size() > REGIONS) {
            throw new IllegalArgumentException("Dinosaurs have at most " + REGIONS + " color regions");
        }
    }

    public ColorPalette(List<List<WeightedEntry.Wrapper<DinosaurColor>>> regions) {
        this(regions, List.of(), null, null);
    }

    /** The first one is the default. All of them use the same regions. */
    public static ColorPalette oneOf(List<WeightedEntry.Wrapper<ColorPalette>> looks) {
        return new ColorPalette(looks.getFirst().data().regions(), looks, null, null);
    }

    /** The same species with a winter coat. */
    ColorPalette inSnow(ColorPalette snow) {
        return new ColorPalette(regions, looks, pairs, snow);
    }

    /**
     * What a female has instead. Then the colors in this palette are those of males.
     *
     * @param colors one of a male and that of a female, again and again. Each only once on its side, because they turn both ways
     */
    ColorPalette hers(int region, DinosaurColor... colors) {
        return new ColorPalette(regions, looks, ColorPairs.with(pairs, false, region, colors), snow);
    }

    /** The opposite: what a male has instead of the colors in this palette, which are those of females. One of hers and one of his, again and again. */
    ColorPalette his(int region, DinosaurColor... colors) {
        return new ColorPalette(regions, looks, ColorPairs.with(pairs, true, region, colors), snow);
    }

    /** What these colors of the other sex look like on this one. */
    public Map<Integer, DinosaurColor> turned(Map<Integer, DinosaurColor> colors, boolean female) {
        if (pairs == null) {
            return colors;
        }
        Map<Integer, DinosaurColor> turned = new HashMap<>();
        colors.forEach((region, color) -> turned.put(region, pairs.turned(region, color, female)));
        return turned;
    }

    /** Takes colors from this list, and turns them into those of this sex. */
    private Map<Integer, DinosaurColor> asListed(Map<Integer, DinosaurColor> colors, boolean female) {
        return pairs == null || pairs.ofFemales() == female ? colors : turned(colors, female);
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

    private DinosaurColor first(int region) {
        return regions.get(region - 1).getFirst().data();
    }

    public DinosaurColor defaultColor(int region, boolean female) {
        return asListed(Map.of(region, first(region)), female).get(region);
    }

    public Map<Integer, DinosaurColor> defaultColors(boolean female) {
        return asListed(IntStream.rangeClosed(1, REGIONS).filter(this::uses).boxed().collect(Collectors.toMap(region -> region, this::first)), female);
    }

    /** Every color this region never has in the wild, apart from those that look nearly like one it does have. */
    public List<DinosaurColor> strangeColors(int region) {
        Stream<DinosaurColor> common = Stream.concat(all(), snow == null ? Stream.empty() : snow.all())
            .flatMap(look -> look.regions().get(region - 1).stream()).map(WeightedEntry.Wrapper::data);
        List<DinosaurColor> natural = Stream.concat(common, pairs == null ? Stream.empty() : pairs.all(region)).toList();
        return Arrays.stream(DinosaurColor.values()).filter(color -> natural.stream().noneMatch(color::resembles)).toList();
    }

    private Stream<ColorPalette> all() {
        return looks.isEmpty() ? Stream.of(this) : looks.stream().map(WeightedEntry.Wrapper::data);
    }

    /** The same for a wild one in this place. */
    public Map<Integer, DinosaurColor> randomColors(RandomSource random, boolean female, Level level, BlockPos pos) {
        return asListed((snow != null && level.getBiome(pos).value().coldEnoughToSnow(pos) ? snow : this).pick(random), female);
    }

    /** One for each region it uses. */
    public Map<Integer, DinosaurColor> randomColors(RandomSource random, boolean female) {
        return asListed(pick(random), female);
    }

    private Map<Integer, DinosaurColor> pick(RandomSource random) {
        if (!looks.isEmpty()) {
            return WeightedRandom.getRandomItem(random, looks).orElseThrow().data().pick(random);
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
