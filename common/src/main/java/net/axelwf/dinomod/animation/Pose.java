package net.axelwf.dinomod.animation;

import java.util.Arrays;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How far each bone is moved from the model's resting shape.
 * Rotations are radians and positions pixels, with the signs animation files use.
 * Sizes are factors that everything hanging on the bone shares.
 */
public final class Pose {
    final float[] rotations;
    final float[] positions;
    private final float[] sizes;

    public Pose(Skeleton skeleton) {
        rotations = new float[skeleton.bones().size() * 3];
        positions = new float[rotations.length];
        sizes = new float[skeleton.bones().size()];
        Arrays.fill(sizes, 1.0F);
    }

    /** The angles that turn a bone like this. JOML 1.10.5, which comes with the game, has a wrong sign in its version. */
    public static Vector3f angles(Quaternionf turn) {
        return new Vector3f(
            (float) Mth.atan2(2.0F * (turn.y * turn.z + turn.w * turn.x), 1.0F - 2.0F * (turn.x * turn.x + turn.y * turn.y)),
            (float) Math.asin(Mth.clamp(2.0F * (turn.w * turn.y - turn.x * turn.z), -1.0F, 1.0F)),
            (float) Mth.atan2(2.0F * (turn.x * turn.y + turn.w * turn.z), 1.0F - 2.0F * (turn.y * turn.y + turn.z * turn.z)));
    }

    public void clear() {
        Arrays.fill(rotations, 0.0F);
        Arrays.fill(positions, 0.0F);
        Arrays.fill(sizes, 1.0F);
    }

    /** Becomes the same as another one of the same skeleton. */
    public void set(Pose other) {
        System.arraycopy(other.rotations, 0, rotations, 0, rotations.length);
        System.arraycopy(other.positions, 0, positions, 0, positions.length);
        System.arraycopy(other.sizes, 0, sizes, 0, sizes.length);
    }

    /** The same pose for a model that has bones of the same names. Those that only one of them has stay as they are. */
    public Pose on(Skeleton other, Skeleton own) {
        Pose pose = new Pose(other);
        for (int i = 0; i < own.bones().size(); i++) {
            String bone = own.bones().get(i).name();
            if (other.has(bone)) {
                int to = other.index(bone);
                System.arraycopy(rotations, i * 3, pose.rotations, to * 3, 3);
                System.arraycopy(positions, i * 3, pose.positions, to * 3, 3);
                pose.sizes[to] = sizes[i];
            }
        }
        return pose;
    }

    public void rotate(int bone, float x, float y, float z) {
        rotations[bone * 3] += x;
        rotations[bone * 3 + 1] += y;
        rotations[bone * 3 + 2] += z;
    }

    /** With 0 it is gone, together with everything that hangs on it. {@link Proportions} replaces this while it grows. */
    public void resize(int bone, float size) {
        sizes[bone] = size;
    }

    public float size(int bone) {
        return sizes[bone];
    }

    public void raise(int bone, float pixels) {
        positions[bone * 3 + 1] += pixels;
    }

    public void move(int bone, float x, float y, float z) {
        positions[bone * 3] += x;
        positions[bone * 3 + 1] += y;
        positions[bone * 3 + 2] += z;
    }

    public float xRot(int bone) {
        return rotations[bone * 3];
    }

    public float yRot(int bone) {
        return rotations[bone * 3 + 1];
    }

    public float zRot(int bone) {
        return rotations[bone * 3 + 2];
    }

    public float x(int bone) {
        return positions[bone * 3];
    }

    public float y(int bone) {
        return positions[bone * 3 + 1];
    }

    public float z(int bone) {
        return positions[bone * 3 + 2];
    }
}
