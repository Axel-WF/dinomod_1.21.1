package net.axelwf.dinomod.entity;

import java.util.List;
import org.jetbrains.annotations.Nullable;

/**
 * What a species does on the ground when it attacks. Meat eaters bite, and every plant eater has a move of its own.
 *
 * @param high for big targets
 * @param low for small ones, down to the ground
 * @param running without slowing down
 * @param lift how fast whatever it hits flies up, in blocks per tick
 * @param whip what it does to whoever is behind it, or null if it leaves them alone
 * @param around what it does to whoever is beside or behind it, with a move for each side, or null
 */
public record Attacks(DinosaurAction high, DinosaurAction low, DinosaurAction running, float lift, @Nullable Whip whip, @Nullable Around around) {
    public Attacks(DinosaurAction high, DinosaurAction low, DinosaurAction running, float lift, @Nullable Whip whip) {
        this(high, low, running, lift, whip, null);
    }

    public static final Attacks BITES = new Attacks(DinosaurAction.BITE, DinosaurAction.BITE_LOW, DinosaurAction.BITE_RUN, 0.0F, null);
    /** One sweep from the ground to above the head, so it hits big and small targets alike. */
    public static final Attacks UPPERCUTS = new Attacks(DinosaurAction.UPPERCUT, DinosaurAction.UPPERCUT, DinosaurAction.UPPERCUT_RUN, 0.6F, null);

    /** It bites in front of it, snaps to both sides, and hits with its tail behind it. */
    public static Attacks bitesAround(Around around) {
        return new Attacks(DinosaurAction.BITE, DinosaurAction.BITE_LOW, DinosaurAction.BITE_RUN, 0.0F, null, around);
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

    /**
     * A snap to each side, and a sweep of the tail to each side.
     *
     * @param snap what a snap reaches, counted along its direction
     * @param snapAngle degrees between where its body faces and that direction
     * @param sweep what the tail reaches
     * @param sweepAngle the same for that
     */
    public record Around(Mount.BiteArea snap, float snapAngle, Mount.BiteArea sweep, float sweepAngle) {
        public static final List<DinosaurAction> MOVES = List.of(DinosaurAction.SNAP_LEFT, DinosaurAction.SNAP_RIGHT, DinosaurAction.TAIL_WHIP_LEFT, DinosaurAction.TAIL_WHIP_RIGHT);

        Mount.BiteArea area(DinosaurAction move) {
            return move.isWhip() ? sweep : snap;
        }

        /** Degrees from where its body faces, positive to its right. */
        float angle(DinosaurAction move) {
            float angle = move.isWhip() ? sweepAngle : snapAngle;
            return move == DinosaurAction.SNAP_LEFT || move == DinosaurAction.TAIL_WHIP_LEFT ? -angle : angle;
        }
    }
}
