package net.axelwf.dinomod.animation;

import java.util.Arrays;

/**
 * How far each bone is moved from the model's resting shape.
 * Rotations are radians and positions pixels, with the signs animation files use.
 */
public final class Pose {
    final float[] rotations;
    final float[] positions;

    public Pose(Skeleton skeleton) {
        rotations = new float[skeleton.bones().size() * 3];
        positions = new float[rotations.length];
    }

    public void clear() {
        Arrays.fill(rotations, 0.0F);
        Arrays.fill(positions, 0.0F);
    }

    public void rotate(int bone, float x, float y, float z) {
        rotations[bone * 3] += x;
        rotations[bone * 3 + 1] += y;
        rotations[bone * 3 + 2] += z;
    }

    public void raise(int bone, float pixels) {
        positions[bone * 3 + 1] += pixels;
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
