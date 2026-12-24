package net.axelwf.dinomod.client.model;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.core.Direction;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Bakes a Blockbench Bedrock model (.geo.json) into vanilla model parts.
 * Supports box UV only, and rotation on bones but not on single cubes.
 */
public final class BedrockGeometry {
    /** Bedrock measures up from the feet; vanilla entity models measure down from 24 pixels above them. */
    private static final float ORIGIN_Y = 24.0F;
    private static final float[] ZERO = new float[3];

    private BedrockGeometry() {
    }

    public static ModelPart bake(JsonObject file) {
        JsonObject geometry = GsonHelper.convertToJsonObject(GsonHelper.getAsJsonArray(file, "minecraft:geometry").get(0), "geometry");
        MeshDefinition mesh = new MeshDefinition();
        Map<String, Bone> bones = new HashMap<>();
        for (JsonElement element : GsonHelper.getAsJsonArray(geometry, "bones")) {
            addBone(mesh.getRoot(), bones, GsonHelper.convertToJsonObject(element, "bone"));
        }
        JsonObject description = GsonHelper.getAsJsonObject(geometry, "description");
        return LayerDefinition.create(mesh, GsonHelper.getAsInt(description, "texture_width"), GsonHelper.getAsInt(description, "texture_height")).bakeRoot();
    }

    private static void addBone(PartDefinition root, Map<String, Bone> bones, JsonObject json) {
        String name = GsonHelper.getAsString(json, "name");
        float[] pivot = vector(json, "pivot", ZERO);
        float[] rotation = vector(json, "rotation", ZERO);
        PartDefinition parent = root;
        float[] origin = {0.0F, ORIGIN_Y, 0.0F};
        if (json.has("parent")) {
            Bone parentBone = bones.get(GsonHelper.getAsString(json, "parent"));
            if (parentBone == null) {
                throw new JsonSyntaxException("Bone " + name + " must come after its parent");
            }
            parent = parentBone.part();
            origin = parentBone.pivot();
        }
        PartPose pose = PartPose.offsetAndRotation(
            pivot[0] - origin[0], origin[1] - pivot[1], pivot[2] - origin[2],
            rotation[0] * Mth.DEG_TO_RAD, rotation[1] * Mth.DEG_TO_RAD, rotation[2] * Mth.DEG_TO_RAD);
        bones.put(name, new Bone(parent.addOrReplaceChild(name, cubes(json, pivot), pose), pivot));
    }

    private static CubeListBuilder cubes(JsonObject bone, float[] pivot) {
        CubeListBuilder builder = CubeListBuilder.create();
        boolean boneMirror = GsonHelper.getAsBoolean(bone, "mirror", false);
        for (JsonElement element : GsonHelper.getAsJsonArray(bone, "cubes", new JsonArray())) {
            JsonObject cube = GsonHelper.convertToJsonObject(element, "cube");
            if (cube.has("rotation")) {
                throw new JsonSyntaxException("Rotated cubes are not supported, rotate the bone instead");
            }
            float[] origin = vector(cube, "origin", null);
            float[] size = vector(cube, "size", null);
            JsonArray uv = GsonHelper.getAsJsonArray(cube, "uv");
            float x = origin[0] - pivot[0];
            float y = pivot[1] - origin[1] - size[1];
            float z = origin[2] - pivot[2];
            builder.texOffs(uv.get(0).getAsInt(), uv.get(1).getAsInt()).mirror(GsonHelper.getAsBoolean(cube, "mirror", boneMirror));
            Direction flatSide = flatSide(size);
            if (flatSide == null) {
                builder.addBox(x, y, z, size[0], size[1], size[2], new CubeDeformation(GsonHelper.getAsFloat(cube, "inflate", 0.0F)));
            } else {
                builder.addBox(x, y, z, size[0], size[1], size[2], Set.of(flatSide));
            }
        }
        return builder;
    }

    /**
     * The one side to draw of a cube without thickness, or null for a real cube. Both sides would lie in the same place
     * and flicker through each other, and one is enough because entity models are visible from behind.
     */
    private static @Nullable Direction flatSide(float[] size) {
        if (size[0] == 0.0F) {
            return Direction.WEST;
        }
        if (size[1] == 0.0F) {
            // Model parts are upside down, so this is the side seen from above
            return Direction.DOWN;
        }
        return size[2] == 0.0F ? Direction.NORTH : null;
    }

    private static float[] vector(JsonObject json, String key, float[] fallback) {
        if (fallback != null && !json.has(key)) {
            return fallback;
        }
        JsonArray array = GsonHelper.getAsJsonArray(json, key);
        return new float[] {array.get(0).getAsFloat(), array.get(1).getAsFloat(), array.get(2).getAsFloat()};
    }

    private record Bone(PartDefinition part, float[] pivot) {
    }
}
