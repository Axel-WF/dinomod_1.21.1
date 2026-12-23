package net.axelwf.dinomod.entity;

/** What a dinosaur can do at its age. Its size, shape and strength change smoothly instead, see {@link Growth}. */
public enum GrowthStage {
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

    /** How far it has to be grown, from 0 to 1. */
    float start() {
        return start;
    }
}
