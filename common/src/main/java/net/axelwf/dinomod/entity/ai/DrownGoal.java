package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Has prey in its jaws and nobody on its back: looks for deep water and drags it there. What happens then is up to {@link net.axelwf.dinomod.entity.Drowning}. */
public final class DrownGoal extends Goal {
    /** After that it takes what it has got. */
    private static final int PATIENCE = 240;
    /** It drags its prey away from the bank for at least this long, if there is water to go to. */
    private static final int LEAST_TICKS = 30;
    private static final int LOOK_INTERVAL = 20;
    private static final double ARRIVAL_DISTANCE = 2.0;
    /** How far in front of its middle its prey is, as a share of its length to that side. */
    private static final double MOUTH = 0.7;

    private final DinosaurEntity dinosaur;
    private @Nullable Vec3 place;
    private int ticks;

    public DrownGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return dinosaur.grasping().prey() != null;
    }

    @Override
    public void start() {
        ticks = 0;
        place = null;
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (dinosaur.drowning().isBusy()) {
            return;
        }
        if (ticks++ % LOOK_INTERVAL == 0) {
            place = Shore.findDeepWater(dinosaur, dinosaur.drowning().depth(), dinosaur.swimDepth(), dinosaur.bodyRadius() * MOUTH);
        }
        boolean arrived = place == null || ticks > PATIENCE || place.subtract(dinosaur.position()).horizontalDistance() < ARRIVAL_DISTANCE;
        if (dinosaur.drowning().isDeep() && (arrived || ticks > LEAST_TICKS && dinosaur.isAfloat() && dinosaur.drowning().isPreyOverWater())) {
            dinosaur.drowning().rollOver();
        } else if (arrived) {
            dinosaur.drowning().shake();
        } else {
            dinosaur.drowning().dragTo(place);
        }
    }
}
