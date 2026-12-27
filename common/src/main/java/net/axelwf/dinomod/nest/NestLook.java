package net.axelwf.dinomod.nest;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What a nest is built of. */
public enum NestLook implements StringRepresentable {
    TWIGS,
    /** Between rocks and kelp on the bottom of the sea. */
    SEA,
    /** Between corals in warm seas. */
    REEF;

    /** Whether it lies in water, for the eggs of fish. */
    public boolean isUnderWater() {
        return this != TWIGS;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
