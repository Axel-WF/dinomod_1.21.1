package net.axelwf.dinomod.entity;

/** How a species gets its young: out of eggs, see {@link net.axelwf.dinomod.egg.EggTraits}, or alive, see {@link Gestation}. */
public interface Offspring {
    /** How long a mother needs a break before the next time, in minutes. */
    float breakMinutes();

    /** What an animal of that size costs in a herd: small ones 1, medium ones 2 and giants 3. */
    int herdPoints();

    /** What a mother does once she has found a mate. Every animal has one of its own. */
    Delivery delivery(DinosaurEntity mother);
}
