package net.axelwf.dinomod.platform;

import dev.architectury.injectables.annotations.ExpectPlatform;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Everything that holds items and takes them from pipes, also from other mods. Each loader has its own way to ask for that. */
public final class ItemStorages {
    private ItemStorages() {
    }

    /** @param side of the block that is asked */
    @ExpectPlatform
    public static boolean exists(Level level, BlockPos pos, Direction side) {
        throw new AssertionError();
    }

    /** Puts these in, and returns what does not fit. */
    @ExpectPlatform
    public static ItemStack insert(Level level, BlockPos pos, Direction side, ItemStack stack) {
        throw new AssertionError();
    }

    /** From 0 to 1. */
    @ExpectPlatform
    public static float fullness(Level level, BlockPos pos, Direction side) {
        throw new AssertionError();
    }
}
