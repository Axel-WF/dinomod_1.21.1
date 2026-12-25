package net.axelwf.dinomod.animation;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Where the mouth of a long neck gets to in one moment of an animation, for every way to bend the neck down on top of it. */
public final class NeckReach {
    private static final float STEP = 5.0F;
    private static final float PIXELS = 16.0F;

    private final List<Place> places = new ArrayList<>();

    /**
     * @param time of the animation, in seconds
     * @param neck the bones that bend
     * @param mouth from the joint of the last of them, in pixels of the resting model
     * @param most how far down it bends, in degrees
     */
    public NeckReach(Skeleton skeleton, Animation animation, float time, List<String> neck, Vector3f mouth, float most) {
        Matrix4f[] frames = skeleton.createFrames();
        int[] bones = neck.stream().mapToInt(skeleton::index).toArray();
        int head = bones[bones.length - 1];
        for (float bend = 0.0F; bend <= most; bend += STEP) {
            Pose pose = new Pose(skeleton);
            animation.replace(pose, time, 1.0F);
            bend(pose, bones, bend);
            skeleton.apply(pose, frames);
            Vector3f place = frames[head].transformPosition(skeleton.bones().get(head).pivot().add(mouth, new Vector3f())).div(PIXELS);
            places.add(new Place(bend, place.y, -place.z, place.x));
        }
    }

    /** Spreads this many degrees over the neck. */
    public static void bend(Pose pose, int[] bones, float degrees) {
        for (int bone : bones) {
            pose.rotate(bone, degrees * Mth.DEG_TO_RAD / bones.length, 0.0F, 0.0F);
        }
    }

    /** The one whose mouth comes closest to this height. */
    public Place at(float height) {
        Place best = places.getFirst();
        for (Place place : places) {
            if (Math.abs(place.height - height) < Math.abs(best.height - height)) {
                best = place;
            }
        }
        return best;
    }

    public float highest() {
        return places.getFirst().height;
    }

    public float lowest() {
        return places.getLast().height;
    }

    /**
     * In blocks at scale 1.
     *
     * @param bend degrees
     * @param height above its feet
     * @param ahead of its center
     * @param side to its right
     */
    public record Place(float bend, float height, float ahead, float side) {
    }
}
