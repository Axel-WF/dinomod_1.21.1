package net.axelwf.dinomod.entity;

/**
 * For species that bear their young alive.
 *
 * @param minutes how long a mother carries them. An egg of an animal of that size takes 30 minutes for a small one, 45 for a medium one and 60 for a giant
 * @param twins how often there are two, from 0 to 1
 */
public record Gestation(int minutes, float twins) implements Offspring {
    /** Compared to how long she carries them. Who lays eggs rests while they hatch, so she is not much slower. */
    private static final float BREAK = 0.5F;
    private static final int SMALL = 30;
    private static final int MEDIUM = 45;

    @Override
    public float breakMinutes() {
        return minutes * BREAK;
    }

    @Override
    public int herdPoints() {
        return minutes <= SMALL ? 1 : minutes <= MEDIUM ? 2 : DinosaurSpecies.MOST_HERD_POINTS;
    }

    @Override
    public Delivery delivery(DinosaurEntity mother) {
        return new Carrying(mother, this);
    }
}
