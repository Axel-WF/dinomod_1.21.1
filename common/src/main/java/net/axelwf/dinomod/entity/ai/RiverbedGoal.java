package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Small ones that live in shallow water, wild or told to wander: a short way, and then a long rest flat on the bottom, with the animation {@code sunbathe}. */
public final class RiverbedGoal extends Goal {
    private static final SwimRoute ROUTE = new SwimRoute(3.0, 12.0, 0.3, 0.5, 0.1F);
    private static final double ARRIVAL_DISTANCE = 1.0;
    /** Gives up getting somewhere after this. */
    private static final int PATIENCE = 200;
    private static final float REST_CHANCE = 0.4F;
    private static final int SHORTEST = 200;
    private static final int LONGER = 600;
    /** How hard it presses down so that it does not drift up, in blocks. */
    private static final double SINK = -1.0;

    private final DinosaurEntity dinosaur;
    private @Nullable Vec3 place;
    private boolean resting;
    private int until;

    public RiverbedGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return dinosaur.residing().roamsFreely() && dinosaur.threat() == null && dinosaur.diving().isSwimming();
    }

    @Override
    public void start() {
        next();
    }

    @Override
    public void stop() {
        dinosaur.stopIdling();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (dinosaur.tickCount >= until || place != null && place.distanceTo(dinosaur.diving().center()) < ARRIVAL_DISTANCE) {
            next();
        }
        if (place != null) {
            dinosaur.diving().swimTowards(place, dinosaur.diving().motion().speed());
            return;
        }
        dinosaur.diving().swim(new Course(dinosaur.getYRot(), 0.0F, 0.0F, true), SINK);
        if (dinosaur.onGround() && !dinosaur.isActing()) {
            dinosaur.perform(DinosaurAction.SUNBATHE);
        }
    }

    private void next() {
        dinosaur.stopIdling();
        resting = !resting && dinosaur.getRandom().nextFloat() < REST_CHANCE;
        place = resting ? null : ROUTE.next(dinosaur);
        until = dinosaur.tickCount + (place == null ? SHORTEST + dinosaur.getRandom().nextInt(LONGER) : PATIENCE);
    }
}
