package net.axelwf.dinomod.animal.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.animal.RemadeAnimal;
import net.axelwf.dinomod.animation.Move;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Comes up to a player, waddles after him for a while, stands in front of him in the end and stares at him. Then it has seen enough. */
public final class CuriousGoal<T extends Animal & RemadeAnimal> extends Goal {
    private static final double DISTANCE = 12.0;
    private static final double LOST_DISTANCE = 20.0;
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

    private final T animal;
    private final Move stare;
    private final double speed;
    private @Nullable Player player;
    private int next;
    private int followUntil;
    private float aside;
    private int nextPath;
    /** When it started to turn to him, or 0. */
    private int arrivedAt;
    private boolean satisfied;
    /** Where the player was when he last got away from there, and when that was. */
    private Vec3 spot = Vec3.ZERO;
    private int spotAt;

    public CuriousGoal(T animal, Move stare, double speed) {
        this.animal = animal;
        this.stare = stare;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (animal.tickCount < next || animal.getRandom().nextInt(reducedTickDelay(NOTICE)) != 0 || !animal.onGround()) {
            return false;
        }
        player = animal.level().getNearestPlayer(animal, DISTANCE);
        return player != null && animal.getSensing().hasLineOfSight(player);
    }

    @Override
    public boolean canContinueToUse() {
        return !satisfied && player.isAlive() && !player.isSpectator() && player.level() == animal.level() && animal.distanceToSqr(player) < LOST_DISTANCE * LOST_DISTANCE && animal.hurtTime == 0;
    }

    @Override
    public void start() {
        followUntil = animal.tickCount + animal.getRandom().nextIntBetweenInclusive(SHORTEST_WALK, LONGEST_WALK);
        aside = (animal.getRandom().nextFloat() * 2.0F - 1.0F) * ASIDE;
        nextPath = 0;
        arrivedAt = 0;
        satisfied = false;
        spot = player.position();
        spotAt = animal.tickCount;
    }

    @Override
    public void tick() {
        animal.getLookControl().setLookAt(player, 30.0F, 30.0F);
        if (animal.body().is(stare)) {
            satisfied = animal.body().ticks() >= animal.body().species().ticks(stare);
        } else if (arrivedAt > 0) {
            if (animal.tickCount - arrivedAt >= TURNING) {
                animal.body().play(stare);
            }
        } else if (animal.tickCount < followUntil && !isSlow()) {
            if (animal.distanceToSqr(player) < CLOSE * CLOSE) {
                animal.getNavigation().stop();
            } else {
                walkTo(player.position());
            }
        } else {
            Vec3 place = player.position().add(Vec3.directionFromRotation(0.0F, player.getYRot() + aside).scale(IN_FRONT));
            boolean late = animal.tickCount > followUntil + PATIENCE;
            if (late && animal.distanceToSqr(player) > NEAR * NEAR) {
                satisfied = true;
            } else if (late || animal.position().subtract(place).horizontalDistanceSqr() < ARRIVED * ARRIVED) {
                animal.getNavigation().stop();
                arrivedAt = animal.tickCount;
            } else {
                walkTo(place);
            }
        }
    }

    /** Whether the player has not gone anywhere lately. Then it does not follow him any longer. */
    private boolean isSlow() {
        if (player.position().distanceToSqr(spot) > SLOW * SLOW) {
            spot = player.position();
            spotAt = animal.tickCount;
        }
        if (animal.tickCount - spotAt < SLOW_TICKS) {
            return false;
        }
        followUntil = animal.tickCount;
        return true;
    }

    private void walkTo(Vec3 place) {
        if (animal.tickCount >= nextPath) {
            nextPath = animal.tickCount + PATH_INTERVAL;
            animal.getNavigation().moveTo(place.x, place.y, place.z, speed);
        }
    }

    @Override
    public void stop() {
        animal.body().stop(stare);
        animal.getNavigation().stop();
        next = animal.tickCount + animal.getRandom().nextIntBetweenInclusive(LEAST_PAUSE, MOST_PAUSE);
        player = null;
    }
}
