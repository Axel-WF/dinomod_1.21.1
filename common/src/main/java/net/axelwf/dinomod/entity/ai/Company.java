package net.axelwf.dinomod.entity.ai;

import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** How a tame dinosaur keeps its owner company without crowding anyone: far enough away for its size, and in a place of its own. */
final class Company {
    /** Room between its owner and the nearest end of its body: a fixed distance in blocks, plus a share of its size. */
    private static final double GAP = 3.0;
    private static final double GAP_SHARE = 0.25;
    /** How much further away its owner may get before it follows. */
    private static final double SLACK = 3.0;
    private static final double SLACK_SHARE = 0.3;
    /** Those in a herd stay closer. */
    private static final double HERD_GAP = 1.5;
    private static final double HERD_GAP_SHARE = 0.1;
    private static final double HERD_SLACK = 1.5;
    private static final double HERD_SLACK_SHARE = 0.1;
    /** How many ticks ahead of its owner it thinks. */
    private static final double LEAD_TICKS = 20.0;
    /** How quickly it notices that its owner changes pace, from 0 to 1. Anyone faster than this has teleported, in blocks per tick. */
    private static final double ATTENTION = 0.2;
    private static final double TOP_SPEED = 3.0;
    private static final int FORGET_TICKS = 40;
    /** Slower than this its owner stands, in blocks per tick. */
    private static final double STANDING_SPEED = 0.04;
    /** How far those in a herd turn around their owner in one go to spread out evenly, and what is even enough, in degrees. */
    private static final double MAX_TURN = 40.0;
    private static final double EVEN = 6.0;
    private static final double TURN_PER_PUSH = 20.0;
    /** The closer two of them are the more they push each other away, but never more than at this angle. */
    private static final double CLOSEST_ANGLE = 12.0;
    /** How far apart two of them want to stand, as a share of both their sizes, and how close they put up with. */
    private static final double SPACING = 0.55;
    private static final double TOO_CLOSE = 0.65;
    private static final double SIGHT = 64.0;
    private static final int DIRECTIONS = 16;
    private static final int RINGS = 3;
    /** An owner this close to any part of its body has no room, in blocks. */
    private static final double PERSONAL_SPACE = 2.0;
    private static final double LOOK_DISTANCE = 8.0;
    /** How far up and down from its owner a place may be, in blocks. */
    private static final int CLIMB = 3;
    private static final int DROP = 6;
    /** Share of its distance from which on it no longer walks past its owner. */
    private static final double PASSING = 0.8;

    private final DinosaurEntity dinosaur;
    /** How its owner moves, level with the ground and in blocks per tick. */
    private Vec3 pace = Vec3.ZERO;
    private Vec3 lastSeen = Vec3.ZERO;
    private int lastLook = -FORGET_TICKS;

    Company(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Whoever it follows right now, or null if it is wild, told to stay, at work, or its owner is not here. */
    @Nullable LivingEntity owner() {
        LivingEntity owner = dinosaur.followsOwner() ? leader() : null;
        return owner != null && owner.level() == dinosaur.level() ? owner : null;
    }

    /** Its owner, or the mother of a baby, because she goes after him herself. */
    @Nullable LivingEntity leader() {
        LivingEntity mother = dinosaur.breeding().mother();
        return mother != null ? mother : dinosaur.getOwner();
    }

    /** Notices how its owner moves. Players do not report their speed to the server, so it is measured. */
    void watch(LivingEntity owner) {
        int ticks = dinosaur.tickCount - lastLook;
        if (ticks <= 0) {
            return;
        }
        Vec3 here = center(owner);
        Vec3 step = here.subtract(lastSeen).multiply(1.0, 0.0, 1.0).scale(1.0 / ticks);
        pace = ticks > FORGET_TICKS || step.length() > TOP_SPEED ? Vec3.ZERO : pace.lerp(step, 1.0 - Math.pow(1.0 - ATTENTION, ticks));
        lastSeen = here;
        lastLook = dinosaur.tickCount;
    }

    /** How its owner moves, in blocks per tick. */
    Vec3 pace() {
        return pace;
    }

    boolean isOwnerMoving() {
        return pace.length() > STANDING_SPEED;
    }

    /** From where its owner is to where they will be in a moment. */
    Vec3 lead() {
        return isOwnerMoving() ? pace.scale(LEAD_TICKS) : Vec3.ZERO;
    }

    /** Whether {@link FollowGoal} or {@link HerdHomeGoal} knows where to go, also in the water. */
    boolean isLed() {
        if (dinosaur.getTarget() != null || dinosaur.threat() != null) {
            return false;
        }
        LivingEntity owner = owner();
        return dinosaur.herding().isHomeBound() || owner != null && !owner.isSpectator() && dinosaur.closerThan(owner, SIGHT);
    }

    /** Whether it floats around while its owner is on land. */
    boolean isLeftInWater(LivingEntity owner) {
        return dinosaur.isInDeepWater() && !dinosaur.diving().canDive() && !owner.getRootVehicle().isInWater();
    }

    /** How far from its owner the middle of its body stays. */
    double distance(LivingEntity owner) {
        double size = dinosaur.bodyRadius();
        double mount = owner.getRootVehicle() instanceof DinosaurEntity other ? other.bodyRadius() : 0.0;
        boolean close = dinosaur.herding().isMember();
        return size + mount + (close ? HERD_GAP + size * HERD_GAP_SHARE : GAP + size * GAP_SHARE);
    }

    private double farthest(LivingEntity owner) {
        double size = dinosaur.bodyRadius();
        return dinosaur.herding().isMember() ? Math.max(distance(owner), ring(herd())) + HERD_SLACK + size * HERD_SLACK_SHARE
            : distance(owner) + SLACK + size * SLACK_SHARE;
    }

    /** Whether its owner is too far away, or soon will be. */
    boolean isLeftBehind(LivingEntity owner) {
        double farthest = farthest(owner);
        return missing(owner, farthest) > 0.0 || horizontal(dinosaur.position(), center(owner).add(lead())) > farthest;
    }

    /** How much too far away its owner is, in blocks. Counts height as well. */
    double missing(LivingEntity owner) {
        return missing(owner, farthest(owner));
    }

    private double missing(LivingEntity owner, double farthest) {
        return Math.max(horizontal(dinosaur.position(), center(owner)), Math.abs(dinosaur.getY() - owner.getY())) - farthest;
    }

    /**
     * Its place in the herd around its owner. Nobody has a fixed one: they push each other apart until they are all around, and leave the way
     * ahead free for their owner to see and to go.
     */
    Vec3 placeInHerd(LivingEntity owner) {
        List<DinosaurEntity> herd = herd();
        Vec3 center = center(owner);
        double angle = angle(dinosaur.position().subtract(center));
        double push = isOwnerMoving() ? push(angle, angle(pace), true) : 0.0;
        for (DinosaurEntity mate : herd) {
            push += push(angle, angle(mate.position().subtract(center)), dinosaur.getId() > mate.getId());
        }
        // Pushes grow with their number, the room for each shrinks with it.
        double turn = Mth.clamp(push * TURN_PER_PUSH / (herd.size() + 1), -MAX_TURN, MAX_TURN);
        angle += Math.abs(turn) < EVEN ? 0.0 : turn;
        double distance = Math.max(distance(owner), ring(herd));
        return center.add(lead()).add(new Vec3(distance, 0.0, 0.0).yRot((float) -angle * Mth.DEG_TO_RAD));
    }

    /** How strongly something in one direction from its owner pushes it around them, in the other direction. Whoever is in the same one needs a tie broken. */
    private static double push(double angle, double other, boolean tie) {
        double gap = Mth.wrapDegrees(angle - other);
        double side = Math.abs(gap) < 1.0 ? tie ? 1.0 : -1.0 : Math.signum(gap);
        // Nothing left on the far side, so that two of them end up opposite of each other.
        return side * (180.0 / Math.max(Math.abs(gap), CLOSEST_ANGLE) - 1.0);
    }

    private static double angle(Vec3 way) {
        return Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG;
    }

    /** How far from their owner everyone in the herd has room next to each other. */
    private double ring(List<DinosaurEntity> herd) {
        double around = dinosaur.bodyRadius();
        for (DinosaurEntity mate : herd) {
            around += mate.bodyRadius();
        }
        return around * 2.0 * SPACING / Math.TAU;
    }

    /** The others in its herd that follow their owner right now. */
    private List<DinosaurEntity> herd() {
        return others().stream().filter(other -> other.herding().isMember() && other.followsOwner()).toList();
    }

    /** Free ground around a place where its whole body fits, or null. Starts in one direction, in degrees, and goes around to both sides. */
    @Nullable Vec3 placeToAppear(Vec3 center, double distance, float yaw) {
        List<DinosaurEntity> others = others();
        for (int ring = 0; ring < RINGS; ring++) {
            for (int i = 0; i < DIRECTIONS; i++) {
                float turn = (i % 2 == 0 ? i / 2 : -(i + 1) / 2) * 360.0F / DIRECTIONS;
                Vec3 place = center.add(Vec3.directionFromRotation(0.0F, yaw + turn).scale(distance + ring * dinosaur.bodyRadius()));
                Vec3 ground = isFree(place, others) ? ground(place) : null;
                if (ground != null && dinosaur.level().noCollision(dinosaur, dinosaur.getBoundingBox().move(ground.subtract(dinosaur.position())))) {
                    return ground;
                }
            }
        }
        return null;
    }

    /** Whether it stands on top of its owner, who is not busy with its inventory. */
    boolean isInTheWay(LivingEntity owner) {
        if (owner.isPassenger() || owner instanceof Player player && player.containerMenu != player.inventoryMenu) {
            return false;
        }
        Vec3 middle = owner.getBoundingBox().getCenter();
        return dinosaur.closestPoint(middle).closerThan(middle, PERSONAL_SPACE);
    }

    /** Whether its owner may want something from it. */
    boolean isLookedAt(LivingEntity owner) {
        Vec3 eyes = owner.getEyePosition();
        Vec3 end = eyes.add(owner.getLookAngle().scale(LOOK_DISTANCE));
        return dinosaur.parts().stream().anyMatch(part -> part.getBoundingBox().clip(eyes, end).isPresent());
    }

    /** Whether it stands inside another one that was there first. Only one of the two thinks so, or both would leave. */
    boolean isCrowding() {
        return others().stream().anyMatch(other -> (other.getId() < dinosaur.getId() || other.isOrderedToSit())
            && horizontal(other.position(), dinosaur.position()) < spacing(other) * TOO_CLOSE);
    }

    /** The nearest free place around its owner that it can stand in, or null if there is none. */
    @Nullable Vec3 placeOnGround(LivingEntity owner) {
        return place(owner, true);
    }

    /** Where it wants to be: on dry ground, unless its owner is in the water as well. Null if there is no such place. */
    @Nullable Vec3 placeToFollow(LivingEntity owner) {
        if (!dinosaur.herding().isMember()) {
            return placeOnGround(owner);
        }
        Vec3 place = placeInHerd(owner);
        if (owner.getRootVehicle().isInWater() || !isDeepWater(place)) {
            return place;
        }
        // Right next to its owner, or it would wait on the wrong side of a river.
        return place(owner, true, 0, DIRECTIONS, 1);
    }

    private boolean isDeepWater(Vec3 place) {
        Level level = dinosaur.level();
        BlockPos.MutableBlockPos pos = BlockPos.containing(place).mutable().move(0, CLIMB, 0);
        for (int i = 0; i <= CLIMB + DROP; i++, pos.move(0, -1, 0)) {
            if (level.getFluidState(pos).is(FluidTags.WATER)) {
                return level.getFluidState(pos.move(0, -Mth.ceil(dinosaur.paddleDepth()), 0)).is(FluidTags.WATER);
            }
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return false;
            }
        }
        return false;
    }

    /** The same in the water, level with its owner. */
    Vec3 placeInWater(LivingEntity owner) {
        Vec3 place = place(owner, false);
        return place == null ? center(owner) : place;
    }

    private @Nullable Vec3 place(LivingEntity owner, boolean onGround) {
        // Rather behind another one on its own side than past its owner to the other side.
        Vec3 near = place(owner, onGround, 0, DIRECTIONS / 2, RINGS);
        return near == null ? place(owner, onGround, DIRECTIONS / 2, DIRECTIONS, RINGS) : near;
    }

    private @Nullable Vec3 place(LivingEntity owner, boolean onGround, int from, int to, int rings) {
        Vec3 center = center(owner).add(lead());
        List<DinosaurEntity> others = others();
        double start = Mth.atan2(dinosaur.getZ() - center.z, dinosaur.getX() - center.x);
        for (int ring = 0; ring < rings; ring++) {
            double radius = distance(owner) + ring * dinosaur.bodyRadius();
            for (int i = from; i < to; i++) {
                // Right where it is first, then further and further to both sides.
                double angle = start + (i % 2 == 0 ? i / 2 : -(i + 1) / 2) * Math.TAU / DIRECTIONS;
                Vec3 place = center.add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius);
                if (isFree(place, others)) {
                    Vec3 found = onGround ? ground(place) : place;
                    if (found != null) {
                        return found;
                    }
                }
            }
        }
        return null;
    }

    /** Whether it can stroll there without leaving its owner, walking over them, or getting in the way of another one. */
    boolean leavesRoom(LivingEntity owner, Vec3 place) {
        Vec3 center = center(owner);
        double distance = distance(owner);
        double there = horizontal(place, center);
        return there >= distance && there <= farthest(owner)
            && passing(center, dinosaur.position(), place) >= Math.min(distance * PASSING, horizontal(dinosaur.position(), center))
            && isFree(place, others());
    }

    private boolean isFree(Vec3 place, List<DinosaurEntity> others) {
        return others.stream().noneMatch(other -> horizontal(destination(other), place) < spacing(other));
    }

    /** Everyone else around with the same owner, except the one they ride and the one on their shoulder. */
    private List<DinosaurEntity> others() {
        return ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream()
            .filter(other -> other != dinosaur && other.isAlive() && dinosaur.hasSameOwner(other) && !other.isVehicle() && !other.perching().isActive() && other.closerThan(dinosaur, SIGHT)).toList();
    }

    private double spacing(DinosaurEntity other) {
        return (dinosaur.bodyRadius() + other.bodyRadius()) * SPACING;
    }

    /** Where another one is going, so that two of them do not pick the same place. */
    private static Vec3 destination(DinosaurEntity other) {
        BlockPos target = other.getNavigation().isDone() ? null : other.getNavigation().getTargetPos();
        return target == null ? other.position() : Vec3.atBottomCenterOf(target);
    }

    private static Vec3 center(LivingEntity owner) {
        Entity vehicle = owner.getRootVehicle();
        return vehicle.position();
    }

    /** The place on the ground above or below, or null inside a hill, over a cliff and in water. */
    private @Nullable Vec3 ground(Vec3 place) {
        Level level = dinosaur.level();
        BlockPos.MutableBlockPos pos = BlockPos.containing(place).mutable().move(0, CLIMB, 0);
        for (int i = 0; i <= CLIMB + DROP; i++, pos.move(0, -1, 0)) {
            if (!level.getBlockState(pos).getCollisionShape(level, pos).isEmpty()) {
                return i == 0 || !level.getFluidState(pos.above()).isEmpty() ? null : new Vec3(place.x, pos.getY() + 1.0, place.z);
            }
        }
        return null;
    }

    private static double horizontal(Vec3 from, Vec3 to) {
        return to.subtract(from).horizontalDistance();
    }

    /** How close the straight way from one place to another gets to a point, level with the ground. */
    private static double passing(Vec3 point, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from).multiply(1.0, 0.0, 1.0);
        double length = way.lengthSqr();
        double share = length == 0.0 ? 0.0 : Mth.clamp(point.subtract(from).dot(way) / length, 0.0, 1.0);
        return horizontal(from.add(way.scale(share)), point);
    }
}
