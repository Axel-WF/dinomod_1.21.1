package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * A wild one comes up to a player, waddles after him for a while, stands in front of him in the end and stares at him. Then it has seen enough.
 * Whoever took an egg from its nest gets that right away, and for longer, see {@link net.axelwf.dinomod.entity.NestDefence#STARE}. Needs the
 * animation {@code stare}.
 */
public final class CuriousGoal extends Goal {
    private static final double DISTANCE = 12.0;
    private static final double LOST_DISTANCE = 20.0;
    /** The same for a thief. */
    private static final double THIEF_DISTANCE = 48.0;
    /** How close it follows, in blocks. */
    private static final double CLOSE = 2.5;
    /** Until it notices somebody, on average, and until it is curious again. In ticks. */
    private static final int NOTICE = 120;
    private static final int LEAST_PAUSE = 800;
    private static final int MOST_PAUSE = 2000;
    private static final int SHORTEST_WALK = 160;
    private static final int LONGEST_WALK = 400;
    /** How long it tries to get in front of him. When he keeps walking, it stares at him from where it is, if that is near. */
    private static final int PATIENCE = 160;
    /** How often it stares at a thief. */
    private static final int THIEF_STARES = 3;
    /** Whoever gets no further than this in that time stands still or sneaks, so there is a chance to get in front of him. In blocks and ticks. */
    private static final double SLOW = 2.0;
    private static final int SLOW_TICKS = 30;
    private static final double NEAR = 5.0;
    private static final int TURNING = 24;
    private static final double IN_FRONT = 2.0;
    /** Up to this far to the side of where he looks, in degrees, so that several of them do not want the same place. */
    private static final float ASIDE = 25.0F;
    private static final double ARRIVED = 0.7;
    private static final int PATH_INTERVAL = 10;

    private final DinosaurEntity dinosaur;
    private final double speed;
    private @Nullable Player player;
    private double lostDistance;
    private int next;
    private int followUntil;
    private float aside;
    private int nextPath;
    /** When it may stare for the next time, or 0 while it is still on its way. */
    private int stareAt;
    /** How often it is still going to do that. */
    private int stares;
    /** Where the player was when he last got away from there, and when that was. */
    private Vec3 spot = Vec3.ZERO;
    private int spotAt;

    public CuriousGoal(DinosaurEntity dinosaur, double speed) {
        this.dinosaur = dinosaur;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.isTame() || !PauseGoal.isCalm(dinosaur)) {
            return false;
        }
        Player thief = dinosaur.nesting().thief();
        if (thief != null) {
            dinosaur.nesting().forgetThief();
            player = thief;
            lostDistance = THIEF_DISTANCE;
            stares = THIEF_STARES;
            return isThere();
        }
        if (dinosaur.tickCount < next || dinosaur.getRandom().nextInt(reducedTickDelay(NOTICE)) != 0) {
            return false;
        }
        player = dinosaur.level().getNearestPlayer(dinosaur, DISTANCE);
        lostDistance = LOST_DISTANCE;
        stares = 1;
        return player != null && dinosaur.getSensing().hasLineOfSight(player);
    }

    private boolean isThere() {
        return player != null && player.isAlive() && !player.isSpectator() && player.level() == dinosaur.level() && dinosaur.distanceToSqr(player) < lostDistance * lostDistance;
    }

    /** Whether it stares at him because he took something. */
    private boolean isThief() {
        return lostDistance == THIEF_DISTANCE;
    }

    @Override
    public boolean canContinueToUse() {
        return (stares > 0 || dinosaur.action() == DinosaurAction.STARE) && isThere() && !dinosaur.isTame() && PauseGoal.isCalm(dinosaur);
    }

    @Override
    public void start() {
        dinosaur.stopIdling();
        followUntil = dinosaur.tickCount + (isThief() ? 0 : dinosaur.getRandom().nextIntBetweenInclusive(SHORTEST_WALK, LONGEST_WALK));
        aside = (dinosaur.getRandom().nextFloat() * 2.0F - 1.0F) * ASIDE;
        nextPath = 0;
        stareAt = 0;
        if (player != null) {
            spot = player.position();
        }
        spotAt = dinosaur.tickCount;
    }

    @Override
    public void tick() {
        if (player == null) {
            return;
        }
        dinosaur.getLookControl().setLookAt(player, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        if (stareAt > 0) {
            if (stares > 0 && dinosaur.tickCount >= stareAt && dinosaur.perform(DinosaurAction.STARE)) {
                stares--;
                stareAt = dinosaur.tickCount + dinosaur.actionLength() + TURNING;
            }
        } else if (dinosaur.tickCount < followUntil && !isSlow(player)) {
            if (dinosaur.distanceToSqr(player) < CLOSE * CLOSE) {
                dinosaur.getNavigation().stop();
            } else {
                walkTo(player.position());
            }
        } else {
            standInFrontOf(player);
        }
    }

    private void standInFrontOf(Player player) {
        Vec3 place = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot() + aside).scale(IN_FRONT));
        boolean near = dinosaur.distanceToSqr(player) < NEAR * NEAR;
        // Something may stand there, like the nest that he has just robbed.
        boolean blocked = near && nextPath > 0 && dinosaur.tickCount >= nextPath && dinosaur.getNavigation().isDone();
        boolean late = dinosaur.tickCount > followUntil + (isThief() ? LONGEST_WALK : PATIENCE);
        if (late && !near) {
            stares = 0;
        } else if (late || blocked || dinosaur.position().subtract(place).horizontalDistanceSqr() < ARRIVED * ARRIVED) {
            dinosaur.getNavigation().stop();
            stareAt = dinosaur.tickCount + TURNING;
        } else {
            walkTo(place);
        }
    }

    /** Whether the player has not gone anywhere lately. Then it does not follow him any longer. */
    private boolean isSlow(Player player) {
        if (player.position().distanceToSqr(spot) > SLOW * SLOW) {
            spot = player.position();
            spotAt = dinosaur.tickCount;
        }
        if (dinosaur.tickCount - spotAt < SLOW_TICKS) {
            return false;
        }
        followUntil = dinosaur.tickCount;
        return true;
    }

    private void walkTo(Vec3 place) {
        if (dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            dinosaur.getNavigation().moveTo(place.x, place.y, place.z, speed);
        }
    }

    @Override
    public void stop() {
        dinosaur.stopIdling();
        dinosaur.getNavigation().stop();
        next = dinosaur.tickCount + Mth.nextInt(dinosaur.getRandom(), LEAST_PAUSE, MOST_PAUSE);
        player = null;
    }
}
