package net.axelwf.dinomod.entity.hitbox;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.Skeleton;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/**
 * Hitboxes sized from the model: each listed bone gets boxes around its cubes, which then follow the bone.
 * Boxes cannot rotate, so they have one size for standing, one for lying down, and one for flying or diving.
 */
public final class HitboxRig {
    private static final int MAX_BOXES_PER_BONE = 3;
    /** Wing skin has no thickness of its own, in pixels. */
    private static final float SKIN_THICKNESS = 4.0F;

    private final List<Box> boxes = new ArrayList<>();
    private float radius;

    /** @param free the pose with spread wings or folded legs, or null if it neither flies nor dives */
    public HitboxRig(Skeleton skeleton, Pose lying, @Nullable Pose free, Map<String, HitRegion> regions) {
        Matrix4f[] standingFrames = frames(skeleton, new Pose(skeleton));
        Matrix4f[] lyingFrames = frames(skeleton, lying);
        Matrix4f[] freeFrames = free == null ? null : frames(skeleton, free);
        regions.forEach((name, region) -> {
            int bone = skeleton.index(name);
            int skin = freeFrames == null || region != HitRegion.WING ? -1 : skinOf(skeleton, bone);
            Spread spread = skin < 0 ? null : spread(skeleton.bones().get(skin), skin, freeFrames[skin]);
            addBoxes(skeleton.bones().get(bone), bone, standingFrames[bone], lyingFrames[bone], freeFrames == null ? null : freeFrames[bone], spread, region);
        });
    }

    private static Matrix4f[] frames(Skeleton skeleton, Pose pose) {
        Matrix4f[] frames = skeleton.createFrames();
        skeleton.apply(pose, frames);
        return frames;
    }

    /** The bone with the skin that this one spreads. */
    private static int skinOf(Skeleton skeleton, int bone) {
        List<Skeleton.Bone> bones = skeleton.bones();
        for (int i = bone + 1; i < bones.size(); i++) {
            if (bones.get(i).parent() == bone && !bones.get(i).cubes().isEmpty() && bones.get(i).cubes().stream().allMatch(Skeleton.Cube::isFlat)) {
                return i;
            }
        }
        return -1;
    }

    private static Spread spread(Skeleton.Bone skin, int index, Matrix4f flying) {
        Skeleton.Cube sheet = skin.cubes().getFirst();
        Vector3f size = new Vector3f(sheet.size()).max(new Vector3f(0.0F, SKIN_THICKNESS, 0.0F));
        return new Spread(index, new Vector3f(sheet.size()).mul(0.5F).add(sheet.from()), Size.around(size.x, size.y, size.z, flying));
    }

    public List<Box> boxes() {
        return boxes;
    }

    /** From the center to the farther end of the standing body, in pixels. */
    public float radius() {
        return radius;
    }

    /** Splits long bones into near-square boxes, so they keep their fit when the dinosaur turns. */
    private void addBoxes(Skeleton.Bone bone, int index, Matrix4f standing, Matrix4f lying, @Nullable Matrix4f free, @Nullable Spread skin, HitRegion region) {
        Vector3f min = new Vector3f(Float.POSITIVE_INFINITY);
        Vector3f max = new Vector3f(Float.NEGATIVE_INFINITY);
        for (Skeleton.Cube cube : bone.cubes()) {
            if (!cube.isFlat()) {
                min.min(cube.from());
                max.max(new Vector3f(cube.from()).add(cube.size()));
            }
        }
        if (min.x > max.x) {
            throw new IllegalStateException("No box fits around " + bone.name() + ", because it only has flat cubes or none");
        }
        Vector3f size = new Vector3f(max).sub(min);
        int count = Mth.clamp(Math.round(size.z / size.x), 1, MAX_BOXES_PER_BONE);
        float length = size.z / count;
        Size standingSize = Size.around(size.x, size.y, length, standing);
        Size lyingSize = Size.around(size.x, size.y, length, lying);
        for (int i = 0; i < count; i++) {
            Vector3f center = new Vector3f((min.x + max.x) / 2.0F, (min.y + max.y) / 2.0F, min.z + length * (i + 0.5F));
            Spread spread = skin != null ? skin : new Spread(index, center, free == null ? standingSize : Size.around(size.x, size.y, length, free));
            boxes.add(new Box(index, center, standingSize, lyingSize, spread, region));
            Vector3f place = standing.transformPosition(center, new Vector3f());
            radius = Math.max(radius, (float) Mth.length(place.x, place.z) + standingSize.width() / 2.0F);
        }
    }

    /** @param center position in the unposed model, in pixels like the sizes */
    public record Box(int bone, Vector3f center, Size standing, Size lying, Spread free, HitRegion region) {
    }

    /** A box in the air or under water. For a wing it covers the skin instead of the bone. */
    public record Spread(int bone, Vector3f center, Size size) {
    }

    public record Size(float width, float height) {
        /** Fits an upright box around a tilted one. */
        private static Size around(float x, float y, float z, Matrix4f tilt) {
            Vector3f extent = tilt.transformDirection(new Vector3f(x, 0.0F, 0.0F)).absolute()
                .add(tilt.transformDirection(new Vector3f(0.0F, y, 0.0F)).absolute())
                .add(tilt.transformDirection(new Vector3f(0.0F, 0.0F, z)).absolute());
            return new Size((extent.x + extent.z) / 2.0F, extent.y);
        }
    }
}
