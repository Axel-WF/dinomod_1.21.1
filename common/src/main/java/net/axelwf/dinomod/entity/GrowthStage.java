package net.axelwf.dinomod.entity;

import java.util.Locale;
import net.minecraft.util.StringRepresentable;

/** What a dinosaur can do at its age. Its size, shape and strength change smoothly instead, see {@link Growth}. */
public enum GrowthStage implements StringRepresentable {
    /** Follows its owner and runs from whoever hurts it. */
    BABY(0.0F),
    /** Defends itself and its owner. */
    JUVENILE(0.1F),
    /** Hunts, flies and carries a rider. */
    ADOLESCENT(0.5F),
    /** Breaks trees. */
    ADULT(1.0F);

    private final float start;

    GrowthStage(float start) {
        this.start = start;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @param grown from 0 to 1 */
    public static GrowthStage of(float grown) {
        GrowthStage[] stages = values();
        int last = stages.length - 1;
        while (grown < stages[last].start) {
            last--;
        }
        return stages[last];
    }

    /** How far it has to be grown, from 0 to 1. */
    float start() {
        return start;
    }
}
