package net.axelwf.dinomod.entity;

/**
 * What a species has that lays no eggs: its young are won over by hand, see {@link HandFeeding}. Grown ones never are.
 *
 * @param meals whole meals until a young one trusts whoever fed it
 * @param pause ticks it chews after each of them
 * @param herdPoints what one of them costs in a herd. For everybody else that is the size of their eggs
 * @param whimper what a young one sounds like that has lost its parents
 * @param gestation how long a mother carries her young, and how often there are two
 * @param guarded whether nobody gets to feed the young while a grown one is around
 * @param visited whether the young live alone, and their mother only comes back now and then, see {@link MotherVisits}
 */
public record Mammal(int meals, int pause, int herdPoints, DinosaurSounds.Sound whimper, Gestation gestation, boolean guarded, boolean visited) {
    /** One whose grown ones keep everybody away. */
    public Mammal(int meals, int pause, int herdPoints, DinosaurSounds.Sound whimper, Gestation gestation) {
        this(meals, pause, herdPoints, whimper, gestation, true, false);
    }

    /** The same, but its grown ones only watch. */
    public Mammal trusting() {
        return new Mammal(meals, pause, herdPoints, whimper, gestation, false, visited);
    }

    /** The same, but its young live alone and their mother comes back to look after them. */
    public Mammal withVisits() {
        return new Mammal(meals, pause, herdPoints, whimper, gestation, guarded, true);
    }
}
