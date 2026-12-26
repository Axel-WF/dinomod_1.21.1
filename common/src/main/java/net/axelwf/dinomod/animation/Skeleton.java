package net.axelwf.dinomod.animation;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** The bones of a model, shared by rendering, hitboxes and foot placement. Pixels, y up, facing -z, like Blockbench. */
public final class Skeleton {
    private final List<Bone> bones = new ArrayList<>();
    private final Map<String, Integer> indices = new HashMap<>();

    private Skeleton() {
    }

    /** Reads a Bedrock geometry file. */
    public static Skeleton read(JsonObject file) {
        Skeleton skeleton = new Skeleton();
        JsonObject geometry = GsonHelper.convertToJsonObject(GsonHelper.getAsJsonArray(file, "minecraft:geometry").get(0), "geometry");
        for (JsonElement element : GsonHelper.getAsJsonArray(geometry, "bones")) {
            JsonObject bone = GsonHelper.convertToJsonObject(element, "bone");
            int parent = bone.has("parent") ? skeleton.index(GsonHelper.getAsString(bone, "parent")) : -1;
            List<Cube> cubes = new ArrayList<>();
            for (JsonElement cube : GsonHelper.getAsJsonArray(bone, "cubes", new JsonArray())) {
                Vector3f size = vector(cube.getAsJsonObject(), "size");
                Vector3f origin = vector(cube.getAsJsonObject(), "origin");
                cubes.add(new Cube(new Vector3f(-origin.x - size.x, origin.y, origin.z), size));
            }
            skeleton.indices.put(GsonHelper.getAsString(bone, "name"), skeleton.bones.size());
            skeleton.bones.add(new Bone(GsonHelper.getAsString(bone, "name"), parent,
                vector(bone, "pivot").mul(-1.0F, 1.0F, 1.0F),
                vector(bone, "rotation").mul(-Mth.DEG_TO_RAD, -Mth.DEG_TO_RAD, Mth.DEG_TO_RAD), cubes));
        }
        return skeleton;
    }

    private static Vector3f vector(JsonObject json, String key) {
        if (!json.has(key)) {
            return new Vector3f();
        }
        JsonArray array = GsonHelper.getAsJsonArray(json, key);
        return new Vector3f(array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat());
    }

    public List<Bone> bones() {
        return bones;
    }

    public boolean has(String bone) {
        return indices.containsKey(bone);
    }

    public int index(String bone) {
        Integer index = indices.get(bone);
        if (index == null) {
            throw new JsonSyntaxException("Model has no bone named " + bone + " (parents must come first)");
        }
        return index;
    }

    /** One reusable transform per bone. */
    public Matrix4f[] createFrames() {
        Matrix4f[] frames = new Matrix4f[bones.size()];
        for (int i = 0; i < frames.length; i++) {
            frames[i] = new Matrix4f();
        }
        return frames;
    }

    /** Fills {@code frames} with the transforms that carry points of the unposed model into the pose. */
    public void apply(Pose pose, Matrix4f[] frames) {
        for (int i = 0; i < frames.length; i++) {
            Bone bone = bones.get(i);
            Matrix4f frame = frames[i];
            if (bone.parent() < 0) {
                frame.identity();
            } else {
                frame.set(frames[bone.parent()]);
            }
            Vector3f pivot = bone.pivot();
            Vector3f rotation = bone.rotation();
            frame.translate(pivot.x - pose.x(i), pivot.y + pose.y(i), pivot.z + pose.z(i))
                .rotateZYX(rotation.z + pose.zRot(i), rotation.y - pose.yRot(i), rotation.x - pose.xRot(i));
            if (pose.size(i) != 1.0F) {
                frame.scale(pose.size(i));
            }
            frame.translate(-pivot.x, -pivot.y, -pivot.z);
        }
    }

    /** The lowest corner of the cubes of some bones, in pixels. */
    Vector3f lowestPoint(int[] some, Matrix4f[] frames) {
        Vector3f lowest = new Vector3f(0.0F, Float.POSITIVE_INFINITY, 0.0F);
        Vector3f corner = new Vector3f();
        for (int bone : some) {
            Matrix4f frame = frames[bone];
            for (Cube cube : bones.get(bone).cubes()) {
                Vector3f from = cube.from();
                Vector3f size = cube.size();
                // Each axis of the cube leads either up or down.
                frame.transformPosition(
                    frame.m01() < 0.0F ? from.x + size.x : from.x,
                    frame.m11() < 0.0F ? from.y + size.y : from.y,
                    frame.m21() < 0.0F ? from.z + size.z : from.z, corner);
                if (corner.y < lowest.y) {
                    lowest.set(corner);
                }
            }
        }
        return lowest;
    }

    /**
     * Hands over all corners of the cubes that are there, always in the same vector.
     *
     * @param frames of a pose, see {@link #apply}
     * @param place what to do with them after that
     */
    public void corners(Matrix4f[] frames, Matrix4f place, Consumer<Vector3f> use) {
        Matrix4f whole = new Matrix4f();
        Vector3f corner = new Vector3f();
        for (int i = 0; i < frames.length; i++) {
            Matrix4f frame = frames[i];
            // Bones without a size are not there.
            if (frame.m00() == 0.0F && frame.m01() == 0.0F && frame.m02() == 0.0F) {
                continue;
            }
            place.mul(frame, whole);
            for (Cube cube : bones.get(i).cubes()) {
                Vector3f from = cube.from();
                Vector3f size = cube.size();
                for (int number = 0; number < 8; number++) {
                    use.accept(whole.transformPosition(from.x + (number & 1) * size.x, from.y + (number >> 1 & 1) * size.y, from.z + (number >> 2) * size.z, corner));
                }
            }
        }
    }

    public record Bone(String name, int parent, Vector3f pivot, Vector3f rotation, List<Cube> cubes) {
    }

    public record Cube(Vector3f from, Vector3f size) {
        public boolean isFlat() {
            return size.x == 0.0F || size.y == 0.0F || size.z == 0.0F;
        }
    }
}
