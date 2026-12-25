package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Lies on its belly in the sun, by day, and if it lives at the water on the shore. One with a nest lies down next to that. For wild ones with the animation {@code sunbathe}. */
public final class BaskGoal extends Goal {
    /** How long it stays, in ticks. */
    private static final int SHORTEST = 1200;
    private static final int LONGER = 1800;
    /** Room between the middle of its nest and its body, in blocks, and how long it tries to get there. */
    private static final double ROOM = 7.0;
    private static final double ARRIVAL_DISTANCE = 3.0;
    private static final int WALK_TICKS = 300;

    private final DinosaurEntity dinosaur;
    private final int rest;
    private final double shore;
    private int endAt;
    private int walkUntil;

    /**
     * @param rest how long it takes until it lies down, on average, in ticks
     * @param shore how close the water has to be, in blocks, or 0 if that does not matter
     */
    public BaskGoal(DinosaurEntity dinosaur, int rest, double shore) {
        this.dinosaur = dinosaur;
        this.rest = rest;
        this.shore = shore;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private boolean isSunny() {
        return dinosaur.level().isDay() && !dinosaur.level().isRaining() && dinosaur.level().canSeeSky(BlockPos.containing(dinosaur.getEyePosition()));
    }

    private boolean isPossible() {
        return !dinosaur.isTame() && dinosaur.getTarget() == null && dinosaur.threat() == null && dinosaur.onGround() && !dinosaur.isInDeepWater() && isSunny();
    }

    @Override
    public boolean canUse() {
        return isPossible() && dinosaur.getRandom().nextInt(reducedTickDelay(rest)) == 0 && (shore == 0.0 || Shore.isNear(dinosaur.level(), dinosaur.position(), shore));
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.tickCount < endAt && isPossible();
    }

    @Override
    public void start() {
        endAt = dinosaur.tickCount + SHORTEST + dinosaur.getRandom().nextInt(LONGER);
        walkUntil = 0;
        if (dinosaur.hasRestriction()) {
            Vec3 nest = Vec3.atBottomCenterOf(dinosaur.getRestrictCenter());
            Vec3 away = dinosaur.position().subtract(nest).multiply(1.0, 0.0, 1.0);
            Vec3 place = nest.add((away.lengthSqr() < 1.0 ? dinosaur.forward() : away.normalize()).scale(ROOM));
            if (place.subtract(dinosaur.position()).horizontalDistance() > ARRIVAL_DISTANCE && dinosaur.getNavigation().moveTo(place.x, place.y, place.z, 1.0)) {
                walkUntil = dinosaur.tickCount + WALK_TICKS;
            }
        }
    }

    @Override
    public void stop() {
        dinosaur.stopIdling();
        dinosaur.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (dinosaur.tickCount < walkUntil && !dinosaur.getNavigation().isDone()) {
            return;
        }
        // Only a hiss gets it up for a moment.
        dinosaur.getNavigation().stop();
        if (!dinosaur.isActing()) {
            dinosaur.perform(DinosaurAction.SUNBATHE);
        }
    }
}
