package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.Attacks;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.util.DefaultRandomPos;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Runs from a threat until it is far away and nothing hits it anymore, through trees if it has to.
 * Species that can use their tail whip whoever is right behind them, and turn around to kick when they are boxed in.
 */
public final class FleeGoal extends Goal {
    /** In blocks. Beyond the distance at which it notices or keeps hunting anyone. */
    private static final double SAFE_DISTANCE = 72.0;
    /** A tame baby does not lose its owner, and one that can still be won over does not run out of sight. */
    private static final double SHORT_SAFE_DISTANCE = 24.0;
    private static final int CALM_TICKS = 100;
    /** When it cannot get away by then, it goes back to fighting. */
    private static final int MAX_TICKS = 800;
    private static final int LOOK_INTERVAL = 10;
    private static final double LOOK_DISTANCE = 20.0;
    private static final int DIRECTIONS = 16;
    /** Keeps it from switching between two ways that are about as good. */
    private static final double KEEP_DIRECTION = 0.3;
    private static final int DETOUR_DISTANCE = 32;
    private static final int DETOUR_HEIGHT = 8;
    /** How close in front of it a threat has to be for a kick, in blocks at scale 1, and how exactly in front or behind, from 0 to 1. */
    private static final double KICK_DISTANCE = 4.5;
    private static final double AIMED = 0.7;
    private static final int DEFEND_INTERVAL = 60;
    /** How far away others that run from the same threat may be to go the same way. */
    static final double TOGETHER = 32.0;

    private final DinosaurEntity dinosaur;
    private final double speed;
    private final boolean together;
    /** Whether it runs with others, and has to go as far as they do even if it is young. */
    private boolean accompanied;
    private @Nullable Vec3 way;
    private int endAt;
    private int nextLook;
    private int nextDefense;

    public FleeGoal(DinosaurEntity dinosaur, double speed) {
        this(dinosaur, speed, false);
    }

    /** @param together whether a herd stays together on the way. Otherwise each of them looks for itself */
    public FleeGoal(DinosaurEntity dinosaur, double speed, boolean together) {
        this.dinosaur = dinosaur;
        this.speed = speed;
        this.together = together;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return dinosaur.threat() != null;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity threat = dinosaur.threat();
        return threat != null && threat.isAlive() && dinosaur.tickCount < endAt && !(accompanied ? isFar(dinosaur, threat) : isSafe(dinosaur, threat));
    }

    /** Whether it is far away, and a wild one also has to have calmed down. */
    static boolean isSafe(DinosaurEntity dinosaur, LivingEntity threat) {
        if (dinosaur.isTame() || dinosaur.handFeeding().isPossible()) {
            return !dinosaur.closerThan(threat, SHORT_SAFE_DISTANCE);
        }
        return isFar(dinosaur, threat);
    }

    static boolean isFar(DinosaurEntity dinosaur, LivingEntity threat) {
        return dinosaur.tickCount - dinosaur.getLastHurtByMobTimestamp() > CALM_TICKS && !dinosaur.closerThan(threat, SAFE_DISTANCE);
    }

    @Override
    public void start() {
        endAt = dinosaur.tickCount + MAX_TICKS;
        nextLook = 0;
        accompanied = together && !dinosaur.isTame() && dinosaur.pack().mates(TOGETHER).stream().anyMatch(mate -> mate.threat() == dinosaur.threat());
        dinosaur.stopIdling();
        dinosaur.getNavigation().stop();
    }

    @Override
    public void stop() {
        dinosaur.calmDown();
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity threat = dinosaur.threat();
        if (threat == null) {
            return;
        }
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            way = clearWay(dinosaur, together ? middle(dinosaur) : dinosaur.position(), threat.position());
        }
        if (dinosaur.attacks().whip() != null && dinosaur.growth().hasReached(GrowthStage.JUVENILE) && dinosaur.tickCount >= nextDefense && defend(threat, dinosaur.attacks().whip())) {
            return;
        }
        if (way != null) {
            dinosaur.getNavigation().stop();
            dinosaur.getMoveControl().setWantedPosition(way.x, way.y, way.z, speed);
        } else if (dinosaur.getNavigation().isDone()) {
            Vec3 detour = DefaultRandomPos.getPosAway(dinosaur, DETOUR_DISTANCE, DETOUR_HEIGHT, threat.position());
            if (detour != null) {
                dinosaur.getNavigation().moveTo(detour.x, detour.y, detour.z, speed);
            }
        }
    }

    /** Hits a threat that has caught up with it. Returns whether it stands its ground for that, because there is no way out. */
    private boolean defend(LivingEntity threat, Attacks.Whip whip) {
        Vec3 gap = DinosaurEntity.closestPoint(threat, dinosaur.position()).subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        double distance = gap.length() / dinosaur.getScale();
        double facing = gap.normalize().dot(dinosaur.forward());
        boolean cornered = way == null;
        if (facing < -AIMED && distance <= whip.area().far()) {
            hit(cornered ? DinosaurAction.TAIL_WHIP : DinosaurAction.TAIL_WHIP_RUN);
            return cornered;
        }
        if (!cornered || distance > KICK_DISTANCE) {
            return false;
        }
        dinosaur.getNavigation().stop();
        dinosaur.turnTowards(threat.position());
        if (facing > AIMED) {
            hit(dinosaur.attacks().high());
        }
        return true;
    }

    private void hit(DinosaurAction attack) {
        if (dinosaur.perform(attack)) {
            nextDefense = dinosaur.tickCount + DEFEND_INTERVAL;
        }
    }

    /** Of all that run from the same threat nearby. */
    static Vec3 middle(DinosaurEntity dinosaur) {
        Vec3 sum = dinosaur.position();
        int count = 1;
        for (DinosaurEntity mate : dinosaur.pack().mates(TOGETHER)) {
            if (mate.threat() == dinosaur.threat()) {
                sum = sum.add(mate.position());
                count++;
            }
        }
        return sum.scale(1.0 / count);
    }

    /**
     * The clear straight line that leads away from the threat the most, or null when it is boxed in.
     *
     * @param from where whoever runs is, or the middle of a herd that runs together
     */
    static @Nullable Vec3 clearWay(DinosaurEntity dinosaur, Vec3 from, Vec3 threat) {
        DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
        Vec3 away = from.subtract(threat).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 best = null;
        double bestScore = 0.0;
        for (int i = 0; i < DIRECTIONS; i++) {
            Vec3 direction = dinosaur.forward().yRot((float) (Math.TAU * i / DIRECTIONS));
            double score = direction.dot(away) + KEEP_DIRECTION * direction.dot(dinosaur.forward());
            Vec3 place = dinosaur.position().add(direction.scale(LOOK_DISTANCE));
            if (score > bestScore && navigation.canWalkStraightTo(place)) {
                best = place;
                bestScore = score;
            }
        }
        return best;
    }
}
