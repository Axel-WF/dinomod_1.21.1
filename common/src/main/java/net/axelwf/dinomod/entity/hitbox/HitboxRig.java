package net.axelwf.dinomod.entity.hitbox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Skeleton;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Hitboxes sized from the model: each listed bone gets boxes around its cubes, which then follow the bone. */
public final class HitboxRig {
    private static final int MAX_BOXES_PER_BONE = 3;

    private final List<Box> boxes = new ArrayList<>();

    public HitboxRig(Skeleton skeleton, Map<String, HitRegion> regions) {
        Matrix4f[] rest = skeleton.createFrames();
        skeleton.apply(new Pose(skeleton), rest);
        regions.forEach((name, region) -> {
            int bone = skeleton.index(name);
            addBoxes(skeleton.bones().get(bone), bone, rest[bone], region);
        });
    }

    public List<Box> boxes() {
        return boxes;
    }

    /** Splits long bones into near-square boxes, so they keep their fit when the dinosaur turns. */
    private void addBoxes(Skeleton.Bone bone, int index, Matrix4f rest, HitRegion region) {
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
        for (Skeleton.Cube cube : bone.cubes()) {
            if (!cube.isFlat()) {
                min.min(cube.from());
                max.max(new Vector3f(cube.from()).add(cube.size()));
            }
        }
        Vector3f size = new Vector3f(max).sub(min);
        int count = Mth.clamp(Math.round(size.z / size.x), 1, MAX_BOXES_PER_BONE);
        float length = size.z / count;
        Vector3f extent = new Vector3f();
        extent.add(rest.transformDirection(new Vector3f(size.x, 0.0F, 0.0F)).absolute());
        extent.add(rest.transformDirection(new Vector3f(0.0F, size.y, 0.0F)).absolute());
        extent.add(rest.transformDirection(new Vector3f(0.0F, 0.0F, length)).absolute());
        for (int i = 0; i < count; i++) {
            Vector3f center = new Vector3f((min.x + max.x) / 2.0F, (min.y + max.y) / 2.0F, min.z + length * (i + 0.5F));
            boxes.add(new Box(index, center, (extent.x + extent.z) / 2.0F, extent.y, region));
        }
    }

    /** @param center position in the unposed model, in pixels like the size */
    public record Box(int bone, Vector3f center, float width, float height, HitRegion region) {
    }
}
