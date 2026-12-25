package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.animation.NeckReach;
import net.axelwf.dinomod.animation.Pose;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** Eating leaves out of a treetop. The animation is for the highest ones, and for all others the neck bends down on top of that. */
public final class Browsing {
    /** Degrees per tick. */
    private static final float SPEED = 5.0F;

    private final DinosaurEntity dinosaur;
    private final @Nullable Browse browse;
    private final int[] neck;
    private float bend;
    private float bendO;

    Browsing(DinosaurEntity dinosaur, @Nullable Browse browse) {
        this.dinosaur = dinosaur;
        this.browse = browse;
        this.neck = browse == null ? new int[0] : browse.neck().stream().mapToInt(dinosaur.species().skeleton()::index).toArray();
    }

    /** Where its mouth would have to get to for leaves at this height above its feet, or null if it cannot. In blocks at its own scale. */
    public @Nullable NeckReach.Place reach(double height) {
        if (browse == null) {
            return null;
        }
        float scale = dinosaur.getScale();
        float wanted = (float) height / scale;
        if (wanted < browse.lowest() || wanted > browse.reach().highest() + 0.5F / scale) {
            return null;
        }
        NeckReach.Place place = browse.reach().at(wanted);
        return new NeckReach.Place(place.bend(), place.height() * scale, place.ahead() * scale, place.side() * scale);
    }

    /** From its feet, in blocks. */
    public double highest() {
        return browse == null ? 0.0 : browse.reach().highest() * dinosaur.getScale();
    }

    public double lowest() {
        return browse == null ? 0.0 : browse.lowest() * dinosaur.getScale();
    }

    public int leaves() {
        return browse == null ? 0 : browse.leaves();
    }

    /** Starts to eat there. Returns whether it does. */
    public boolean start(NeckReach.Place place) {
        if (!dinosaur.perform(DinosaurAction.BROWSE)) {
            return false;
        }
        dinosaur.setBend(place.bend());
        return true;
    }

    /** Runs on every side. */
    void tick() {
        if (browse != null) {
            bendO = bend;
            bend = Mth.approach(bend, dinosaur.action() == DinosaurAction.BROWSE ? dinosaur.bend() : 0.0F, SPEED);
        }
    }

    void bend(Pose pose, float partialTick) {
        if (bend + bendO > 0.0F) {
            NeckReach.bend(pose, neck, Mth.lerp(partialTick, bendO, bend));
        }
    }
}
