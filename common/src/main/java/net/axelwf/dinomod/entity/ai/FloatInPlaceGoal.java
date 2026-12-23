package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Stays where it was told to in the water, at the surface or under it, against any current. On land that is up to vanilla's goal. */
public final class FloatInPlaceGoal extends Goal {
    /** How far it lets itself drift, in blocks. */
    private static final double DRIFT = 2.5;

    private final DinosaurEntity dinosaur;
    private Vec3 place = Vec3.ZERO;

    public FloatInPlaceGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        return dinosaur.isTame() && dinosaur.isOrderedToSit() && dinosaur.isInWater();
    }

    @Override
    public void start() {
        dinosaur.getNavigation().stop();
        place = dinosaur.position();
    }

    @Override
    public void tick() {
        if (dinosaur.isDiving()) {
            // Nothing moves it down there.
            place = dinosaur.position();
        } else if (place.subtract(dinosaur.position()).horizontalDistance() > DRIFT) {
            dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, 1.0);
        }
    }
}
