package net.axelwf.dinomod.entity;

/** What a species does about whoever comes to its wild nest or takes something from it. */
public enum NestDefence {
    /** The parents warn first and then attack. */
    PARENTS,
    /** The same, but the whole family goes after a thief. For small ones, of which two would not stop anybody. */
    EVERYBODY,
    /** Nobody minds. They only come and stare at a thief, see {@link net.axelwf.dinomod.entity.ai.CuriousGoal}. */
    STARE
}
