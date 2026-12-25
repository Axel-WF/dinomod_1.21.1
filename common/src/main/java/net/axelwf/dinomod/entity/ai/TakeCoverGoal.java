package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.Objects;
import java.util.stream.Stream;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * For a species with a shell: from somebody too big to fight it rolls away as a ball. Without a free way it hides under its shell until the
 * other one has lost interest. This has to come before the goals for fleeing and for attacking.
 */
public final class TakeCoverGoal extends Goal {
    private static final int LOOK_INTERVAL = 5;
    /** How close somebody who is after it has to be, in blocks. */
    private static final double NOTICED = 14.0;
    /** How long a hit counts, in ticks. */
    private static final int RECENTLY = 100;
    /** How far it rolls. A tame one does not lose its owner. */
    private static final double SAFE_DISTANCE = 44.0;
    private static final double SHORT_SAFE_DISTANCE = 24.0;
    private static final int LONGEST_ROLL = 300;
    /** How long it hides at least, after everything was calm for the last time. */
    private static final int PATIENCE = 80;
    private static final double CLOSE = 8.0;

    private final DinosaurEntity dinosaur;
    private final boolean timid;
    private @Nullable LivingEntity danger;
    private boolean rolling;
    private boolean hiding;
    private int endAt;
    private int nextLook;

    public TakeCoverGoal(DinosaurEntity dinosaur) {
        this(dinosaur, false);
    }

    /** @param timid whether it also does this if it would run from everybody otherwise */
    public TakeCoverGoal(DinosaurEntity dinosaur, boolean timid) {
        this.dinosaur = dinosaur;
        this.timid = timid;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (!timid && dinosaur.isTimid() || dinosaur.tickCount < nextLook || dinosaur.isActing() && !dinosaur.action().isIdle() || !dinosaur.onGround() || dinosaur.isInDeepWater()) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        danger = findDanger();
        return danger != null;
    }

    /** Whoever is after it, has just hurt it, or scares it, if he is too big. The closest one. */
    private @Nullable LivingEntity findDanger() {
        LivingEntity attacker = dinosaur.tickCount - dinosaur.getLastHurtByMobTimestamp() < RECENTLY ? dinosaur.getLastHurtByMob() : null;
        Stream<LivingEntity> hunters = dinosaur.level().getEntitiesOfClass(Mob.class, dinosaur.getBoundingBox().inflate(NOTICED), mob -> mob.getTarget() == dinosaur).stream().map(LivingEntity.class::cast);
        return Stream.concat(Stream.of(dinosaur.threat(), attacker).filter(Objects::nonNull), hunters)
            .filter(other -> other.isAlive() && other.canBeSeenAsEnemy() && dinosaur.isTooBig(other) && !dinosaur.isOwnedBy(other))
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
    }

    @Override
    public void start() {
        dinosaur.stopIdling();
        dinosaur.setTarget(null);
        dinosaur.getNavigation().stop();
        hiding = false;
        rolling = dinosaur.rolling().canRoll() && way() != null;
        endAt = dinosaur.tickCount + (rolling ? LONGEST_ROLL : PATIENCE);
        dinosaur.rolling().setWanted(rolling);
    }

    private @Nullable Vec3 way() {
        return FleeGoal.clearWay(dinosaur, dinosaur.position(), danger.position());
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.tickCount < endAt || dinosaur.rolling().isActive();
    }

    @Override
    public void stop() {
        dinosaur.rolling().setWanted(false);
        dinosaur.sheltering().comeOut();
        dinosaur.calmDown();
        danger = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (rolling) {
            roll();
        } else {
            hide();
        }
    }

    private void roll() {
        boolean safe = !danger.isAlive() || !dinosaur.closerThan(danger, dinosaur.isTame() ? SHORT_SAFE_DISTANCE : SAFE_DISTANCE);
        if (safe || dinosaur.tickCount >= endAt) {
            dinosaur.rolling().setWanted(false);
            endAt = dinosaur.tickCount;
            return;
        }
        if (dinosaur.tickCount % LOOK_INTERVAL == 0 && dinosaur.rolling().isActive()) {
            Vec3 way = way();
            if (way != null) {
                dinosaur.rolling().headFor(way);
            } else {
                dinosaur.rolling().setWanted(false);
            }
        }
        if (!dinosaur.rolling().isWanted() && !dinosaur.isActing()) {
            // In a corner, or a wall has stopped it.
            rolling = false;
            endAt = dinosaur.tickCount + PATIENCE;
        }
    }

    private void hide() {
        if (!hiding && !dinosaur.isActing()) {
            hiding = dinosaur.sheltering().hide();
        }
        boolean recently = dinosaur.tickCount - dinosaur.getLastHurtByMobTimestamp() < PATIENCE;
        if (dinosaur.tickCount % LOOK_INTERVAL == 0 && danger.isAlive() && dinosaur.closerThan(danger, NOTICED) && (recently || dinosaur.closerThan(danger, CLOSE) || danger instanceof Mob mob && mob.getTarget() == dinosaur)) {
            endAt = dinosaur.tickCount + PATIENCE;
        }
    }
}
