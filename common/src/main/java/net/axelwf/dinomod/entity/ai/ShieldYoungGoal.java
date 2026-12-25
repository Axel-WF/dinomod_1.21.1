package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import java.util.List;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * For wild herds that fight back together: only a few go for the enemy. The others stand around the young with their heads outwards, and the
 * young run between them instead of away. Whoever gets too close to the place of one of them is attacked by it as well. This has to come before the goals
 * for fleeing and for attacking.
 */
public final class ShieldYoungGoal extends Goal {
    /** Blocks in which the young have to be, and in which they look for shelter. */
    private static final double SIGHT = 40.0;
    /** How far from the middle each of the ring stands, as a share of its size, but at least so that everybody has room next to each other. */
    private static final double RING = 0.75;
    private static final double SPACING = 0.6;
    /** Closer to its place in the ring than this the enemy gets attacked, as a share of its size. Not to itself: others may push it out of there. */
    private static final double TOO_CLOSE = 1.1;
    /** How far from its place it may stand, in blocks. */
    private static final double SLACK = 1.5;
    private static final double YOUNG_SLACK = 2.5;
    /** It looks at an enemy this far to the side, in degrees, instead of straight outwards. */
    private static final double WATCHES = 60.0;
    private static final double LOOK_DISTANCE = 16.0;
    private static final int PATH_INTERVAL = 10;
    /** One in this many ticks it warns. */
    private static final int WARN_CHANCE = 120;

    private final DinosaurEntity dinosaur;
    private final double speed;
    private final int attackers;
    private @Nullable PackHunt fight;
    private int nextPath;
    private boolean straight;

    /**
     * @param speed multiple of its movement speed
     * @param attackers how many go for the enemy at once
     */
    public ShieldYoungGoal(DinosaurEntity dinosaur, double speed, int attackers) {
        this.dinosaur = dinosaur;
        this.speed = speed;
        this.attackers = attackers;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.isTame()) {
            return false;
        }
        if (dinosaur.isTimid()) {
            // Somebody grown has to be there who fights.
            fight = dinosaur.pack().mates(SIGHT).stream().filter(mate -> !mate.isTimid() && mate.getTarget() != null).findFirst().map(mate -> mate.pack().hunt(mate.getTarget())).orElse(null);
            return fight != null;
        }
        LivingEntity enemy = dinosaur.getTarget();
        if (enemy == null || !enemy.isAlive()) {
            dinosaur.pack().leaveHunt();
            return false;
        }
        fight = dinosaur.pack().hunt(enemy);
        return !fight.isAttacker(dinosaur, attackers) && place(outwards()).distanceTo(enemy.position()) > TOO_CLOSE * dinosaur.bodyRadius();
    }

    /** The side of the ring that is its own, as a direction of length 1. */
    private Vec3 outwards() {
        List<DinosaurEntity> ring = fight.guards();
        return fight.front().yRot((float) (Math.TAU * Math.max(ring.indexOf(dinosaur), 0) / Math.max(ring.size(), 1)));
    }

    private Vec3 place(Vec3 outwards) {
        double distance = Math.max(dinosaur.bodyRadius() * RING, dinosaur.bodyRadius() * SPACING * 2.0 * fight.guards().size() / Math.TAU);
        return fight.refuge(dinosaur).add(outwards.scale(distance));
    }

    @Override
    public void start() {
        nextPath = 0;
        straight = false;
        dinosaur.getNavigation().stop();
    }

    @Override
    public void stop() {
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity enemy = fight.target();
        if (dinosaur.isTimid()) {
            if (walkTo(fight.refuge(dinosaur), YOUNG_SLACK)) {
                look(enemy.getEyePosition());
            }
            return;
        }
        Vec3 outwards = outwards();
        if (!walkTo(place(outwards), SLACK) || dinosaur.isRooted()) {
            return;
        }
        Vec3 way = enemy.position().subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 there = way.dot(outwards) > Math.cos(WATCHES * Mth.DEG_TO_RAD) ? way : outwards;
        dinosaur.turnTowards(dinosaur.position().add(there.scale(LOOK_DISTANCE)));
        look(dinosaur.getEyePosition().add(there.scale(LOOK_DISTANCE)));
        if (dinosaur.getRandom().nextInt(WARN_CHANCE) == 0) {
            dinosaur.perform(DinosaurAction.WARN);
        }
    }

    private void look(Vec3 there) {
        dinosaur.getLookControl().setLookAt(there.x, there.y, there.z, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
    }

    /** Returns whether it is there. */
    private boolean walkTo(Vec3 place, double slack) {
        if (place.subtract(dinosaur.position()).horizontalDistance() <= slack) {
            dinosaur.getNavigation().stop();
            return true;
        }
        DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
        if (dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            // A path would end a few blocks short of the place.
            straight = navigation.canWalkStraightTo(place);
            if (straight) {
                navigation.stop();
            } else {
                navigation.moveTo(place.x, place.y, place.z, speed);
            }
        }
        if (straight) {
            dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, speed);
        }
        return false;
    }
}
