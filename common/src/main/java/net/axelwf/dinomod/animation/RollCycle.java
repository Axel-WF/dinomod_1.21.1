package net.axelwf.dinomod.animation;

import net.minecraft.util.Mth;

/** How often a ball has turned over. That follows the distance. When it stops in the middle of a turn, the rest of it happens right away, because it can only open up the way it closed. */
public final class RollCycle {
    /** Turns per tick for that rest, which is at most half of one. */
    private static final float FINISHING = 0.125F;

    private float turns;
    private float turnsO;

    /**
     * @param covered share of a turn it rolled in this tick, negative when backwards
     * @param rolling whether it is a ball that the ground moves
     */
    public void tick(float covered, boolean rolling) {
        turnsO = turns;
        turns = rolling ? turns + covered : Mth.approach(turns, Math.round(turns), FINISHING);
    }

    public float turns(float partialTick) {
        return Mth.lerp(partialTick, turnsO, turns);
    }

    /** How far it is from the next or the last whole turn, from 0 to 0.5. */
    public float missing() {
        return Math.abs(turns - Math.round(turns));
    }

    /** Turns the whole body of a pose over. */
    public void apply(Pose pose, int body, float partialTick) {
        float part = Mth.frac(turns(partialTick));
        if (part > 0.0F) {
            pose.rotate(body, part * Mth.TWO_PI, 0.0F, 0.0F);
        }
    }
}
