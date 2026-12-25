package net.axelwf.dinomod.entity;

/** How a species gets its young: out of eggs, see {@link net.axelwf.dinomod.egg.EggTraits}, or alive, see {@link Gestation}. */
public interface Offspring {
    /** How long a mother needs a break before the next time, in minutes. */
    float breakMinutes();

    /** What a mother does once she has found a mate. Every animal has one of its own. */
    Delivery delivery(DinosaurEntity mother);
}
