package net.axelwf.dinomod.animation;

import java.util.ArrayList;
import java.util.List;
import net.axelwf.dinomod.entity.hitbox.HitboxRig;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Where the hit boxes of a neck or a tail are for every way to bend it to the side, in the resting pose. In pixels of the model, which faces -z. */
public final class Bends {
    private static final int STEP = 15;

    private final int[] chain;
    /** Which part of the bend each bone does. */
    private final float[] shares;
    private final int most;
    private final List<List<Place>> places = new ArrayList<>();

    /**
     * @param chain the bones that bend, from the body on
     * @param most how far, in degrees
     * @param taper how much less the last one bends than the first, from 0 to 1
     */
    public Bends(Skeleton skeleton, HitboxRig rig, int[] chain, int most, float taper) {
        this.chain = chain;
        this.shares = new float[chain.length];
        for (int i = 0; i < chain.length; i++) {
            shares[i] = (1.0F - taper * i / chain.length) / (chain.length - taper * (chain.length - 1) / 2.0F);
        }
        this.most = chain.length == 0 ? 0 : most / STEP * STEP;
        List<HitboxRig.Box> boxes = chain.length == 0 ? List.of() : rig.boxes().stream().filter(box -> hangsOn(skeleton, box.bone(), chain[0])).toList();
        Matrix4f[] frames = skeleton.createFrames();
        for (int degrees = -this.most; degrees <= this.most; degrees += STEP) {
            Pose pose = new Pose(skeleton);
            apply(pose, degrees * Mth.DEG_TO_RAD);
            skeleton.apply(pose, frames);
            places.add(boxes.stream().map(box -> new Place(frames[box.bone()].transformPosition(box.center(), new Vector3f()), box.standing().width(), box.standing().height())).toList());
        }
    }

    private static boolean hangsOn(Skeleton skeleton, int bone, int first) {
        for (int i = bone; i >= 0; i = skeleton.bones().get(i).parent()) {
            if (i == first) {
                return true;
            }
        }
        return false;
    }

    /** Spreads this over all of its bones, in radians. */
    public void apply(Pose pose, float bend) {
        for (int i = 0; i < chain.length; i++) {
            pose.rotate(chain[i], 0.0F, bend * shares[i], 0.0F);
        }
    }

    /** How many ways there are, from one side to the other. */
    public int count() {
        return places.size();
    }

    public float angle(int way) {
        return (way * STEP - most) * Mth.DEG_TO_RAD;
    }

    /** The one that comes closest to this angle, in radians. */
    public int closest(float angle) {
        return Mth.clamp(Math.round((angle * Mth.RAD_TO_DEG + most) / STEP), 0, places.size() - 1);
    }

    public List<Place> places(int way) {
        return places.get(way);
    }

    /** The middle of a box, how wide it is in both directions, and how high. */
    public record Place(Vector3f center, float width, float height) {
    }
}
