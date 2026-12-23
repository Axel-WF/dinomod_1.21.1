package net.axelwf.dinomod.entity.ai;

import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.core.BlockPos;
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

    Company(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Whoever it follows right now, or null if it is wild, told to stay, or its owner is not here. */
    @Nullable LivingEntity owner() {
        LivingEntity owner = dinosaur.isTame() && !dinosaur.unableToMoveToOwner() ? dinosaur.getOwner() : null;
        return owner != null && owner.level() == dinosaur.level() ? owner : null;
    }

    /** How far from its owner the middle of its body stays. */
    double distance(LivingEntity owner) {
        double size = dinosaur.bodyRadius();
        double mount = owner.getRootVehicle() instanceof DinosaurEntity other ? other.bodyRadius() : 0.0;
        return size + GAP + size * GAP_SHARE + mount;
    }

    private double farthest(LivingEntity owner) {
        return distance(owner) + SLACK + dinosaur.bodyRadius() * SLACK_SHARE;
    }

    boolean isLeftBehind(LivingEntity owner) {
        return horizontal(dinosaur.position(), center(owner)) > farthest(owner);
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

    /** The same in the water, level with its owner. */
    Vec3 placeInWater(LivingEntity owner) {
        Vec3 place = place(owner, false);
        return place == null ? center(owner) : place;
    }

    private @Nullable Vec3 place(LivingEntity owner, boolean onGround) {
        // Rather behind another one on its own side than past its owner to the other side.
        Vec3 near = place(owner, onGround, 0, DIRECTIONS / 2);
        return near == null ? place(owner, onGround, DIRECTIONS / 2, DIRECTIONS) : near;
    }

    private @Nullable Vec3 place(LivingEntity owner, boolean onGround, int from, int to) {
        Vec3 center = center(owner);
        List<DinosaurEntity> others = others();
        double start = Mth.atan2(dinosaur.getZ() - center.z, dinosaur.getX() - center.x);
        for (int ring = 0; ring < RINGS; ring++) {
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

    /** Everyone else around with the same owner, except the one they ride. */
    private List<DinosaurEntity> others() {
        return ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream()
            .filter(other -> other != dinosaur && other.isAlive() && dinosaur.hasSameOwner(other) && !other.isVehicle() && other.closerThan(dinosaur, SIGHT)).toList();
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
