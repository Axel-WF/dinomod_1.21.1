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
    private static final double ARRIVAL_DISTANCE = 3.0;
    private static final double WALK = 1.2;

    private final DinosaurEntity dinosaur;
    private final Haunt haunt;
    private final double speed;
    private final double far;
    private Vec3 place = Vec3.ZERO;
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

    @Override
    public boolean canUse() {
        if (dinosaur.isTame() || dinosaur.tickCount < nextLook || dinosaur.isInDeepWater()) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        haunt.lookAround();
        if (haunt.water() == null || !isHurried() && Shore.isNear(dinosaur.level(), dinosaur.position(), far)) {
            return false;
        }
        place = haunt.water().place();
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !dinosaur.isTame() && !dinosaur.isInDeepWater() && dinosaur.tickCount < giveUpAt && place.subtract(dinosaur.position()).horizontalDistance() > ARRIVAL_DISTANCE;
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
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        double pace = isHurried() ? speed : WALK;
        if (((DinosaurNavigation) dinosaur.getNavigation()).canWalkStraightTo(place)) {
            dinosaur.getNavigation().stop();
            dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, pace);
        } else if (dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            dinosaur.getNavigation().moveTo(place.x, place.y, place.z, pace);
        }
    }
}
