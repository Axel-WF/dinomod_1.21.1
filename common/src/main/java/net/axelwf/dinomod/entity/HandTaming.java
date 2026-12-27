package net.axelwf.dinomod.entity;

/**
 * How a species is won over with food from a hand, see {@link HandFeeding}. Mammals have this from their {@link Mammal}, others say it in
 * {@link DinosaurEntity#handTaming}.
 *
 * @param meals whole meals until it trusts whoever fed it
 * @param pause ticks it chews after each of them
 * @param atAnyAge whether grown ones trust as well
 * @param guarded whether nobody gets to feed the young while a grown one is around that does not trust anybody
 * @param whimper what a young one sounds like that has lost its parents
 */
public record HandTaming(int meals, int pause, boolean atAnyAge, boolean guarded, DinosaurSounds.Sound whimper) {
}
