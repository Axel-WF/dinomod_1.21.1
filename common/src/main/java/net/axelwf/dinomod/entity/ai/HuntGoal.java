package net.axelwf.dinomod.entity.ai;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import net.axelwf.dinomod.entity.Blow;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Runs a target down. Charges at where it is going, in a straight line whenever the ground allows it,
 * and snaps at it without slowing down. Targets that stand still get the heavier, lunging bites.
 */
public class HuntGoal extends Goal {
    private static final int ROAR_INTERVAL = 600;
    /** Closer targets are attacked right away. In blocks at scale 1. */
    private static final float ROAR_DISTANCE = 16.0F;
    private static final int BITE_INTERVAL = 8;
    private static final int LOOK_INTERVAL = 4;
    /** Ticks between looking for a new path: at least, and at most that much longer. Otherwise a whole pack would do it in the same tick. */
    private static final int REPATH_INTERVAL = 12;
    private static final int REPATH_VARIATION = 8;
    /** Ticks into a lunge during which the body still follows the target. */
    private static final int AIM_TICKS = 5;
    private static final float MAX_ANGLE = 18.0F;
    private static final float BACK_UP_SPEED = -0.5F;
    /** Blocks per tick under which a target counts as standing still. */
    private static final double STANDING_SPEED = 0.06;
    /** Most ticks of the target's movement to aim ahead. */
    private static final double MAX_LEAD = 15.0;
    /** How long it puts up with being shot by something it cannot reach. */
    private static final int PATIENCE = 60;
    private static final int RECENTLY = 100;
    /** Blocks per tick it speeds up for every block the target is ahead of the jaws, to not run past it. */
    private static final double PACING = 0.08;
    /** Where it looks for room around a target below it, in degrees from the far side. */
    private static final float[] TURNING_ANGLES = {0.0F, 45.0F, -45.0F, 90.0F, -90.0F};
    /** How close it gets to that place, in blocks at scale 1, and how long it tries. */
    private static final double TURNING_DISTANCE = 1.5;
    private static final int TURNING_TICKS = 100;
    private static final double GROUND_DEPTH = 0.5;
    /** Ticks from starting a running bite to the jaws arriving. */
    private static final int RUNNING_BITE_DELAY = 7;

    /** Ticks after any attack before it bites at its feet again, among several enemies and with only one. He would have no chance otherwise. */
    private static final int NEAR_BITE_INTERVAL = 20;
    private static final int LONE_BITE_INTERVAL = 30;
    /** Where it looks for others who are after it, in blocks at scale 1. */
    private static final double CROWD_RADIUS = 8.0;
    /** So many have to be close to it before it turns on all of them at once. */
    private static final int CROWD = 2;
    /** It does the same to one it would have to turn this far for, in degrees. */
    private static final float BEHIND = 75.0F;
    private static final Reach ANYWHERE = new Reach(0.0F, Float.MAX_VALUE);

    protected final DinosaurEntity dinosaur;
    protected final double speed;
    private final Reach lunge;
    private final Reach snap;
    private final float lowBiteHeight;
    private final float maxBiteHeight;
    private Vec3 ownPosition = Vec3.ZERO;
    private Vec3 ownVelocity = Vec3.ZERO;
    private final Quarry quarry = new Quarry();
    /** The one it has been watching. */
    private @Nullable LivingEntity watched;
    /** Whether none of its bites got down to the target from the higher ground it came from. */
    private boolean cameFromAbove;
    /** Where it walks to have room for a bite on the ground of the target, or null. */
    private @Nullable Vec3 turningPlace;
    private int turnsUntil;
    private boolean clearRun;
    private int helplessTicks;
    private int nextRoar;
    private int nextBite;
    /** The last tick in which it was still attacking. */
    private int lastAttack;
    private int nextLook;
    private int nextPath;

    /**
     * @param lunge where a target has to be when a standing bite starts. For small ones only what the jaws get to, see {@link net.axelwf.dinomod.entity.Striking#reach}
     * @param snap where a target has to be when a running bite lands. The same goes for those who stand still
     * @param lowBiteHeight targets that do not stand taller than this are bitten at the ground
     * @param maxBiteHeight targets standing higher than this are out of reach
     */
    public HuntGoal(DinosaurEntity dinosaur, double speed, Reach lunge, Reach snap, float lowBiteHeight, float maxBiteHeight) {
        this.dinosaur = dinosaur;
        this.speed = speed;
        this.lunge = lunge;
        this.snap = snap;
        this.lowBiteHeight = lowBiteHeight;
        this.maxBiteHeight = maxBiteHeight;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = dinosaur.getTarget();
        return target != null && target.isAlive();
    }

    @Override
    public void start() {
        LivingEntity target = dinosaur.getTarget();
        dinosaur.setAggressive(true);
        ownPosition = dinosaur.position();
        watch(target);
        helplessTicks = 0;
        cameFromAbove = false;
        turningPlace = null;
        nextLook = 0;
        nextPath = 0;
        if (announces(target)) {
            roar();
        }
    }

    private void watch(LivingEntity target) {
        watched = target;
        quarry.start(target);
    }

    /** Whether it roars before going after a new target. */
    protected boolean announces(LivingEntity target) {
        return dinosaur.distanceTo(target) > ROAR_DISTANCE * dinosaur.getScale();
    }

    protected void roar() {
        if (dinosaur.tickCount >= nextRoar && dinosaur.perform(DinosaurAction.ROAR)) {
            nextRoar = dinosaur.tickCount + ROAR_INTERVAL;
        }
    }

    @Override
    public void stop() {
        dinosaur.setAggressive(false);
        watched = null;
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
        if (target != watched) {
            // Where the last one was says nothing about how fast this one is.
            watch(target);
        }
        quarry.watch(target);
        ownVelocity = dinosaur.position().subtract(ownPosition).multiply(1.0, 0.0, 1.0);
        ownPosition = dinosaur.position();
        dinosaur.getLookControl().setLookAt(target, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        Vec3 point = placeToBite(target);
        if (dinosaur.isRooted()) {
            dinosaur.getNavigation().stop();
            if (isAiming()) {
                dinosaur.turnTowards(dinosaur.action() == dinosaur.striking().nearBite() ? target.position() : point);
            }
        } else if (fightsAtItsFeet(target, point)) {
            dinosaur.getNavigation().stop();
        } else if (isBehindWall(target, point)) {
            // Looks for a way around instead of biting the wall.
            charge(target, point);
        } else {
            attack(target, point);
        }
        if (!dinosaur.isRooted()) {
            helplessTicks = canReach(target, point) ? Math.max(helplessTicks - 1, 0) : helplessTicks + 1;
        }
        if (dinosaur.isActing()) {
            nextBite = dinosaur.tickCount + BITE_INTERVAL;
            if (dinosaur.action().isAttack()) {
                lastAttack = dinosaur.tickCount;
            }
        }
        if (helplessTicks >= PATIENCE && dinosaur.getLastHurtByMob() == target
            && dinosaur.tickCount - dinosaur.getLastHurtByMobTimestamp() < RECENTLY) {
            dinosaur.fleeFrom(target);
        }
    }

    // ---- whoever is too close for its long bites

    /** Takes whoever it can reach best right now, or waits for the target to get in front of its jaws. Only for those with a bite for that. */
    private boolean fightsAtItsFeet(LivingEntity target, Vec3 point) {
        DinosaurAction bite = dinosaur.striking().nearBite();
        if (bite == null || dinosaur.isFree() || isSnapping() || dinosaur.stealing().isAfter(target) || dinosaur.isActing() && !dinosaur.action().isIdle()) {
            return false;
        }
        if (dinosaur.tickCount >= nextBite) {
            List<LivingEntity> enemies = enemies(target);
            if (sweeps(enemies, bite)) {
                return true;
            }
            if ((snapWouldLand(target, point) || lungeReaches(target, point) && angle(target) <= BEHIND) && dinosaur.cover().isExposed(target)) {
                return false;
            }
            boolean ready = dinosaur.tickCount >= lastAttack + (enemies.size() > 1 ? NEAR_BITE_INTERVAL : LONE_BITE_INTERVAL);
            for (LivingEntity enemy : enemies) {
                // Lunges at the target come from corner() and stopping for one is nothing for somebody it runs after.
                if (ready && attack(enemy, bite) || enemy != target && attack(enemy, heavyBite(enemy))) {
                    return true;
                }
            }
        }
        return !lungeReaches(target, point) && waits(target, bite);
    }

    /** Whether the target stands where one of its long bites gets it. */
    private boolean lungeReaches(LivingEntity target, Vec3 point) {
        Bite bite = standsStill() ? biteFor(target) : null;
        return bite != null && distance(point) >= bite.reach.min() && distance(point) <= bite.reach.max();
    }

    /** The target first, and then everybody else around it who is after it. */
    private List<LivingEntity> enemies(LivingEntity target) {
        List<LivingEntity> enemies = new ArrayList<>();
        AABB around = dinosaur.getBoundingBox().inflate(CROWD_RADIUS * dinosaur.getScale());
        if (dinosaur.cover().isExposed(target)) {
            enemies.add(target);
        }
        for (Mob mob : dinosaur.level().getEntitiesOfClass(Mob.class, around, mob -> mob != target && mob.getTarget() == dinosaur && dinosaur.canBite(mob) && dinosaur.canAttack(mob))) {
            if (dinosaur.cover().isExposed(mob)) {
                enemies.add(mob);
            }
        }
        return enemies;
    }

    private Vec3 velocity(LivingEntity enemy) {
        return enemy == watched ? targetVelocity() : enemy.position().subtract(enemy.xo, enemy.yo, enemy.zo).multiply(1.0, 0.0, 1.0);
    }

    /** Knocks all of them away at once if there are several, or one whom it would have to turn around for. */
    private boolean sweeps(List<LivingEntity> enemies, DinosaurAction bite) {
        Blow sweep = dinosaur.striking().sweep();
        if (sweep == null) {
            return false;
        }
        int close = 0;
        boolean unreachable = false;
        for (LivingEntity enemy : enemies) {
            if (distance(DinosaurEntity.closestPoint(enemy, dinosaur.position())) < lunge.min() && dinosaur.striking().willHit(sweep.action(), enemy, velocity(enemy), 0)) {
                close++;
                unreachable |= isAtItsLegs(enemy, bite) || angle(enemy) > BEHIND;
            }
        }
        return (close >= CROWD || unreachable) && dinosaur.striking().perform(sweep);
    }

    private boolean isAtItsLegs(LivingEntity enemy, DinosaurAction bite) {
        Reach reach = dinosaur.striking().reach(bite, enemy, ANYWHERE);
        return reach != null && distance(place(enemy)) < reach.min();
    }

    /** What has to be under the jaws to hit it. */
    private Vec3 place(LivingEntity enemy) {
        return dinosaur.striking().isMouthful(enemy) ? enemy.position() : DinosaurEntity.closestPoint(enemy, dinosaur.position());
    }

    /** How far it would have to turn for this one, in degrees. */
    private float angle(LivingEntity enemy) {
        Vec3 way = enemy.position().subtract(dinosaur.position());
        return Mth.degreesDifferenceAbs(dinosaur.yBodyRot, (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F);
    }

    /** Goes for this one from now on, if this attack would hit it. */
    private boolean attack(LivingEntity enemy, DinosaurAction attack) {
        if (!dinosaur.striking().willHit(attack, enemy, velocity(enemy), AIM_TICKS) || !dinosaur.perform(attack)) {
            return false;
        }
        dinosaur.setTarget(enemy);
        return true;
    }

    private DinosaurAction heavyBite(LivingEntity enemy) {
        return (enemy.getBoundingBox().maxY - dinosaur.getY()) / dinosaur.getScale() < lowBiteHeight ? dinosaur.attacks().low() : dinosaur.attacks().high();
    }

    /** Turns to a target at its feet, so that the next bite gets it. It only backs up from one whom not even that would reach. */
    private boolean waits(LivingEntity target, DinosaurAction bite) {
        Reach reach = dinosaur.striking().reach(bite, target, ANYWHERE);
        double distance = distance(place(target));
        if (reach == null || distance > reach.max() || !dinosaur.cover().isExposed(target)) {
            return false;
        }
        Vec3 way = target.position().subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        double circling = Math.abs(way.cross(targetVelocity()).y) / Math.max(way.lengthSqr(), 1.0) * Mth.RAD_TO_DEG;
        // Whoever runs around it faster than it can turn comes past its jaws by himself.
        if (circling <= dinosaur.physique().agility().turnSpeed()) {
            dinosaur.turnTowards(target.position());
        }
        // Backing up while it still turns would lead it around somebody this close in circles.
        if (distance < reach.min() && angle(target) <= MAX_ANGLE) {
            dinosaur.getMoveControl().strafe(BACK_UP_SPEED, 0.0F);
        }
        return true;
    }

    /** Whether it is close enough, but something solid is in between. */
    private boolean isBehindWall(LivingEntity target, Vec3 point) {
        return distance(point) <= lunge.max() && !dinosaur.isFree() && !dinosaur.isActing() && !dinosaur.charging().isActive() && dinosaur.grasping().prey() == null
            && !dinosaur.cover().isExposed(target);
    }

    /** Whether its body still follows the target during its action. */
    protected boolean isAiming() {
        return dinosaur.action() == DinosaurAction.ROAR || dinosaur.action() == DinosaurAction.SCRAPE || !dinosaur.action().isWhip() && dinosaur.actionTicks() < AIM_TICKS;
    }

    /**
     * Its closest point, unless that is too close for the jaws. Something huge can begin right here and still have enough body where the jaws
     * come down. If it does not, this is its middle: the closest point is somewhere else in every tick, so whoever turns towards that while
     * backing up never gets anywhere. For somebody small it is always the middle, or the jaws come down on the tip of a tail.
     */
    private Vec3 placeToBite(LivingEntity target) {
        Vec3 closest = dinosaur.placeToStrike(target);
        Vec3 middle = new Vec3(target.getX(), closest.y, target.getZ());
        if (standsStill() && dinosaur.striking().isMouthful(target)) {
            return middle;
        }
        Bite bite = standsStill() ? biteFor(target) : null;
        Reach reach = bite == null ? lunge : bite.reach;
        if (distance(closest) >= reach.min()) {
            return closest;
        }
        Vec3 way = target.position().subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 jaws = new Vec3(dinosaur.getX(), closest.y, dinosaur.getZ()).add(way.scale(reach.middle() * dinosaur.getScale()));
        Vec3 inReach = DinosaurEntity.closestPoint(target, jaws);
        return distance(inReach) >= reach.min() ? inReach : middle;
    }

    /** What it bites a target with that stands still, and where that has to be to get hit. Null if none of its bites get up or down to it from here. */
    private @Nullable Bite biteFor(LivingEntity target) {
        double top = (target.getBoundingBox().maxY - dinosaur.getY()) / dinosaur.getScale();
        DinosaurAction heavy = top < lowBiteHeight ? dinosaur.attacks().low() : dinosaur.attacks().high();
        Reach reach = dinosaur.striking().reach(heavy, target, lunge);
        if (reach != null) {
            return new Bite(heavy, reach);
        }
        // Some only get down to the ground with the quick one.
        reach = dinosaur.striking().reach(dinosaur.attacks().running(), target, snap);
        return reach == null ? null : new Bite(dinosaur.attacks().running(), reach);
    }

    /** Where a target has to be when a running bite lands. Whoever moves may be somewhere else by then, so only those who stand still have to be right under the jaws. */
    private @Nullable Reach snapReach(LivingEntity target) {
        return standsStill() ? dinosaur.striking().reach(dinosaur.attacks().running(), target, snap) : snap;
    }

    private boolean standsStill() {
        return targetVelocity().length() < STANDING_SPEED;
    }

    /** Whether it is in a running bite and the jaws have not closed yet. */
    private boolean isSnapping() {
        return dinosaur.action() == dinosaur.attacks().running() && dinosaur.actionTicks() <= dinosaur.action().lastBiteTick();
    }

    /** Goes for the target. Runs every tick in which it is free to move. */
    protected void attack(LivingEntity target, Vec3 point) {
        if (!standsStill()) {
            cameFromAbove = false;
            turningPlace = null;
        }
        if (turningPlace != null) {
            walkAround(turningPlace);
        } else if (standsStill() && !isSnapping() && isInBiteReach(target, point)) {
            corner(target, point);
        } else {
            // Also in the middle of a running bite, because stopping there would leave it short.
            cameFromAbove |= standsStill() && distance(point) <= lunge.max() && biteFor(target) == null;
            charge(target, point);
        }
    }

    private void walkAround(Vec3 place) {
        navigation().stop();
        dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, speed());
        if (dinosaur.tickCount >= turnsUntil || distance(place) < TURNING_DISTANCE) {
            turningPlace = null;
        }
    }

    /** Where there is room for a bite on the ground it stands on: on the far side of the target, or beside it. Null if nowhere. */
    private @Nullable Vec3 findTurningPlace(LivingEntity target, Reach reach) {
        Vec3 way = target.position().subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 middle = target.position().with(Direction.Axis.Y, dinosaur.getY());
        for (float angle : TURNING_ANGLES) {
            Vec3 place = middle.add(way.yRot(angle * Mth.DEG_TO_RAD).scale((reach.min() + TURNING_DISTANCE) * dinosaur.getScale()));
            AABB body = dinosaur.getBoundingBox().move(place.subtract(dinosaur.position()));
            if (dinosaur.level().noCollision(dinosaur, body) && !dinosaur.level().noCollision(dinosaur, body.move(0.0, -GROUND_DEPTH, 0.0))) {
                return place;
            }
        }
        return null;
    }

    /** Whether it does not have to come any closer. Not if the target is below it: closer means down there, where the jaws get to it. */
    private boolean isInBiteReach(LivingEntity target, Vec3 point) {
        if (isTooHigh(target)) {
            return distance(point) <= lunge.max();
        }
        Bite bite = biteFor(target);
        return bite != null && distance(point) <= bite.reach.max();
    }

    /** Blocks per tick, level with the ground. */
    protected Vec3 targetVelocity() {
        return quarry.velocity();
    }

    /** False once it stands right under or above the target, or as close as any path leads. */
    protected boolean canReach(LivingEntity target, Vec3 point) {
        boolean comesCloser = clearRun || !navigation().isDone();
        if (distance(point) > lunge.max()) {
            return comesCloser;
        }
        return !isTooHigh(target) && dinosaur.cover().isExposed(target)
            && (biteFor(target) != null || comesCloser && distance(point) >= lunge.min());
    }

    protected boolean isTooHigh(LivingEntity target) {
        return target.getY() - dinosaur.getY() > maxBiteHeight * dinosaur.getScale();
    }

    protected double distance(Vec3 point) {
        return point.subtract(dinosaur.position()).horizontalDistance() / dinosaur.getScale();
    }

    /** Lines up a lunging bite on a target that is not going anywhere. */
    protected void corner(LivingEntity target, Vec3 point) {
        dinosaur.getNavigation().stop();
        float angle = dinosaur.turnTowards(point);
        Bite bite = biteFor(target);
        if (isTooHigh(target)) {
            roar();
        } else if (distance(point) < (bite == null ? lunge : bite.reach).min()) {
            dinosaur.getMoveControl().strafe(BACK_UP_SPEED, 0.0F);
            if (cameFromAbove && bite != null && dinosaur.onGround()) {
                // Backing up would only bring it up there again.
                cameFromAbove = false;
                turningPlace = findTurningPlace(target, bite.reach);
                turnsUntil = dinosaur.tickCount + TURNING_TICKS;
            }
        } else if (bite != null && angle <= MAX_ANGLE && canBite()) {
            dinosaur.perform(bite.action);
        }
    }

    /** Whoever only wants to steal waits for a chance to leap instead. */
    protected boolean canBite() {
        return !dinosaur.isActing() && dinosaur.tickCount >= nextBite && !dinosaur.stealing().isAfter(dinosaur.getTarget())
            && dinosaur.getTarget() != null && dinosaur.cover().isExposed(dinosaur.getTarget());
    }

    /** Runs at the target, or at where it is heading, and snaps at it on the way. */
    protected void charge(LivingEntity target, Vec3 point) {
        if (canBite() && snapWouldLand(target, point) && !savesItself(target)) {
            dinosaur.perform(dinosaur.attacks().running());
        }
        double topSpeed = dinosaur.groundSpeed(speed());
        Vec3 ahead = target.position().add(targetVelocity().scale(Math.min(target.position().subtract(dinosaur.position()).horizontalDistance() / topSpeed, MAX_LEAD)));
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            clearRun = navigation().canWalkStraightTo(ahead);
        }
        if (clearRun) {
            navigation().stop();
            dinosaur.getMoveControl().setWantedPosition(ahead.x, ahead.y, ahead.z, pace(target, point));
            return;
        }
        if (dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + REPATH_INTERVAL + dinosaur.getRandom().nextInt(REPATH_VARIATION);
            navigation().moveTo(target, speed());
        }
        if (navigation().isDone()) {
            // Out of reach, like across deep water: let it know what is waiting.
            dinosaur.turnTowards(point);
            roar();
        }
    }

    /** Full speed until the target is in front of the jaws, then just enough to keep it there. */
    private double pace(LivingEntity target, Vec3 point) {
        if (standsStill() && isSnapping()) {
            return dinosaur.speedModifierFor(ownVelocity.length());
        }
        double lead = distance(point) - placeToStop(target);
        return Math.min(speed(), dinosaur.speedModifierFor(targetVelocity().length() + Math.max(lead * PACING, -targetVelocity().length() / 2.0)));
    }

    /** How far from the target it stops running, in blocks at scale 1. */
    private double placeToStop(LivingEntity target) {
        if (!standsStill()) {
            return snap.middle();
        }
        Bite bite = biteFor(target);
        // If none of its bites get down there, it walks on until it is on the same ground.
        return bite == null ? 0.0 : Math.min(bite.reach.middle(), snap.middle());
    }

    /** Multiple of its movement speed at which it runs after its target right now. */
    protected double speed() {
        return speed;
    }

    /** Whether it has something better in mind than snapping at a target it runs after. */
    protected boolean savesItself(LivingEntity target) {
        return false;
    }

    protected DinosaurNavigation navigation() {
        return (DinosaurNavigation) dinosaur.getNavigation();
    }

    /** Whether the target will be in front of the jaws when they come down, if both keep moving like now. */
    private boolean snapWouldLand(LivingEntity target, Vec3 point) {
        Reach reach = snapReach(target);
        if (reach == null) {
            return false;
        }
        Vec3 gap = point.subtract(dinosaur.position()).add(targetVelocity().subtract(ownVelocity).scale(RUNNING_BITE_DELAY));
        double distance = gap.horizontalDistance() / dinosaur.getScale();
        double height = gap.y / dinosaur.getScale();
        double facing = gap.multiply(1.0, 0.0, 1.0).normalize().dot(dinosaur.forward());
        return distance >= reach.min() && distance <= reach.max()
            && height > -1.5 && height < lowBiteHeight
            && facing >= Mth.cos(MAX_ANGLE * Mth.DEG_TO_RAD);
    }

    private record Bite(DinosaurAction action, Reach reach) {
    }

    /** Nearest and farthest distance from the dinosaur's centre, in blocks at scale 1. */
    public record Reach(float min, float max) {
        float middle() {
            return (min + max) / 2.0F;
        }
    }
}
