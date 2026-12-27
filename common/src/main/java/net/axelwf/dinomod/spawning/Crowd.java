package net.axelwf.dinomod.spawning;

/** Everybody who shares room around a player: those of one {@link SpawnRule.Realm size} on land and in rivers, or those of one part of {@link SeaCrowd the sea}. */
sealed interface Crowd permits SpawnRule.Realm, SeaCrowd {
    /** How many whole groups of the same kind there may be. */
    int groups();

    /** How many groups live in a new square of land, on average. */
    float settled();

    /** How likely a group comes with a look, as long as less than {@link #plenty} of the room is taken. */
    float chance();

    /** Together with nobody else, a species with this weight comes at the first opportunity. */
    int rarity();

    /** How many there are at least close to a player who stays in one place, or 0 if that is up to chance. */
    int near();

    /** What counts as close for that, in blocks. */
    double surroundings();

    /** How far from a player they are counted, in blocks. */
    default double area() {
        return Census.AREA;
    }

    /** Share of the room from which on they come more seldom. */
    default float plenty() {
        return 0.5F;
    }

    /** Whether they are gone with the land they were in, and others live there when it is loaded again. Nothing of them is saved. */
    default boolean isFleeting() {
        return false;
    }

    /** How many of a group appear in one tick. */
    default int pace() {
        return 1;
    }
}
