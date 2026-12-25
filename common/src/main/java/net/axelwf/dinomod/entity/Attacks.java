package net.axelwf.dinomod.entity;

import org.jetbrains.annotations.Nullable;

/**
 * What a species does on the ground when it attacks. Meat eaters bite, and every plant eater has a move of its own.
 *
 * @param high for big targets
 * @param low for small ones, down to the ground
 * @param running without slowing down
 * @param lift how fast whatever it hits flies up, in blocks per tick
 * @param whip what it does to whoever is behind it, or null if it leaves them alone
 */
public record Attacks(DinosaurAction high, DinosaurAction low, DinosaurAction running, float lift, @Nullable Whip whip) {
    public static final Attacks BITES = new Attacks(DinosaurAction.BITE, DinosaurAction.BITE_LOW, DinosaurAction.BITE_RUN, 0.0F, null);
    /** The same for small ones, who scare nobody, see {@link DinosaurEntity#isScary}. */
    public static final Attacks NIPS = new Attacks(DinosaurAction.BITE, DinosaurAction.BITE_LOW, DinosaurAction.BITE_RUN, 0.0F, null);
    /** One sweep from the ground to above the head, so it hits big and small targets alike. */
    public static final Attacks UPPERCUTS = uppercuts(0.6F);

    /** The same for smaller ones, who do not throw anybody that high. */
    public static Attacks uppercuts(float lift) {
        return new Attacks(DinosaurAction.UPPERCUT, DinosaurAction.UPPERCUT, DinosaurAction.UPPERCUT_RUN, lift, null);
    }

    /** It hits with its head, down to small ones and up to the chest of big ones. */
    public static Attacks headbutts(float lift) {
        return new Attacks(DinosaurAction.HEADBUTT, DinosaurAction.HEADBUTT, DinosaurAction.HEADBUTT_RUN, lift, null);
    }

    /** It never attacks anybody. */
    public static final Attacks NONE = new Attacks(DinosaurAction.NONE, DinosaurAction.NONE, DinosaurAction.NONE, 0.0F, null);

    public boolean isNone() {
        return this == NONE;
    }

    /** It rears up and kicks. That takes standing still, so on the run it only has its tail. */
    public static Attacks stomps(Mount.BiteArea behind) {
        return new Attacks(DinosaurAction.STOMP, DinosaurAction.STOMP, DinosaurAction.STOMP, 0.3F, new Whip(behind));
    }

    /** It turns around and hits with its tail, wherever the target is. */
    public static Attacks spins(Mount.BiteArea behind) {
        return new Attacks(DinosaurAction.SPIN, DinosaurAction.SPIN, DinosaurAction.SPIN, 0.35F, new Whip(behind));
    }

    /**
     * Sweeping its tail.
     *
     * @param area what it reaches, with distances counted backwards. The tail is too fast to check what it touches on the way
     */
    public record Whip(Mount.BiteArea area) {
    }
}
