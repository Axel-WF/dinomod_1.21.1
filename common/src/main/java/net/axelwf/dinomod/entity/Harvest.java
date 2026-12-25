package net.axelwf.dinomod.entity;

import java.util.function.Supplier;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * What a tame one gives to whoever uses the right thing on it, see {@link Harvesting}.
 *
 * @param tool what that takes. It wears out if it can, or else one of them is used up
 * @param yield what comes out, asked anew each time
 * @param pause ticks until there is more
 * @param needsFood whether that takes only two thirds of the time while it is well fed
 * @param onlyFemales whether males have none
 */
public record Harvest(Item tool, Supplier<ItemStack> yield, int pause, SoundEvent sound, boolean needsFood, boolean onlyFemales) {
    public Harvest(Item tool, Supplier<ItemStack> yield, int pause, SoundEvent sound, boolean needsFood) {
        this(tool, yield, pause, sound, needsFood, false);
    }

    public Harvest(Item tool, Supplier<ItemStack> yield, int pause, SoundEvent sound) {
        this(tool, yield, pause, sound, false);
    }

    /** Like milk. */
    public static Harvest ofFemales(Item tool, Supplier<ItemStack> yield, int pause, SoundEvent sound) {
        return new Harvest(tool, yield, pause, sound, false, true);
    }
}
