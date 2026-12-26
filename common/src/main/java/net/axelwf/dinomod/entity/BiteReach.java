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
        List<Place> places = known.computeIfAbsent(new Look(attack, Math.round(dinosaur.getXRot() / PITCH_STEP)), this::measure);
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
                nearest = Math.min(nearest, place.near - ahead);
                farthest = Math.max(farthest, place.far - ahead);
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
        for (int tick = look.attack.firstBiteTick(); tick <= look.attack.lastBiteTick(); tick++) {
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
                    places.add(new Place(lunge - center.z - width, lunge - center.z + width, center.y - height, center.y + height));
                }
            }
        }
        return places;
    }

    /** @param pitch in steps, positive when it looks down */
    private record Look(DinosaurAction attack, int pitch) {
    }

    /** From where its middle was at the start of the attack, in blocks at scale 1. */
    private record Place(float near, float far, float bottom, float top) {
    }
}
