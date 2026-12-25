package net.axelwf.dinomod.entity;

/**
 * What a species has that lays no eggs: its young are won over by hand, see {@link HandFeeding}. Grown ones never are.
 *
 * @param meals whole meals until a young one trusts whoever fed it
 * @param pause ticks it chews after each of them
 * @param herdPoints what one of them costs in a herd. For everybody else that is the size of their eggs
 * @param whimper what a young one sounds like that has lost its parents
 * @param gestation how long a mother carries her young, and how often there are two
 */
public record Mammal(int meals, int pause, int herdPoints, DinosaurSounds.Sound whimper, Gestation gestation) {
}
