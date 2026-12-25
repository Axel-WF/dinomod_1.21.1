package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Pouncing;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Sneaks up on a new target: growls once, gets behind it, freezes while it looks, and leaps from close by. For wild ones that hide without a
 * burrow. When that is over, whatever goal attacks openly takes its place, so that one needs a lower priority. Whether it is still hidden is
 * up to {@link net.axelwf.dinomod.entity.Hiding}.
 */
public final class StalkGoal extends Goal {
    /** After that it has had enough. */
    private static final int PATIENCE = 1200;
    private static final int LOOK_INTERVAL = 5;
    private static final int PATH_INTERVAL = 15;
    private static final int LEAP_CHECK_INTERVAL = 2;
    /** It leaps this much before its target would notice it anyway, in blocks. */
    private static final double LEAP_MARGIN = 1.5;
    /** Blocks per tick: the slowest, what it is faster than its target, and the fastest it can go without a sound. */
    private static final double PACE = 0.065;
    private static final double GAIN = 0.03;
    private static final double FASTEST = 0.1;
    /** While its target faces it more than this, from -1 for the back of its head to 1, it walks around it. */
    private static final double BEHIND = -0.1;
    /** How far around it heads in one go, in radians, and how much closer it gets meanwhile. */
    private static final float AROUND = 0.6F;
    private static final double CLOSER = 0.93;
    /** It walks around at least this much further away than it could leap, in blocks. */
    private static final double ROOM = 3.0;

    private final DinosaurEntity dinosaur;
    private final Quarry quarry = new Quarry();
    private Vec3 place = Vec3.ZERO;
    private boolean clear;
    private boolean circling;
    private int giveUpAt;
    private int nextLook;
    private int nextPath;
    private int nextLeapCheck;

    public StalkGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    /** Not in the middle of a hunt, and not when it or one of its mates has a reason to be angry. */
    @Override
    public boolean canUse() {
        LivingEntity target = dinosaur.getTarget();
        return target != null && dinosaur.isWildHunter() && !dinosaur.isAggressive() && !dinosaur.isRooted() && dinosaur.onGround()
            && dinosaur.hiding().isPossible() && !isOpenFight(target);
    }

    private boolean isOpenFight(LivingEntity target) {
        return dinosaur.getLastHurtByMob() == target || dinosaur.pack().isFighting(target);
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = dinosaur.getTarget();
        return target != null && (dinosaur.action() == DinosaurAction.POUNCE || dinosaur.hiding().isStalking() && !isOpenFight(target));
    }

    @Override
    public void start() {
        quarry.start(dinosaur.getTarget());
        giveUpAt = dinosaur.tickCount + PATIENCE;
        nextLook = 0;
        nextPath = 0;
        nextLeapCheck = 0;
        dinosaur.getNavigation().stop();
        if (dinosaur.hiding().start()) {
            dinosaur.perform(DinosaurAction.GROWL);
        }
    }

    @Override
    public void stop() {
        dinosaur.hiding().end();
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = dinosaur.getTarget();
        if (target == null) {
            return;
        }
        quarry.watch(target);
        dinosaur.getLookControl().setLookAt(target, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        if (dinosaur.action() == DinosaurAction.POUNCE) {
            if (dinosaur.actionTicks() < Pouncing.WINDUP_TICKS) {
                dinosaur.turnTowards(target.position());
            }
            dinosaur.pouncing().aim(target.position(), quarry.velocity());
        } else if (dinosaur.tickCount >= giveUpAt) {
            dinosaur.hiding().giveUp();
        } else if (dinosaur.closerThan(target, dinosaur.hide().ambush() + LEAP_MARGIN)) {
            dinosaur.getNavigation().stop();
            if (!leap(target)) {
                dinosaur.turnTowards(target.position());
                creep(target.position());
            }
        } else if (dinosaur.hiding().isWatched()) {
            dinosaur.getNavigation().stop();
        } else {
            sneak(target);
        }
    }

    private boolean leap(LivingEntity target) {
        if (dinosaur.tickCount < nextLeapCheck) {
            return false;
        }
        nextLeapCheck = dinosaur.tickCount + LEAP_CHECK_INTERVAL;
        return dinosaur.pouncing().canReach(target, quarry.velocity()) && dinosaur.pouncing().start();
    }

    private void sneak(LivingEntity target) {
        DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            findPlace(target, navigation);
        }
        if (clear) {
            navigation.stop();
            creep(place);
            return;
        }
        if (dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            navigation.moveTo(place.x, place.y, place.z, pace());
        }
        navigation.setSpeedModifier(pace());
    }

    private void creep(Vec3 place) {
        dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, pace());
    }

    /** Straight to its target from behind. From the front it takes a curve first, unless something is in the way there. */
    private void findPlace(LivingEntity target, DinosaurNavigation navigation) {
        Vec3 way = dinosaur.position().subtract(target.position()).multiply(1.0, 0.0, 1.0);
        Vec3 view = Vec3.directionFromRotation(0.0F, target.getYHeadRot());
        double nearest = dinosaur.hide().ambush() + ROOM;
        circling = way.length() > nearest && way.normalize().dot(view) > BEHIND;
        if (circling) {
            Vec3 left = way.yRot(AROUND);
            Vec3 right = way.yRot(-AROUND);
            Vec3 around = left.dot(view) < right.dot(view) ? left : right;
            place = target.position().add(around.normalize().scale(Math.max(way.length() * CLOSER, nearest)));
            clear = navigation.canWalkStraightTo(place);
            if (clear) {
                return;
            }
            circling = false;
        }
        place = target.position();
        clear = navigation.canWalkStraightTo(place);
    }

    /** As a multiple of its speed. */
    private double pace() {
        return dinosaur.speedModifierFor(circling ? FASTEST : Mth.clamp(quarry.velocity().length() + GAIN, PACE, FASTEST));
    }
}
