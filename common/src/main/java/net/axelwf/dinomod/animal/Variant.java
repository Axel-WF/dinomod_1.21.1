package net.axelwf.dinomod.animal;

import net.minecraft.util.random.Weight;
import net.minecraft.util.random.WeightedEntry;

/**
 * One of the coats of a species. The first one of a species has the picture {@code textures/entity/<species>.png}, the others
 * {@code <species>_<name>.png}.
 *
 * @param name also the one it is saved under
 * @param weight how common it is
 */
public record Variant(String name, int weight) implements WeightedEntry {
    @Override
    public Weight getWeight() {
        return Weight.of(weight);
    }
}
