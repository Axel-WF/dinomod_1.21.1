package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Keeps up with its owner in a place of its own near them, see {@link Company}: matches their pace, runs when it falls behind, and heads for where
 * they are going instead of where they are. Those in a herd stay closer and all around. Steps aside when it stands in the way.
 * Goes around trees and water if it can, and through them when it falls behind.
 */
public final class FollowGoal extends Goal {
    private static final int PLACE_INTERVAL = 4;
    private static final int PATH_INTERVAL = 10;
    /** How long it stands in the way before it moves, so walking past does not scare it off. In ticks. */
    private static final int LOOK_INTERVAL = 10;
    private static final int PATIENCE = 30;
    /** How many times as long it waits while its owner looks at it, maybe to get on. */
    private static final int COURTESY = 5;
    /** How long it tries to step aside, or to find a better place around an owner who stands. */
    private static final int STEP_ASIDE_TICKS = 100;
    private static final double STEP_ASIDE_SPEED = 1.2;
    /** Blocks per tick. Even a newborn keeps up with a player who walks. */
    private static final double SLOWEST = 0.23;
    /** Times its running speed while it catches up. Otherwise it could never reach an owner who rides one of its own kind. */
    private static final double SPURT = 1.08;
    /** Its pace when it is nearly there, as a multiple of its speed. */
    private static final double STROLL = 0.9;
    /** Blocks per tick it speeds up for every block it is behind. */
    private static final double PACING = 0.04;
    private static final double ARRIVAL_DISTANCE = 1.5;
    /** From this many blocks too far away on it has no time to go around trees. */
    private static final double RUSH = 4.0;
    private static final int RUSH_TICKS = 20;
    /** It is stuck when it does not get this many blocks further in that many ticks. */
    private static final double PROGRESS = 2.0;
    private static final int STUCK_TICKS = 60;
    private static final int PUSH_TICKS = 100;
    /** Without a path it stops and starts all the time. Only a longer break means that it had arrived. */
    private static final int BREAK_TICKS = 20;

    private final DinosaurEntity dinosaur;
    private final Company company;
    private boolean steppingAside;
    private int nextLook;
    private int inTheWay;
    private int startedAt;
    /** Where it wants to be in a moment, and whether nothing stands in between. */
    private @Nullable Vec3 place;
    private boolean clear;
    private boolean arrived;
    private int nextPlace;
    private int nextPath;
    private Vec3 lastPlace = Vec3.ZERO;
    private int lastProgress;
    private int lastTick;

    public FollowGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity owner = company.owner();
        if (owner == null || owner.isSpectator()) {
            return false;
        }
        company.watch(owner);
        steppingAside = !company.isLeftBehind(owner) && !company.isLeftInWater(owner);
        return !steppingAside || hasLostPatience(owner);
    }

    private boolean hasLostPatience(LivingEntity owner) {
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            inTheWay = company.isInTheWay(owner) || company.isCrowding() ? inTheWay + LOOK_INTERVAL : 0;
        }
        return inTheWay >= PATIENCE && (inTheWay >= PATIENCE * COURTESY || !company.isLookedAt(owner));
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity owner = company.owner();
        if (owner == null) {
            return false;
        }
        if (steppingAside) {
            return !company.isLeftBehind(owner) && !dinosaur.getNavigation().isDone() && dinosaur.tickCount - startedAt < STEP_ASIDE_TICKS;
        }
        return !arrived;
    }

    @Override
    public void start() {
        inTheWay = 0;
        startedAt = dinosaur.tickCount;
        nextPlace = 0;
        nextPath = 0;
        arrived = false;
        if (steppingAside) {
            stepAside();
        }
    }

    @Override
    public void stop() {
        dinosaur.getNavigation().stop();
        ((DinosaurNavigation) dinosaur.getNavigation()).setMaySwim(false);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity owner = company.owner();
        if (owner == null) {
            return;
        }
        company.watch(owner);
        if (steppingAside || !company.isOwnerMoving()) {
            // On the way it looks where it is going.
            dinosaur.getLookControl().setLookAt(owner, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        }
        if (!steppingAside) {
            keepUp(owner);
        }
        pushThroughWhenStuck();
    }

    private void stepAside() {
        LivingEntity owner = company.owner();
        Vec3 free = owner == null ? null : company.placeOnGround(owner);
        if (free != null) {
            dinosaur.getNavigation().moveTo(free.x, free.y, free.z, Math.max(STEP_ASIDE_SPEED, dinosaur.speedModifierFor(SLOWEST)));
        }
    }

    private void keepUp(LivingEntity owner) {
        DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
        if (dinosaur.tickCount >= nextPlace) {
            nextPlace = dinosaur.tickCount + PLACE_INTERVAL;
            if (company.missing(owner) > RUSH) {
                dinosaur.trees().pushThrough(RUSH_TICKS);
            }
            place = company.placeToFollow(owner);
            navigation.setMaySwim(false);
            clear = place != null && navigation.canWalkStraightTo(place);
            if (!clear && company.isLeftBehind(owner)) {
                navigation.setMaySwim(true);
                clear = place != null && navigation.canWalkStraightTo(place);
            }
        }
        boolean moving = company.isOwnerMoving();
        if (moving) {
            startedAt = dinosaur.tickCount;
        }
        Vec3 way = (place == null ? owner.position() : place).subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        // Already includes how far its owner will get in a moment.
        double behind = way.length() - company.lead().length();
        double top = Math.max(dinosaur.runSpeed() * SPURT, dinosaur.speedModifierFor(SLOWEST));
        double pace = Mth.clamp(dinosaur.speedModifierFor(company.pace().length() + behind * PACING), moving ? 0.0 : STROLL, top);
        if (clear) {
            navigation.stop();
            // Ahead of its place it waits for its owner instead of turning around.
            boolean ahead = moving && way.dot(company.pace()) < 0.0 && !company.isLeftBehind(owner);
            if (!ahead && way.length() > ARRIVAL_DISTANCE) {
                dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, pace);
            }
            arrived = !moving && !company.isLeftInWater(owner) && (way.length() <= ARRIVAL_DISTANCE || !company.isLeftBehind(owner) && dinosaur.tickCount - startedAt > STEP_ASIDE_TICKS);
            return;
        }
        if (dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            Vec3 free = company.placeOnGround(owner);
            if (free != null) {
                navigation.moveTo(free.x, free.y, free.z, pace);
            } else if (company.isLeftBehind(owner)) {
                navigation.moveTo(owner, pace);
            }
        }
        navigation.setSpeedModifier(pace);
        arrived = !moving && navigation.isDone() && !company.isLeftBehind(owner) && !company.isLeftInWater(owner);
    }

    private void pushThroughWhenStuck() {
        int now = dinosaur.tickCount;
        LivingEntity owner = company.owner();
        if (now - lastTick > BREAK_TICKS || dinosaur.position().distanceTo(lastPlace) > PROGRESS || owner == null || !steppingAside && !company.isLeftBehind(owner)) {
            lastPlace = dinosaur.position();
            lastProgress = now;
        } else if (now - lastProgress > STUCK_TICKS) {
            dinosaur.trees().pushThrough(PUSH_TICKS);
            lastProgress = now;
        }
        lastTick = now;
    }
}
