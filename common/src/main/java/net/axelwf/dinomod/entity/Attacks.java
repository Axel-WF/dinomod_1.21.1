package net.axelwf.dinomod.entity;

/**
 * What a species does on the ground when it attacks. Meat eaters bite, and every plant eater has a move of its own.
 *
 * @param high for big targets
 * @param low for small ones, down to the ground
 * @param running without slowing down
 * @param lift how fast whatever it hits flies up, in blocks per tick
 */
public record Attacks(DinosaurAction high, DinosaurAction low, DinosaurAction running, float lift) {
    public static final Attacks BITES = new Attacks(DinosaurAction.BITE, DinosaurAction.BITE_LOW, DinosaurAction.BITE_RUN, 0.0F);
    /** One sweep from the ground to above the head, so it hits big and small targets alike. */
    public static final Attacks UPPERCUTS = new Attacks(DinosaurAction.UPPERCUT, DinosaurAction.UPPERCUT, DinosaurAction.UPPERCUT_RUN, 0.6F);
}
