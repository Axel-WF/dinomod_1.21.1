package net.axelwf.dinomod.entity;

import java.util.List;
import net.minecraft.util.RandomSource;
import net.minecraft.util.random.WeightedEntry;
import net.minecraft.util.random.WeightedRandom;

/**
 * The colors a species has in the wild, for regions 1 to {@link #REGIONS}. What a region covers is up to the species:
 * it is drawn in its region map. The first color of a region is the default. A region without colors is unused.
 */
public record ColorPalette(List<List<WeightedEntry.Wrapper<DinosaurColor>>> regions) {
    public static final int REGIONS = 6;

    public ColorPalette {
        if (regions.size() > REGIONS) {
            throw new IllegalArgumentException("Dinosaurs have at most " + REGIONS + " color regions");
        }
    }

    public static WeightedEntry.Wrapper<DinosaurColor> natural(DinosaurColor color, int weight) {
        return WeightedEntry.wrap(color, weight);
    }

    /** @param region from 1 */
    public boolean uses(int region) {
        return region <= regions.size() && !regions.get(region - 1).isEmpty();
    }

    public DinosaurColor defaultColor(int region) {
        return regions.get(region - 1).getFirst().data();
    }

    public DinosaurColor randomColor(int region, RandomSource random) {
        return WeightedRandom.getRandomItem(random, regions.get(region - 1)).orElseThrow().data();
    }
}
