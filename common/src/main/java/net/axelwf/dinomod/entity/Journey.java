package net.axelwf.dinomod.entity;

import java.util.ArrayDeque;
import java.util.Deque;
import net.minecraft.world.phys.Vec3;

/** What a dinosaur learns while it carries its rider around. Only getting somewhere counts: neither standing around, nor running in circles, nor back and forth. */
final class Journey {
    private static final int LOOK_INTERVAL = 20;
    /** How far a new place has to be from the last ones, in blocks, and how many of those it remembers. */
    private static final double STAGE = 64.0;
    private static final int REMEMBERED = 8;
    /** Ticks of travelling that are worth 1 experience. So a slow one learns as much in an hour as one that flies. */
    private static final float TICKS_PER_EXPERIENCE = 80.0F;
    /** However long it took to get to the next place. */
    private static final float MOST_PER_STAGE = 4.0F;

    private final DinosaurEntity dinosaur;
    private final Deque<Vec3> places = new ArrayDeque<>();
    private int since;
    private int lastLook;

    Journey(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Runs on the server. */
    void tick() {
        if (dinosaur.tickCount % LOOK_INTERVAL != 0 || dinosaur.riding().rider() == null) {
            return;
        }
        if (dinosaur.tickCount - lastLook > LOOK_INTERVAL) {
            // Somebody has just got on.
            since = dinosaur.tickCount;
        }
        lastLook = dinosaur.tickCount;
        Vec3 here = dinosaur.position();
        for (Vec3 place : places) {
            if (here.subtract(place).horizontalDistanceSqr() < STAGE * STAGE) {
                return;
            }
        }
        if (!places.isEmpty()) {
            dinosaur.levels().learn(Math.min((dinosaur.tickCount - since) / TICKS_PER_EXPERIENCE, MOST_PER_STAGE));
        }
        since = dinosaur.tickCount;
        places.addLast(here);
        if (places.size() > REMEMBERED) {
            places.removeFirst();
        }
    }
}
