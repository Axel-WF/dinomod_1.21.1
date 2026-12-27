package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Swims off into the deep until a threat is far away. For those that never leave the water. */
public final class SwimAwayGoal extends Goal {
    /** When it cannot get away by then, it goes back to fighting. */
    private static final int MAX_TICKS = 800;
    private static final double STEP = 32.0;
    private static final double DEPTH = 12.0;

    private final DinosaurEntity dinosaur;
    /** Whether it gets away with others, and has to go as far as they do even if it is young. */
    private boolean accompanied;
    private int endAt;

    public SwimAwayGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return dinosaur.threat() != null && (dinosaur.diving().isAquatic() || dinosaur.diving().isSwimming());
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity threat = dinosaur.threat();
        return threat != null && threat.isAlive() && (dinosaur.diving().isAquatic() || dinosaur.diving().isSwimming()) && dinosaur.tickCount < endAt && !(accompanied ? FleeGoal.isFar(dinosaur, threat) : FleeGoal.isSafe(dinosaur, threat));
    }

    @Override
    public void start() {
        endAt = dinosaur.tickCount + MAX_TICKS;
        accompanied = !dinosaur.isTame() && dinosaur.pack().mates(FleeGoal.TOGETHER).stream().anyMatch(mate -> mate.threat() == dinosaur.threat());
        dinosaur.stopIdling();
    }

    @Override
    public void stop() {
        dinosaur.calmDown();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity threat = dinosaur.threat();
        if (threat != null) {
            Vec3 center = dinosaur.diving().center();
            // Whoever is with others goes the way all of them go, or nobody would find the others again.
            Vec3 away = (accompanied ? FleeGoal.middle(dinosaur) : center).subtract(threat.position()).multiply(1.0, 0.0, 1.0);
            away = away.lengthSqr() < 1.0 ? dinosaur.forward() : away.normalize();
            dinosaur.diving().swimTowards(center.add(away.scale(STEP)).subtract(0.0, DEPTH, 0.0), dinosaur.diving().motion().sprintSpeed());
        }
    }
}
