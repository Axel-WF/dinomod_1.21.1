package net.axelwf.dinomod.compendium;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.resources.ResourceLocation;

/**
 * The first time somebody saw a species.
 *
 * @param day of the world, from 1
 * @param distance in blocks
 * @param noticed whether it had seen him as well
 */
public record Sighting(int day, ResourceLocation biome, int distance, boolean noticed) {
    public static final Codec<Sighting> CODEC = RecordCodecBuilder.create(sighting -> sighting.group(
        Codec.INT.fieldOf("day").forGetter(Sighting::day),
        ResourceLocation.CODEC.fieldOf("biome").forGetter(Sighting::biome),
        Codec.INT.fieldOf("distance").forGetter(Sighting::distance),
        Codec.BOOL.fieldOf("noticed").forGetter(Sighting::noticed)
    ).apply(sighting, Sighting::new));
}
