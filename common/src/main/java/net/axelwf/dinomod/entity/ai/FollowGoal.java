package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Walks after its owner to a place of its own near them, see {@link Company}, and steps aside when it stands in the way.
 * Goes around trees if it can and through them once it is stuck.
 */
public final class FollowGoal extends Goal {
    private static final int PATH_INTERVAL = 10;
    /** How long it stands in the way before it moves, so walking past does not scare it off. In ticks. */
    private static final int LOOK_INTERVAL = 10;
    private static final int PATIENCE = 30;
    /** How many times as long it waits while its owner looks at it, maybe to get on. */
    private static final int COURTESY = 5;
    /** How long it tries to step aside. */
    private static final int STEP_ASIDE_TICKS = 100;
    private static final double STEP_ASIDE_SPEED = 1.2;
    /** Blocks per tick. Even a newborn keeps up with a player who walks. */
    private static final double SLOWEST = 0.23;
    /** It is stuck when it does not get this many blocks further in that many ticks. */
    private static final double PROGRESS = 2.0;
    private static final int STUCK_TICKS = 60;
    private static final int PUSH_TICKS = 100;
    /** Without a path it stops and starts all the time. Only a longer break means that it had arrived. */
    private static final int BREAK_TICKS = 20;

    private final DinosaurEntity dinosaur;
    private final Company company;
    private final double speed;
    private boolean steppingAside;
    private int nextLook;
    private int inTheWay;
    private int startedAt;
    private int nextPath;
    private Vec3 lastPlace = Vec3.ZERO;
    private int lastProgress;
    private int lastTick;

    public FollowGoal(DinosaurEntity dinosaur, double speed) {
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity owner = company.owner();
        if (owner == null || owner.isSpectator()) {
            return false;
        }
        steppingAside = !company.isLeftBehind(owner);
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
        if (owner == null || dinosaur.getNavigation().isDone()) {
            return false;
        }
        return !steppingAside || company.isLeftBehind(owner) || dinosaur.tickCount - startedAt < STEP_ASIDE_TICKS;
    }

    @Override
    public void start() {
        inTheWay = 0;
        startedAt = dinosaur.tickCount;
        nextPath = 0;
        walk();
    }

    @Override
    public void stop() {
        dinosaur.getNavigation().stop();
    }

    @Override
    public void tick() {
        LivingEntity owner = company.owner();
        if (owner == null) {
            return;
        }
        dinosaur.getLookControl().setLookAt(owner, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        if (!steppingAside) {
            walk();
        }
        pushThroughWhenStuck();
    }

    private void walk() {
        LivingEntity owner = company.owner();
        if (owner == null || dinosaur.tickCount < nextPath) {
            return;
        }
        nextPath = dinosaur.tickCount + PATH_INTERVAL;
        Vec3 place = company.placeOnGround(owner);
        double pace = steppingAside ? Math.min(speed, STEP_ASIDE_SPEED) : Math.max(speed, dinosaur.speedModifierFor(SLOWEST));
        if (place != null) {
            dinosaur.getNavigation().moveTo(place.x, place.y, place.z, pace);
        } else if (company.isLeftBehind(owner)) {
            dinosaur.getNavigation().moveTo(owner, pace);
        } else {
            dinosaur.getNavigation().stop();
        }
    }

    private void pushThroughWhenStuck() {
        int now = dinosaur.tickCount;
        if (now - lastTick > BREAK_TICKS || dinosaur.position().distanceTo(lastPlace) > PROGRESS) {
            lastPlace = dinosaur.position();
            lastProgress = now;
        } else if (now - lastProgress > STUCK_TICKS) {
            dinosaur.trees().pushThrough(PUSH_TICKS);
            lastProgress = now;
        }
        lastTick = now;
    }
}
