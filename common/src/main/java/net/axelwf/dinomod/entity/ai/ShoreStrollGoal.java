package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.util.LandRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Strolls along the shore when there is one nearby, and anywhere otherwise. */
public final class ShoreStrollGoal extends WaterAvoidingRandomStrollGoal {
    private static final int TRIES = 4;
    private static final int DISTANCE = 16;
    private static final int HEIGHT = 7;
    /** Water this close makes a place part of the shore, in blocks. */
    private static final double SHORE_WIDTH = 6.0;
    private static final int DIRECTIONS = 6;

    private final DinosaurEntity dinosaur;
    private final Haunt haunt;

    public ShoreStrollGoal(DinosaurEntity dinosaur, double speed, Haunt haunt) {
        super(dinosaur, speed);
        this.dinosaur = dinosaur;
        this.haunt = haunt;
    }

    @Override
    protected @Nullable Vec3 getPosition() {
        Haunt.Spot shore = haunt.shore();
        if (dinosaur.isTame() || shore == null) {
            return super.getPosition();
        }
        Vec3 nearest = null;
        for (int i = 0; i < TRIES; i++) {
            Vec3 place = LandRandomPos.getPos(dinosaur, DISTANCE, HEIGHT);
            if (place != null && isAtShore(place)) {
                return place;
            }
            if (place != null && (nearest == null || place.distanceToSqr(shore.place()) < nearest.distanceToSqr(shore.place()))) {
                nearest = place;
            }
        }
        return nearest;
    }

    private boolean isAtShore(Vec3 place) {
        for (int i = 0; i < DIRECTIONS; i++) {
            Vec3 beside = place.add(Vec3.directionFromRotation(0.0F, i * 360.0F / DIRECTIONS).scale(SHORE_WIDTH));
            Haunt.Spot spot = haunt.spotAt(beside.x, beside.z);
            if (spot != null && spot.depth() > 0) {
                return true;
            }
        }
        return false;
    }
}
