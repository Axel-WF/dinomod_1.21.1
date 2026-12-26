package net.axelwf.dinomod.animation;

import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The box around a model in some pose. */
public record Bounds(Vector3f min, Vector3f max) {
    /** @param frames of the pose, see {@link Skeleton#apply} */
    public static Bounds of(Skeleton skeleton, Matrix4f[] frames, Matrix4f place) {
        Bounds bounds = new Bounds(new Vector3f(Float.POSITIVE_INFINITY), new Vector3f(Float.NEGATIVE_INFINITY));
        skeleton.corners(frames, place, bounds::add);
        return bounds;
    }

    /** Makes room for one more point. */
    public void add(Vector3f point) {
        min.min(point);
        max.max(point);
    }
}
