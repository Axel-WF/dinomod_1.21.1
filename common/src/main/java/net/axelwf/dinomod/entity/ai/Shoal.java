package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import org.jetbrains.annotations.Nullable;

/** Swimmers of one kind that keep together. One of them knows the way, and the others only keep their places around it, so a big one costs hardly more than a small one. */
public final class Shoal {
    /** No more than this many join each other, or in the end all of them would be in the same place. */
    private static final int MOST = 40;
    /** With fewer than this many they look for others. */
    private static final int FEW = 4;
    private static final double SIGHT = 16.0;
    /** From this far on it is on its own, in blocks. */
    private static final double LOST = 40.0;
    /** The same two for big ones, who are further apart, in lengths of a body from its middle. */
    private static final double BIG_SIGHT = 14.0;
    private static final double BIG_LOST = 18.0;
    /** Blocks to the edge for each of them, and how much more that is for bigger ones. */
    private static final double ROOM = 0.8;
    private static final double BODY_ROOM = 1.6;

    private DinosaurEntity leader;
    private int size = 1;
    /** How fast its slowest one swims without hurrying, in blocks per second. */
    private float slowest = Float.MAX_VALUE;

    private Shoal(DinosaurEntity leader) {
        this.leader = leader;
    }

    /** From the middle to the edge of so many like this one, in blocks. */
    public static double spread(DinosaurEntity dinosaur, int size) {
        return (ROOM + BODY_ROOM * dinosaur.bodyRadius()) * Math.cbrt(size);
    }

    private static double lost(DinosaurEntity dinosaur) {
        return Math.max(LOST, BIG_LOST * dinosaur.bodyRadius());
    }

    DinosaurEntity leader() {
        return leader;
    }

    float slowest() {
        return slowest;
    }

    double spread() {
        return spread(leader, size);
    }

    /** The one it belongs to from now on. Asks for the others only when there is a reason. */
    static Shoal of(DinosaurEntity dinosaur) {
        Shoal shoal = dinosaur.pack().shoal();
        if (shoal != null && shoal.leader == dinosaur) {
            List<DinosaurEntity> others = dinosaur.pack().mates(lost(dinosaur)).stream().filter(mate -> mate.pack().shoal() == shoal).toList();
            shoal.size = 1 + others.size();
            shoal.slowest = Float.MAX_VALUE;
            others.forEach(mate -> shoal.slowest = Math.min(shoal.slowest, mate.diving().motion().speed()));
            if (!dinosaur.growth().hasReached(GrowthStage.ADOLESCENT)) {
                // The young follow the old.
                others.stream().filter(mate -> mate.isDiving() && mate.growth().hasReached(GrowthStage.ADOLESCENT)).findFirst().ifPresent(mate -> shoal.leader = mate);
            }
            Shoal other = shoal.size < FEW ? shoal.findOther(dinosaur) : null;
            return other == null ? shoal : other.join();
        }
        if (shoal != null && shoal.leads(dinosaur)) {
            return shoal;
        }
        if (shoal != null && !shoal.leader.isAlive()) {
            // Somebody else has to know the way now. The next ones that notice find a new leader already.
            shoal.leader = dinosaur;
            return shoal;
        }
        Shoal other = shoal != null && shoal.leader.pack().shoal() != null && shoal.leader.pack().shoal().leads(dinosaur) ? shoal.leader.pack().shoal() : new Shoal(dinosaur).findOther(dinosaur);
        return other == null || other.size >= MOST ? new Shoal(dinosaur) : other.join();
    }

    private Shoal join() {
        size++;
        return this;
    }

    /** Whether this one still finds its way with the leader. */
    private boolean leads(DinosaurEntity dinosaur) {
        return leader.isAlive() && leader.isDiving() && leader.pack().shoal() == this && leader.closerThan(dinosaur, lost(dinosaur)) && (dinosaur.diving().isAquatic() || isInSameWater(dinosaur, leader));
    }

    /** The closest one around that is at least as big and has room, or null. */
    private @Nullable Shoal findOther(DinosaurEntity dinosaur) {
        return dinosaur.pack().mates(Math.max(SIGHT, BIG_SIGHT * dinosaur.bodyRadius())).stream()
            .filter(mate -> mate.isDiving() && mate.pack().shoal() != null && mate.pack().shoal() != this && mate.pack().shoal().size >= size && mate.pack().shoal().size < MOST && mate.pack().shoal().leads(dinosaur))
            .sorted(Comparator.comparingDouble(dinosaur::distanceToSqr)).filter(mate -> isInSameWater(dinosaur, mate)).findFirst().map(mate -> mate.pack().shoal()).orElse(null);
    }

    /** Those that can walk would follow it over land into the next pond. */
    private static boolean isInSameWater(DinosaurEntity dinosaur, DinosaurEntity mate) {
        return SwimRoute.isWaterBetween(dinosaur, dinosaur.diving().center(), mate.diving().center());
    }
}
