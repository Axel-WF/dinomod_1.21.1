package net.axelwf.dinomod.animation;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector2f;
import org.joml.Vector3f;

/** Bends the legs, two or four of them, so each foot rests on the ground under it. Only for looks, so only clients run it. */
public final class FootPlanter {
    private static final float SPEED = 0.25F;
    private static final float PIXELS = 16.0F;
    /**
     * Joint limits, close to those of Hutchinson et al. 2005 for Tyrannosaurus: how far a knee may close, and how far
     * forward of straight down a thigh may swing. Past them the foot sinks into the ground instead.
     */
    private static final float MIN_KNEE_ANGLE = 75.0F * Mth.DEG_TO_RAD;
    private static final float MAX_THIGH_ANGLE = 65.0F * Mth.DEG_TO_RAD;
    /** Fingers this close above the toes stand on the ground, in pixels. */
    private static final float ON_THE_GROUND = 8.0F;
    /** Looks this much further than a foot reaches, in blocks. A ray that ends exactly on a block misses it. */
    private static final double MARGIN = 0.01;

    private final Skeleton skeleton;
    private final List<Leg> legs = new ArrayList<>();
    private final int body;
    private final Matrix4f[] frames;
    private final float reach;

    /** @param reach how far a foot can reach up or down from the dinosaur's own height, in blocks at scale 1 */
    public FootPlanter(Skeleton skeleton, float reach) {
        this.reach = reach;
        this.skeleton = skeleton;
        this.body = skeleton.index("body");
        this.frames = skeleton.createFrames();
        for (String side : List.of("left_", "right_")) {
            Leg hind = new Leg(side + "thigh", side + "shin", side + "metatarsus", side + "foot", side + "toe_middle", true);
            legs.add(hind);
            if (skeleton.has(side + "finger_middle")) {
                Leg front = new Leg(side + "arm", side + "forearm", side + "hand", side + "hand", side + "finger_middle", false);
                if (front.restingToeHeight < hind.restingToeHeight + ON_THE_GROUND) {
                    legs.add(front);
                }
            }
        }
    }

    /**
     * Looks for ground under the feet of the pose in {@code posed}, unless it does not stand on them.
     *
     * @param legSize how long its legs are compared to those of an adult at the same scale
     */
    public void tick(LivingEntity entity, boolean standing, Matrix4f[] posed, float facing, float legSize) {
        float size = entity.getScale() * legSize;
        for (Leg leg : legs) {
            float target = 0.0F;
            if (standing) {
                Vector3f foot = posed[leg.foot].transformPosition(leg.pivot(leg.foot), new Vector3f()).mul(entity.getScale() / PIXELS);
                float heel = ground(entity, foot.x, foot.z, facing, reach * size);
                float toes = ground(entity, foot.x, foot.z - size, facing, reach * size);
                float highest = Float.isNaN(heel) ? toes : Float.isNaN(toes) ? heel : Math.max(heel, toes);
                target = Float.isNaN(highest) ? 0.0F : highest;
            }
            leg.liftO = leg.lift;
            leg.lift += Mth.clamp(target - leg.lift, -SPEED, SPEED);
        }
    }

    /** Height of the ground at a point beside the entity, or NaN when there is none within reach. */
    private static float ground(LivingEntity entity, float x, float z, float facing, double reach) {
        Vector3f offset = new Vector3f(x, 0.0F, z).rotateY(facing);
        Vec3 point = entity.position().add(offset.x, 0.0, offset.z);
        BlockHitResult hit = entity.level().clip(new ClipContext(point.add(0.0, reach + MARGIN, 0.0), point.add(0.0, -reach - MARGIN, 0.0),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, entity));
        return hit.getType() == HitResult.Type.MISS || hit.isInside() ? Float.NaN : (float) (hit.getLocation().y - entity.getY());
    }

    /** Lowers the hips to the lowest foot, then folds the legs of the higher ones. */
    public void apply(Pose pose, float scale, float partialTick) {
        float drop = 0.0F;
        boolean level = true;
        for (Leg leg : legs) {
            leg.pixels = Mth.lerp(partialTick, leg.liftO, leg.lift) * PIXELS / scale;
            drop = Math.min(drop, leg.pixels);
            level &= leg.pixels == 0.0F;
        }
        if (level) {
            return;
        }
        pose.raise(body, drop);
        skeleton.apply(pose, frames);
        for (Leg leg : legs) {
            // A foot in mid-step only has to clear the ground, not rise with it.
            leg.fold(pose, leg.pixels - drop - Math.max(leg.toeHeight() - drop, 0.0F));
        }
    }

    private final class Leg {
        private final int thigh;
        private final int shin;
        private final int ankle;
        private final int foot;
        private final int toe;
        /** Elbows point backwards. */
        private final boolean kneeInFront;
        private final float restingToeHeight;
        private float lift;
        private float liftO;
        private float pixels;

        private Leg(String thigh, String shin, String ankle, String foot, String toe, boolean kneeInFront) {
            this.thigh = skeleton.index(thigh);
            this.shin = skeleton.index(shin);
            this.ankle = skeleton.index(ankle);
            this.foot = skeleton.index(foot);
            this.toe = skeleton.index(toe);
            this.kneeInFront = kneeInFront;
            skeleton.apply(new Pose(skeleton), frames);
            restingToeHeight = joint(this.toe).y;
        }

        private Vector3f pivot(int bone) {
            return skeleton.bones().get(bone).pivot();
        }

        /** Joint position in the leg's plane: x is forward-back, y is up. */
        private Vector2f joint(int bone) {
            Vector3f point = frames[bone].transformPosition(pivot(bone), new Vector3f());
            return new Vector2f(point.z, point.y);
        }

        /** How far the animation holds the toes off the ground, in pixels. */
        private float toeHeight() {
            return joint(toe).y - restingToeHeight;
        }

        /** Raises the ankle, keeping the foot's angle and the knee on its side. */
        private void fold(Pose pose, float raise) {
            if (raise <= 0.0F) {
                return;
            }
            Vector2f hip = joint(thigh);
            Vector2f upper = joint(shin).sub(hip);
            Vector2f lower = joint(ankle).sub(hip).sub(upper);
            Vector2f reach = new Vector2f(upper).add(lower).add(0.0F, raise);
            float upperLength = upper.length();
            float lowerLength = lower.length();
            float tightest = (float) Math.sqrt(upperLength * upperLength + lowerLength * lowerLength
                - 2.0F * upperLength * lowerLength * Mth.cos(MIN_KNEE_ANGLE));
            // An animation may fold the leg further on its own, but this never adds to that.
            float shortest = Math.min(tightest, new Vector2f(upper).add(lower).length());
            float distance = Mth.clamp(reach.length(), shortest, upperLength + lowerLength);
            float bend = (float) Math.acos(Mth.clamp(
                (upperLength * upperLength + distance * distance - lowerLength * lowerLength) / (2.0F * upperLength * distance), -1.0F, 1.0F));
            // Forward is -z: past straight down, going from up through +z.
            float upperAngle = angle(reach) + (kneeInFront ? bend : -bend);
            float forward = turn(Mth.PI, upperAngle);
            float limit = Math.max(MAX_THIGH_ANGLE, turn(Mth.PI, angle(upper)));
            if (forward > limit) {
                upperAngle = Mth.PI + limit;
            }
            Vector2f knee = new Vector2f((float) Math.sin(upperAngle), (float) Math.cos(upperAngle)).mul(upperLength);
            float upperTurn = turn(angle(upper), upperAngle);
            float lowerTurn = turn(angle(lower), angle(reach.normalize(distance).sub(knee)));
            pose.rotate(thigh, -upperTurn, 0.0F, 0.0F);
            pose.rotate(shin, upperTurn - lowerTurn, 0.0F, 0.0F);
            pose.rotate(ankle, lowerTurn, 0.0F, 0.0F);
        }

        private static float turn(float from, float to) {
            return Mth.wrapDegrees((to - from) * Mth.RAD_TO_DEG) * Mth.DEG_TO_RAD;
        }

        /** Angle around the x axis, from up towards +z. */
        private static float angle(Vector2f vector) {
            return (float) Math.atan2(vector.x, vector.y);
        }
    }
}
