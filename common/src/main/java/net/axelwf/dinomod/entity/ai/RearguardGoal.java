package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * For the one who covers the retreat of a shy herd: while the others run, he stays between them and the danger and threatens it. Whoever comes
 * too close or has hurt one of them is attacked. Then he runs after his herd. This has to come before the goals for fleeing and for attacking.
 */
public final class RearguardGoal extends Goal {
    /** How far away the others may be to be his herd, in blocks. */
    private static final double HERD = 40.0;
    /** He goes this far towards the danger at most, but does not come closer to it than that, in blocks. */
    private static final double ADVANCE = 6.0;
    private static final double RESPECT = 12.0;
    private static final double ARRIVED = 2.5;
    /** How long he threatens it at least and at most, and how far away it has to be until he leaves. */
    private static final int LEAST_TICKS = 100;
    private static final int MOST_TICKS = 400;
    private static final double GONE = 28.0;
    private static final int THREAT_INTERVAL = 45;
    /** He does not follow anybody further than this from where he stood. */
    private static final double LEASH = 40.0;
    /** How close to his herd he wants to be after that, and how long he tries, in ticks. */
    private static final double REUNITED = 12.0;
    private static final int RETURN_TICKS = 800;
    private static final int PATH_INTERVAL = 20;

    private final DinosaurEntity dinosaur;
    private final double speed;
    private final double tooClose;
    private final BooleanSupplier brave;
    private List<DinosaurEntity> herd = List.of();
    /** Whoever he threatens, until he leaves. */
    private @Nullable LivingEntity danger;
    private Vec3 post = Vec3.ZERO;
    private boolean fighting;
    private int ticks;
    private int nextThreat;
    private int threats;
    private int nextPath;

    /**
     * @param tooClose how close somebody has to come to be attacked, in blocks
     * @param brave whether he does this right now, instead of running as well
     */
    public RearguardGoal(DinosaurEntity dinosaur, double speed, double tooClose, BooleanSupplier brave) {
        this.dinosaur = dinosaur;
        this.speed = speed;
        this.tooClose = tooClose;
        this.brave = brave;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.isTame()) {
            return false;
        }
        if (fighting) {
            // The goal for attacking is at work.
            LivingEntity target = dinosaur.getTarget();
            if (target != null && target.canBeSeenAsEnemy() && dinosaur.position().closerThan(post, LEASH)) {
                return false;
            }
            dinosaur.setTarget(null);
            fighting = false;
            danger = null;
            return !isReunited();
        }
        if (dinosaur.threat() == null || dinosaur.getTarget() != null || !brave.getAsBoolean()) {
            return false;
        }
        herd = dinosaur.pack().mates(HERD);
        danger = dinosaur.threat();
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return !fighting && !dinosaur.isTame() && (danger != null || ticks < RETURN_TICKS && !isReunited());
    }

    private boolean isReunited() {
        return herd.stream().noneMatch(LivingEntity::isAlive) || herd.stream().anyMatch(mate -> mate.isAlive() && mate.closerThan(dinosaur, REUNITED));
    }

    @Override
    public void start() {
        ticks = 0;
        threats = 0;
        nextThreat = 0;
        nextPath = 0;
        dinosaur.stopIdling();
        dinosaur.getNavigation().stop();
        if (danger == null) {
            return;
        }
        dinosaur.calmDown();
        dinosaur.setAggressive(true);
        Vec3 towards = danger.position().subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        post = dinosaur.position().add(towards.normalize().scale(Math.clamp(towards.length() - RESPECT, 0.0, ADVANCE)));
    }

    @Override
    public void stop() {
        dinosaur.setAggressive(false);
        dinosaur.getNavigation().stop();
        if (!fighting) {
            danger = null;
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        ticks++;
        if (danger == null) {
            follow();
            return;
        }
        if (hasHadEnough(danger)) {
            fighting = true;
            // Somebody may just have called to run.
            dinosaur.calmDown();
            dinosaur.setTarget(danger);
            return;
        }
        double distance = dinosaur.distanceTo(danger);
        if (!danger.canBeSeenAsEnemy() || ticks > MOST_TICKS || ticks > LEAST_TICKS && distance > GONE) {
            danger = null;
            ticks = 0;
            return;
        }
        dinosaur.calmDown();
        dinosaur.getLookControl().setLookAt(danger, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        if (dinosaur.isRooted()) {
            return;
        }
        if (post.subtract(dinosaur.position()).horizontalDistance() > ARRIVED && ((DinosaurNavigation) dinosaur.getNavigation()).canWalkStraightTo(post)) {
            dinosaur.getMoveControl().setWantedPosition(post.x, post.y, post.z, speed);
            return;
        }
        dinosaur.turnTowards(danger.position());
        if (dinosaur.tickCount >= nextThreat && dinosaur.perform(threats % 2 == 0 ? DinosaurAction.WARN : DinosaurAction.STAMP)) {
            threats++;
            nextThreat = dinosaur.tickCount + THREAT_INTERVAL;
        }
    }

    /** Whether somebody is too close to him or has hurt one of the herd. A hunter that is after somebody is as bad as that. */
    private boolean hasHadEnough(LivingEntity danger) {
        double distance = DinosaurEntity.closestPoint(danger, dinosaur.position()).distanceTo(dinosaur.position());
        return dinosaur.canBite(danger) && (distance < tooClose || dinosaur.getLastHurtByMob() == danger || dinosaur.pack().isFighting(danger)
            || danger instanceof Mob mob && mob.getTarget() instanceof DinosaurEntity prey && dinosaur.pack().isMate(prey) && distance < GONE);
    }

    private void follow() {
        herd.stream().filter(LivingEntity::isAlive).min(Comparator.comparingDouble(dinosaur::distanceToSqr)).ifPresent(mate -> {
            if (dinosaur.tickCount >= nextPath) {
                nextPath = dinosaur.tickCount + PATH_INTERVAL;
                dinosaur.getNavigation().moveTo(mate, speed);
            }
        });
    }
}
