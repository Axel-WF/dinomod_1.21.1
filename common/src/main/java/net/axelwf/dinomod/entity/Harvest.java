package net.axelwf.dinomod.entity;

import java.util.function.Function;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/**
 * What a tame one gives to whoever uses the right thing on it, see {@link Harvesting}.
 *
 * @param tool what that takes. It wears out if it can, or else one of them is used up
 * @param yield what comes out of this one, asked anew each time
 * @param pause ticks until there is more
 * @param needsFood whether that takes only two thirds of the time while it is well fed
 * @param onlyFemales whether males have none
 */
public record Harvest(Item tool, Function<DinosaurEntity, ItemStack> yield, int pause, SoundEvent sound, boolean needsFood, boolean onlyFemales) {
    public Harvest(Item tool, Function<DinosaurEntity, ItemStack> yield, int pause, SoundEvent sound, boolean needsFood) {
        this(tool, yield, pause, sound, needsFood, false);
    }

    public Harvest(Item tool, Function<DinosaurEntity, ItemStack> yield, int pause, SoundEvent sound) {
        this(tool, yield, pause, sound, false);
    }

    /** Like milk. */
    public static Harvest ofFemales(Item tool, Function<DinosaurEntity, ItemStack> yield, int pause, SoundEvent sound) {
        return new Harvest(tool, yield, pause, sound, false, true);
    }

    /** Wool, with shears, in the color of a region. Until it grows back, all bones whose names begin with {@code hair_} are gone, see {@link DinosaurSpecies#coat}. */
    public static Harvest ofWool(int least, int most, int pause, int region) {
        return new Harvest(Items.SHEARS, dinosaur -> new ItemStack(dinosaur.color(region).wool(), dinosaur.getRandom().nextIntBetweenInclusive(least, most)), pause, SoundEvents.SHEEP_SHEAR, true);
    }
}
