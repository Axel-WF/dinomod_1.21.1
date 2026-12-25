package net.axelwf.dinomod.animation;

/**
 * Something a small animal does apart from standing, walking, running and falling.
 *
 * @param animation its name, without that of the species
 * @param loops whether it goes on until something ends it. The others stand still in their last pose
 * @param looksAround whether the head still follows what the animal looks at
 * @param fade seconds until the body is in it, and out of it again
 */
public record Move(String animation, boolean loops, boolean looksAround, float fade) {
    private static final float QUICK = 0.15F;

    /** Plays from start to end and has its own idea of where to look. */
    public static Move once(String animation) {
        return new Move(animation, false, false, QUICK);
    }

    public static Move loop(String animation) {
        return new Move(animation, true, false, QUICK);
    }
}
