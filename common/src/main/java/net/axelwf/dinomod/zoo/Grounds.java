package net.axelwf.dinomod.zoo;

import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The land that somebody strolls around on instead of following anyone. */
public interface Grounds {
    boolean contains(Vec3 place);

    /** Any place on its ground, or null if there was none this time. */
    @Nullable Vec3 randomPlace(RandomSource random);

    /** Whether one can walk to all of it from everywhere. */
    boolean isConnected();
}
