package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Gets back into the water when something hurts it on land, when it is afraid, or when it has followed its prey too far. For wild ones that belong there. */
public final class ReturnToWaterGoal extends Goal {
    private static final int LOOK_INTERVAL = 10;
    private static final int PATH_INTERVAL = 30;
    private static final int PATIENCE = 600;
    private static final int HURT_TICKS = 100;
    /** It stops walking a bit closer than this. The water has room for its body all the way out to here. */
    private static final double ARRIVAL_DISTANCE = 0.5;
    private static final double WALK = 1.2;
    /** Times its width, from where on it does not run any more, or a heavy one runs right through a narrow stream. */
    private static final double SLOW_DOWN = 1.5;

    private final DinosaurEntity dinosaur;
    private final Haunt haunt;
    private final double speed;
    private final double far;
    private Vec3 place = Vec3.ZERO;
    /** Whether the water there carries it. Someone big only stands in some. */
    private boolean swims;
    private int nextLook;
    private int nextPath;
    private int giveUpAt;

    /**
     * @param speed multiple of its movement speed when it is in a hurry
     * @param far how far from the water it goes at most, in blocks
     */
    public ReturnToWaterGoal(DinosaurEntity dinosaur, Haunt haunt, double speed, double far) {
        this.dinosaur = dinosaur;
        this.haunt = haunt;
        this.speed = speed;
        this.far = far;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    private boolean isHurried() {
        return dinosaur.threat() != null || dinosaur.tickCount - dinosaur.getLastHurtByMobTimestamp() < HURT_TICKS && dinosaur.getLastHurtByMob() != null;
    }

    private boolean isInWater() {
        return dinosaur.crawls() ? dinosaur.isInWater() : dinosaur.isInDeepWater();
    }

    /** One that can swim there goes on until it does. In the shallows at the edge it would be back on land with the next step. */
    private boolean isHome() {
        return swims ? dinosaur.diving().isSwimming() : isInWater();
    }

    private boolean isThere() {
        return dinosaur.onGround() && place.subtract(dinosaur.position()).horizontalDistance() <= ARRIVAL_DISTANCE;
    }

    @Override
    public boolean canUse() {
        if (dinosaur.isTame() || dinosaur.tickCount < nextLook || isInWater()) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        haunt.lookAround();
        if (!isHurried() && Shore.isNear(dinosaur.level(), dinosaur.position(), far)) {
            return false;
        }
        Haunt.Spot water = haunt.nearest();
        if (water == null) {
            return false;
        }
        place = water.place();
        swims = haunt.canSwimIn(water);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !dinosaur.isTame() && !isHome() && dinosaur.tickCount < giveUpAt && !isThere();
    }

    @Override
    public void start() {
        giveUpAt = dinosaur.tickCount + PATIENCE;
        nextPath = 0;
        dinosaur.stopIdling();
    }

    @Override
    public void stop() {
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        if (isThere() && !isInWater()) {
            // Since it last looked, the water has gone.
            haunt.forget();
        }
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        double pace = isHurried() && place.subtract(dinosaur.position()).horizontalDistance() > dinosaur.getBbWidth() * SLOW_DOWN ? speed : WALK;
        if (((DinosaurNavigation) dinosaur.getNavigation()).canWalkStraightTo(place)) {
            dinosaur.getNavigation().stop();
            dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, pace);
        } else if (dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            dinosaur.getNavigation().moveTo(place.x, place.y, place.z, pace);
        }
    }
}
