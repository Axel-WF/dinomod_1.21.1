package net.axelwf.dinomod.entity;

import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Whoever kills one monster after the other in the same place learns less and less from it, so that a dark room is no school. Nothing of this is saved. */
final class KillingGround {
    /** How far from its first kill there still is the same place, in blocks. */
    private static final double SIZE = 16.0;
    /** So many in a row count in full. After as many more they are worth nothing. */
    private static final float FRESH = 20.0F;
    /** Ticks until it has forgotten one of them. */
    private static final float FORGETTING = 600.0F;

    private @Nullable Vec3 place;
    private float kills;
    private int lastKill;

    /** What one more here is worth, from 1 to 0. */
    float next(Vec3 here, int tick) {
        if (place == null || !place.closerThan(here, SIZE)) {
            place = here;
            kills = 0.0F;
        }
        kills = Math.max(kills - (tick - lastKill) / FORGETTING, 0.0F);
        lastKill = tick;
        float worth = Math.min(2.0F - kills / FRESH, 1.0F);
        kills = Math.min(kills + 1.0F, 2.0F * FRESH);
        return worth;
    }
}
