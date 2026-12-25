package net.axelwf.dinomod.entity;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Which colors a male and a female of the same coat have, for each region from 1. A dinosaur gets the ones of its sex once and keeps them as its own.
 * They turn into those of the other sex when it is a child of that sex, or a command changes it. All other colors look the same on both.
 *
 * @param ofFemales whether the palette lists the colors of females, and not those of males
 * @param hers what each color of a male is on a female
 * @param his the opposite
 */
record ColorPairs(boolean ofFemales, Map<Integer, Map<DinosaurColor, DinosaurColor>> hers, Map<Integer, Map<DinosaurColor, DinosaurColor>> his) {
    /** The same and one more region. The colors come in pairs: one that the palette lists, and that of the other sex. */
    static ColorPairs with(ColorPairs before, boolean ofFemales, int region, DinosaurColor... colors) {
        Map<DinosaurColor, DinosaurColor> there = new EnumMap<>(DinosaurColor.class);
        Map<DinosaurColor, DinosaurColor> back = new EnumMap<>(DinosaurColor.class);
        for (int i = 0; i < colors.length; i += 2) {
            if (there.put(colors[i], colors[i + 1]) != null || back.put(colors[i + 1], colors[i]) != null) {
                throw new IllegalArgumentException(colors[i] + " and " + colors[i + 1] + " in region " + region + ": each color can only be in one pair");
            }
        }
        Map<Integer, Map<DinosaurColor, DinosaurColor>> hers = new HashMap<>(before == null ? Map.of() : before.hers);
        Map<Integer, Map<DinosaurColor, DinosaurColor>> his = new HashMap<>(before == null ? Map.of() : before.his);
        hers.put(region, ofFemales ? back : there);
        his.put(region, ofFemales ? there : back);
        return new ColorPairs(ofFemales, hers, his);
    }

    /** @param female who gets it. It comes from the other sex */
    DinosaurColor turned(int region, DinosaurColor color, boolean female) {
        return (female ? hers : his).getOrDefault(region, Map.of()).getOrDefault(color, color);
    }

    /** Those of both sexes. */
    Stream<DinosaurColor> all(int region) {
        return Stream.of(hers, his).flatMap(colors -> colors.getOrDefault(region, Map.of()).values().stream());
    }
}
