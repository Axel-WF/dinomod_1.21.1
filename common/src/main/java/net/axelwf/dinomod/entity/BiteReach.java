package net.axelwf.dinomod.entity;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.animation.Animation;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.entity.hitbox.HitboxRig;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Where an attack comes down, measured from its animation, so that nobody has to guess it. Jaws swing down in an arc: they pass the chest of a giant
 * all the way, but only get to the ground at the end of it. So somebody small has to be right there, and not just somewhere in front.
 */
final class BiteReach {
    private static final float TICKS_PER_SECOND = 20.0F;
    private static final float BLOCKS_PER_PIXEL = 1.0F / 16.0F;
    /** What turns around is measured this many times per tick, or somebody small would slip through in between. */
    private static final int TURNING_STEPS = 5;
    /** Ticks somebody might have been going another way when it bites. */
    private static final float STRAYING_TICKS = 3.0F;
    /** It measures again when it looks this much further up or down, in degrees. */
    private static final float PITCH_STEP = 10.0F;

    private final DinosaurEntity dinosaur;
    private final Map<Look, List<Place>> known = new HashMap<>();

    BiteReach(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Has to run when the size of its bones has changed. */
    void forget() {
        known.clear();
    }

    /** Whether the jaws close around all of it. Then they have to meet its middle, and not just the tip of its tail. */
    boolean swallows(LivingEntity target) {
        return target.getBbWidth() / 2.0F <= dinosaur.physique().biteMargin() * dinosaur.getScale();
    }

    /**
     * What is left of {@code wanted} for a target of this size at this height, or all that there is if they do not overlap. For small ones that is
     * where their middle has to be, and for all others their closest point.
     *
     * @return null if the attack does not get to that height at all
     */
    @Nullable HuntGoal.Reach narrow(DinosaurAction attack, LivingEntity target, HuntGoal.Reach wanted) {
        List<Place> places = places(attack);
        boolean small = swallows(target);
        HuntGoal.Reach there = reach(places, target.getBoundingBox(), 0.0F);
        if (there == null && small && target instanceof DinosaurEntity prey) {
            there = reachOfParts(places, prey);
        }
        if (there == null) {
            return null;
        }
        float margin = dinosaur.physique().biteMargin();
        float nearest = there.min() + (small ? margin / 2.0F : margin - target.getBbWidth() / 2.0F / dinosaur.getScale());
        float farthest = there.max() - (small ? margin / 2.0F : margin);
        if (nearest <= wanted.min() && farthest >= wanted.max()) {
            return wanted;
        }
        return nearest < wanted.max() && farthest > wanted.min() ? new HuntGoal.Reach(Math.max(nearest, wanted.min()), Math.min(farthest, wanted.max())) : new HuntGoal.Reach(nearest, farthest);
    }

    /** From the nearest to the farthest place where the attack is as high as this box. */
    private @Nullable HuntGoal.Reach reach(List<Place> places, AABB box, float ahead) {
        double bottom = (box.minY - dinosaur.getY()) / dinosaur.getScale();
        double top = (box.maxY - dinosaur.getY()) / dinosaur.getScale();
        float nearest = Float.POSITIVE_INFINITY;
        float farthest = Float.NEGATIVE_INFINITY;
        for (Place place : places) {
            if (place.bottom <= top && place.top >= bottom) {
                nearest = Math.min(nearest, place.ahead - place.half - ahead);
                farthest = Math.max(farthest, place.ahead + place.half - ahead);
            }
        }
        return nearest > farthest ? null : new HuntGoal.Reach(nearest, farthest);
    }

    /** The same for the middle of somebody small who stands so low that only its head or its tail is high enough. */
    private @Nullable HuntGoal.Reach reachOfParts(List<Place> places, DinosaurEntity prey) {
        Vec3 way = prey.position().subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).normalize();
        HuntGoal.Reach best = null;
        for (DinosaurPart part : prey.parts()) {
            HuntGoal.Reach reach = reach(places, part.getBoundingBox(), (float) part.position().subtract(prey.position()).dot(way) / dinosaur.getScale());
            if (reach != null && (best == null || reach.max() - reach.min() > best.max() - best.min())) {
                best = reach;
            }
        }
        return best;
    }

    /**
     * Whether an attack that starts now would hit somebody who goes on like this. It turns towards him for as long as it can still aim.
     *
     * @param velocity blocks per tick
     * @param aiming ticks it can aim, or 0 if it does not
     */
    boolean willHit(DinosaurAction attack, LivingEntity target, Vec3 velocity, int aiming) {
        Vec3 aim = target.position().add(velocity.scale(aiming)).subtract(dinosaur.position());
        float wanted = (float) (Mth.atan2(aim.z, aim.x) * Mth.RAD_TO_DEG) - 90.0F;
        float yaw = aiming == 0 ? dinosaur.yBodyRot : Mth.approachDegrees(dinosaur.yBodyRot, wanted, dinosaur.physique().agility().turnSpeed() * aiming);
        // Up to half of what hurts beside the jaws is left for whoever does not go on exactly like this. One who stands still has to count exactly
        // where narrow() says so, or it would wait for him forever.
        float spare = Math.min(dinosaur.physique().biteMargin() / 2.0F, (float) velocity.length() * STRAYING_TICKS);
        for (Place place : places(attack)) {
            if (place.box(dinosaur, yaw + place.turn, spare).intersects(target.getBoundingBox().move(velocity.scale(place.tick)))) {
                return true;
            }
        }
        return false;
    }

    /** Whether something of it has met this one since the last tick. {@code start} is where its body faced when the attack began. */
    boolean meets(DinosaurAction attack, LivingEntity target, int tick, float start) {
        for (Place place : places(attack)) {
            if (place.tick > tick - 1 && place.tick <= tick) {
                AABB box = place.box(dinosaur, start + place.turn, 0.0F);
                if (target instanceof DinosaurEntity other ? other.touches(box) : box.intersects(target.getBoundingBox())) {
                    return true;
                }
            }
        }
        return false;
    }

    /** To which side an attack turns its body while it hurts. */
    boolean turnsRight(DinosaurAction attack) {
        List<Place> places = places(attack);
        return places.getLast().turn > places.getFirst().turn;
    }

    /** From its middle to the farthest place where it hurts, in blocks. */
    double farthest(DinosaurAction attack) {
        double farthest = 0.0;
        for (Place place : places(attack)) {
            farthest = Math.max(farthest, Mth.length(place.side, place.ahead) + place.half);
        }
        return farthest * dinosaur.getScale();
    }

    private List<Place> places(DinosaurAction attack) {
        return known.computeIfAbsent(new Look(attack, attack.isWhip() ? 0 : Math.round(dinosaur.getXRot() / PITCH_STEP)), this::measure);
    }

    /** Every place where something of it hurts during the attack. */
    private List<Place> measure(Look look) {
        DinosaurSpecies species = dinosaur.species();
        Animation animation = species.animations().get(look.attack.animation());
        Skeleton skeleton = species.skeleton();
        Pose pose = new Pose(skeleton);
        Matrix4f[] frames = skeleton.createFrames();
        Vector3f center = new Vector3f();
        float margin = dinosaur.physique().biteMargin();
        List<Place> places = new ArrayList<>();
        int steps = animation.turns() ? TURNING_STEPS : 1;
        for (int step = (look.attack.firstBiteTick() - 1) * steps + 1; step <= look.attack.lastBiteTick() * steps; step++) {
            float tick = (float) step / steps;
            dinosaur.poseForAttack(pose, look.attack, tick, look.pitch * PITCH_STEP);
            skeleton.apply(pose, frames);
            float lunge = look.attack.isRooted() ? animation.forwardMotion(tick / TICKS_PER_SECOND) * BLOCKS_PER_PIXEL : 0.0F;
            for (int i = 0; i < species.hitboxes().boxes().size(); i++) {
                HitboxRig.Box box = species.hitboxes().boxes().get(i);
                DinosaurPart part = dinosaur.allParts().get(i);
                float size = dinosaur.boneSize(box.bone()) * BLOCKS_PER_PIXEL / 2.0F;
                if (size > 0.0F && dinosaur.strikesWith(look.attack, part)) {
                    frames[box.bone()].transformPosition(box.center(), center).mul(BLOCKS_PER_PIXEL);
                    float width = box.standing().width() * size + margin;
                    float height = box.standing().height() * size + margin;
                    places.add(new Place(tick, animation.turn(tick / TICKS_PER_SECOND), center.x, lunge - center.z, width, center.y - height, center.y + height));
                }
            }
        }
        return places;
    }

    /** @param pitch in steps, positive when it looks down */
    private record Look(DinosaurAction attack, int pitch) {
    }

    /**
     * A box around something that hurts, from where the middle of its body was at the start of the attack, in blocks at scale 1.
     *
     * @param turn how far the attack has turned its body by then, in degrees to its right
     * @param side to its right
     */
    private record Place(float tick, float turn, float side, float ahead, float half, float bottom, float top) {
        /** @param spare how much smaller it is than that */
        private AABB box(DinosaurEntity dinosaur, float yaw, float spare) {
            float scale = dinosaur.getScale();
            Vec3 forward = Vec3.directionFromRotation(0.0F, yaw);
            double x = dinosaur.getX() + (forward.x * ahead - forward.z * side) * scale;
            double z = dinosaur.getZ() + (forward.z * ahead + forward.x * side) * scale;
            double width = (half - spare) * scale;
            return new AABB(x - width, dinosaur.getY() + (bottom + spare) * scale, z - width, x + width, dinosaur.getY() + (top - spare) * scale, z + width);
        }
    }
}
