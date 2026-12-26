package net.axelwf.dinomod.entity;

import it.unimi.dsi.fastutil.longs.Long2BooleanOpenHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.IntStream;
import net.axelwf.dinomod.animation.Bends;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.axelwf.dinomod.entity.hitbox.HitboxRig;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Keeps the parts out of walls that reach out of its movement box. Neck and tail bend to the side where there is room, which is only for the eye
 * and the hit boxes, so it never gets stuck because of that. That only helps up to a point, so a rider cannot walk it any closer, and by itself it stops
 * strolling before its head gets there. Tiny ones reach nowhere, so they never even look. Runs on both sides.
 */
public final class Elbowroom {
    private static final Map<String, Body> BODIES = new ConcurrentHashMap<>();
    private static final int NECK_BEND = 90;
    private static final int TAIL_BEND = 120;
    /** A tail bends most at the hips. */
    private static final float TAIL_TAPER = 0.9F;
    private static final int LOOK_INTERVAL = 4;
    /** Nobody sees it from further away, in blocks. */
    private static final double SEEN_FROM = 64.0;
    /** Share of a box that has to be free. They are a bit bigger than what is in them. */
    private static final float CORE = 0.75F;
    /** How much more room it needs to straighten up again, in blocks, so that it does not flutter. */
    private static final double SPARE = 0.35;
    /** Share of the way that it bends in every tick. */
    private static final float SPEED = 0.18F;
    /** Another way has to be this much better, or it would not make up its mind in a corner. */
    private static final double BETTER = 0.8;
    /** How far apart it looks for walls between its body and another part, in blocks. */
    private static final double LOOK_STEP = 0.5;
    /** A rider can walk up to a wall until its neck has to bend this far, in radians. */
    private static final float RIDDEN_BEND = 60.0F * Mth.DEG_TO_RAD;
    /** Room that is left in front of it, in blocks. */
    private static final double MARGIN = 0.4;
    /** The same to the side while it turns, in degrees. */
    private static final float TURN_MARGIN = 10.0F;
    /** It has nearly arrived within this many times its own reach. */
    private static final double NEARLY = 1.5;
    /** Cosine of the angle within which it walks straight ahead. */
    private static final double ON_COURSE = 0.9;
    private static final float BLOCKS_PER_PIXEL = 1.0F / 16.0F;

    private final DinosaurEntity dinosaur;
    private final Body body;
    private final Part neck;
    private final Part tail;
    /** What each block is, kept while it looks around once. */
    private final Long2BooleanOpenHashMap known = new Long2BooleanOpenHashMap();

    Elbowroom(DinosaurEntity dinosaur, int[] neckBones) {
        this.dinosaur = dinosaur;
        this.body = BODIES.computeIfAbsent(dinosaur.species().name(), name -> new Body(dinosaur.species(), neckBones));
        this.neck = new Part(body.neck);
        this.tail = new Part(body.tail);
    }

    void tick() {
        if (dinosaur.species().isTiny()) {
            return;
        }
        boolean stands = dinosaur.isAlive() && !dinosaur.isFree() && !dinosaur.isLyingDown() && !dinosaur.isAfloat() && !dinosaur.isBundled()
            && !dinosaur.perching().isActive() && !dinosaur.rolling().isActive() && !dinosaur.hiding().isBuried();
        boolean looks = dinosaur.tickCount % LOOK_INTERVAL == 0;
        boolean seen = looks && stands && dinosaur.level().hasNearbyAlivePlayer(dinosaur.getX(), dinosaur.getY(), dinosaur.getZ(), SEEN_FROM);
        boolean busy = dinosaur.isActing() && !dinosaur.action().isIdle();
        // What it does with its head and its tail on purpose always goes first.
        neck.tick(stands && !busy && dinosaur.grasping().prey() == null, seen, Mth.wrapDegrees(dinosaur.yHeadRot - dinosaur.yBodyRot) * Mth.DEG_TO_RAD);
        tail.tick(stands && !(busy && dinosaur.action().isWhip()), seen, 0.0F);
        known.clear();
    }

    void apply(Pose pose, float partialTick) {
        neck.apply(pose, partialTick);
        tail.apply(pose, partialTick);
    }

    /** Whether it gets too close to a wall for its neck to bend away right now. Whoever has turned until it stands in one already may go on, or it would never get out. */
    public boolean runsIntoWall(double distance) {
        Vec3 here = dinosaur.position();
        Vec3 ahead = dinosaur.forward();
        return dinosaur.onGround() && !dinosaur.isInWater() && !isFree(here.add(ahead.scale(distance + MARGIN)), ahead, body.bentReach) && isFree(here, ahead, body.bentReach);
    }

    /** Whether the wall it walks towards is right in front of its head, and it has almost arrived anyway. */
    public boolean isDoneAtWall(Path path) {
        if (dinosaur.species().isTiny()) {
            return false;
        }
        Vec3 here = dinosaur.position();
        Vec3 ahead = dinosaur.forward();
        Vec3 next = path.getNextEntityPos(dinosaur).subtract(here).multiply(1.0, 0.0, 1.0).normalize();
        double reach = body.reach * BLOCKS_PER_PIXEL * dinosaur.getScale();
        return path.getTarget().closerToCenterThan(here, reach * NEARLY) && next.dot(ahead) > ON_COURSE && !isFree(here.add(ahead.scale(MARGIN)), ahead, body.reach);
    }

    /** Whether it can turn its body that far while it stands, without putting its head into a wall. */
    boolean mayTurnTo(float yaw) {
        if (dinosaur.species().isTiny()) {
            return true;
        }
        Vec3 here = dinosaur.position();
        return isFree(here, Vec3.directionFromRotation(0.0F, yaw + Math.signum(Mth.wrapDegrees(yaw - dinosaur.yBodyRot)) * TURN_MARGIN), body.reach) || !isFree(here, dinosaur.forward(), body.reach);
    }

    /** Where it has to stop on its way to this place to have room for its head, or null if that is right here. */
    public @Nullable Vec3 stopBefore(Vec3 place) {
        if (dinosaur.species().isTiny()) {
            return place;
        }
        Vec3 way = place.subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        double length = way.length();
        Vec3 ahead = way.normalize();
        for (double back = 0.0; back < length - 1.0; back++) {
            Vec3 stop = place.subtract(ahead.scale(back));
            if (isFree(stop, ahead, body.reach)) {
                return stop;
            }
        }
        return null;
    }

    /**
     * Whether nothing is in the way from its middle up to {@code reach} pixels ahead, as wide as it is when it walks. Trunks do not count, or it
     * would hardly get anywhere in a forest.
     */
    private boolean isFree(Vec3 place, Vec3 ahead, float reach) {
        double scale = dinosaur.getScale() * BLOCKS_PER_PIXEL;
        double half = dinosaur.getBbWidth() / 2.0 * CORE;
        for (double away = reach * scale - half; away > half; away -= half * 2.0) {
            Vec3 middle = place.add(ahead.scale(away));
            if (depth(new AABB(middle.x - half, place.y + body.low * scale, middle.z - half, middle.x + half, place.y + body.high * scale, middle.z + half), place.y, false) > 0.0) {
                known.clear();
                return false;
            }
        }
        known.clear();
        return true;
    }

    /**
     * How much of a box is in walls, in cubic blocks.
     *
     * @param feet whatever it can step on does not count
     * @param trunks whether those of trees do
     */
    private double depth(AABB box, double feet, boolean trunks) {
        double step = feet + dinosaur.getAttributeValue(Attributes.STEP_HEIGHT);
        double depth = 0.0;
        for (BlockPos pos : BlockPos.betweenClosed(Mth.floor(box.minX), Mth.floor(Math.max(box.minY, feet)), Mth.floor(box.minZ), Mth.floor(box.maxX), Mth.floor(box.maxY), Mth.floor(box.maxZ))) {
            // Something low only counts if it goes on above that.
            if (isWall(pos) && (trunks || !dinosaur.level().getBlockState(pos).is(BlockTags.OVERWORLD_NATURAL_LOGS)) && (pos.getY() + 1 > step || isWall(pos.atY(Mth.floor(step))))) {
                for (AABB shape : dinosaur.level().getBlockState(pos).getCollisionShape(dinosaur.level(), pos).toAabbs()) {
                    AABB block = shape.move(pos);
                    if (block.intersects(box)) {
                        AABB shared = block.intersect(box);
                        depth += shared.getXsize() * shared.getYsize() * shared.getZsize();
                    }
                }
            }
        }
        return depth;
    }

    /** Whether there is a wall between the middle of its body and this place, at the height of the latter. */
    private boolean isBehindWall(double x, double y, double z) {
        double awayX = x - dinosaur.getX();
        double awayZ = z - dinosaur.getZ();
        int steps = Mth.ceil(Mth.length(awayX, awayZ) / LOOK_STEP);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int i = 1; i <= steps; i++) {
            if (isWall(pos.set(dinosaur.getX() + awayX * i / steps, y, dinosaur.getZ() + awayZ * i / steps)) && y > dinosaur.getY() + 1.0) {
                return true;
            }
        }
        return false;
    }

    private boolean isWall(BlockPos pos) {
        long key = pos.asLong();
        if (!known.containsKey(key)) {
            known.put(key, findWall(pos));
        }
        return known.get(key);
    }

    private boolean findWall(BlockPos pos) {
        if (!dinosaur.level().hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            return false;
        }
        BlockState state = dinosaur.level().getBlockState(pos);
        return !state.isAir() && !state.is(BlockTags.LEAVES) && !dinosaur.trees().clears(dinosaur.level(), pos, state) && !state.getCollisionShape(dinosaur.level(), pos).isEmpty();
    }

    /** What is the same for a whole species. */
    private static final class Body {
        private final Bends neck;
        private final Bends tail;
        /** How far it reaches ahead of its center, with the neck straight and bent. In pixels, like the rest. */
        private float reach;
        private float bentReach;
        /** The heights between which it does. */
        private float low = Float.POSITIVE_INFINITY;
        private float high;

        private Body(DinosaurSpecies species, int[] neckBones) {
            Skeleton skeleton = species.skeleton();
            int[] tailBones = IntStream.iterate(1, i -> skeleton.has("tail_" + i), i -> i + 1).map(i -> skeleton.index("tail_" + i)).toArray();
            neck = new Bends(skeleton, species.hitboxes(), neckBones, NECK_BEND, 0.0F);
            tail = new Bends(skeleton, species.hitboxes(), tailBones, TAIL_BEND, TAIL_TAPER);
            Matrix4f[] frames = skeleton.createFrames();
            skeleton.apply(new Pose(skeleton), frames);
            for (HitboxRig.Box box : species.hitboxes().boxes()) {
                if (box.region() == HitRegion.BODY || box.region() == HitRegion.HEAD) {
                    Vector3f center = frames[box.bone()].transformPosition(box.center(), new Vector3f());
                    float size = box.standing().width() / 2.0F * CORE;
                    if (-center.z + size > 0.0F) {
                        reach = Math.max(reach, -center.z + size);
                        low = Math.min(low, center.y - box.standing().height() / 2.0F * CORE);
                        high = Math.max(high, center.y + box.standing().height() / 2.0F * CORE);
                    }
                }
            }
            bentReach = Math.min(reach, Math.min(reach(neck, RIDDEN_BEND), reach(neck, -RIDDEN_BEND)));
        }

        private static float reach(Bends neck, float bend) {
            float reach = 0.0F;
            for (Bends.Place place : neck.places(neck.closest(bend))) {
                reach = Math.max(reach, -place.center().z + place.width() / 2.0F * CORE);
            }
            return reach;
        }
    }

    /** The neck or the tail. */
    private final class Part {
        private final Bends bends;
        private float wanted;
        private float bend;
        private float bendO;

        private Part(Bends bends) {
            this.bends = bends;
        }

        /** @param look how far it is turned already, in radians */
        private void tick(boolean active, boolean looks, float look) {
            if (!active) {
                wanted = 0.0F;
            } else if (looks && bends.count() > 1) {
                wanted = findRoom(look);
            }
            bendO = bend;
            bend = Math.abs(wanted - bend) < 0.005F ? wanted : Mth.lerp(SPEED, bend, wanted);
        }

        private void apply(Pose pose, float partialTick) {
            if (bend != 0.0F || bendO != 0.0F) {
                bends.apply(pose, Mth.lerp(partialTick, bendO, bend));
            }
        }

        /** Stays where it is while there is room, and otherwise takes the free way that is closest. In a corner it takes the one where it is in the wall least. */
        private float findRoom(float look) {
            int straight = bends.closest(look);
            if (depth(straight, wanted == 0.0F ? 0.0 : SPARE) == 0.0) {
                return 0.0F;
            }
            int now = bends.closest(look + wanted);
            int best = now;
            double least = depth(now, 0.0);
            for (int away = 1; away < bends.count() && least > 0.0; away++) {
                for (int side = -1; side <= 1; side += 2) {
                    int way = now + side * away;
                    if (way >= 0 && way < bends.count()) {
                        double depth = depth(way, 0.0);
                        if (depth < least * BETTER) {
                            least = depth;
                            best = way;
                        }
                    }
                }
            }
            return best == straight ? 0.0F : bends.angle(best) - look;
        }

        /** How much of it is in walls or behind them, in cubic blocks. Otherwise the shortest way would be right through a thin one. */
        private double depth(int way, double spare) {
            float scale = dinosaur.getScale() * BLOCKS_PER_PIXEL;
            float facing = Mth.PI - dinosaur.yBodyRot * Mth.DEG_TO_RAD;
            Vector3f center = new Vector3f();
            double depth = 0.0;
            for (Bends.Place place : bends.places(way)) {
                place.center().mul(scale, center).rotateY(facing);
                double half = place.width() * scale / 2.0 * CORE + spare;
                double height = place.height() * scale / 2.0 * CORE;
                double x = dinosaur.getX() + center.x;
                double y = dinosaur.getY() + center.y;
                double z = dinosaur.getZ() + center.z;
                AABB box = new AABB(x - half, y - height, z - half, x + half, y + height, z + half);
                double size = box.getXsize() * box.getYsize() * box.getZsize();
                depth += isBehindWall(x, y, z) ? size : Elbowroom.this.depth(box, dinosaur.getY(), true);
            }
            return depth;
        }
    }
}
