package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Escapes upwards from a threat. Needs open sky, so {@link FleeGoal} has to come after it. */
public final class FlyAwayGoal extends FlyGoal {
    private static final double SAFE_DISTANCE = 64.0;
    private static final double STEP = 32.0;
    private static final double HEIGHT = 22.0;
    private static final int CALM_TICKS = 100;

    public FlyAwayGoal(DinosaurEntity dinosaur) {
        super(dinosaur);
    }

    @Override
    public boolean canUse() {
        return dinosaur.threat() != null && (dinosaur.isAirborne() || dinosaur.flying().canTakeOff());
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity threat = dinosaur.threat();
        if (threat == null || !threat.isAlive() || isDone()) {
            return false;
        }
        boolean calm = dinosaur.tickCount - dinosaur.getLastHurtByMobTimestamp() > CALM_TICKS;
        return !calm || dinosaur.position().subtract(threat.position()).horizontalDistance() < SAFE_DISTANCE;
    }

    @Override
    public void stop() {
        if (dinosaur.isAirborne()) {
            dinosaur.calmDown();
        }
    }

    @Override
    protected void fly() {
        LivingEntity threat = dinosaur.threat();
        if (threat != null) {
            Vec3 away = dinosaur.position().subtract(threat.position()).multiply(1.0, 0.0, 1.0);
            away = away.lengthSqr() < 1.0 ? dinosaur.forward() : away.normalize();
            flyTo(dinosaur.position().add(away.scale(STEP)), HEIGHT, dinosaur.stamina().isExhausted() ? normalSpeed() : dinosaur.flying().motion().sprintSpeed());
        }
    }
}
