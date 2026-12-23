package net.axelwf.dinomod.animation;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;

/** One animation from a Bedrock animation file. Supports numeric rotation and position keys, linear or smooth. */
public final class Animation {
    /** Moving this bone along z or turning it around y is root motion: it moves the dinosaur itself instead of the model. */
    private static final String ROOT = "root";

    private final float length;
    private final List<Track> tracks = new ArrayList<>();
    private Track rootMotion;
    private Track rootTurn;

    Animation(JsonObject json, Skeleton skeleton) {
        length = GsonHelper.getAsFloat(json, "animation_length");
        for (Map.Entry<String, JsonElement> entry : GsonHelper.getAsJsonObject(json, "bones").entrySet()) {
            int bone = skeleton.index(entry.getKey());
            JsonObject channels = GsonHelper.convertToJsonObject(entry.getValue(), entry.getKey());
            for (String channel : channels.keySet()) {
                boolean rotation = channel.equals("rotation");
                if (!rotation && !channel.equals("position")) {
                    throw new JsonSyntaxException("Unsupported channel " + channel + " on bone " + entry.getKey());
                }
                Track track = Track.read(bone, rotation, channels.get(channel));
                if (entry.getKey().equals(ROOT)) {
                    if (rotation) {
                        rootTurn = track;
                    } else {
                        rootMotion = track;
                    }
                } else {
                    tracks.add(track);
                }
            }
        }
    }

    /** Seconds. */
    public float length() {
        return length;
    }

    /** Adds this animation on top of the pose. */
    void add(Pose pose, float time, float weight) {
        if (weight <= 0.0F) {
            return;
        }
        for (Track track : tracks) {
            float[] target = track.rotation ? pose.rotations : pose.positions;
            for (int axis = 0; axis < 3; axis++) {
                target[track.bone * 3 + axis] += track.sample(time, axis) * weight;
            }
        }
    }

    /** Fades the bones this animation moves from the pose to the animation. */
    void replace(Pose pose, float time, float weight) {
        if (weight <= 0.0F) {
            return;
        }
        for (Track track : tracks) {
            float[] target = track.rotation ? pose.rotations : pose.positions;
            for (int axis = 0; axis < 3; axis++) {
                int index = track.bone * 3 + axis;
                target[index] = Mth.lerp(weight, target[index], track.sample(time, axis));
            }
        }
    }

    /** How far the dinosaur has been carried forward by {@code time}, in pixels. */
    public float forwardMotion(float time) {
        return rootMotion == null ? 0.0F : -rootMotion.sample(time, 2);
    }

    public boolean turns() {
        return rootTurn != null;
    }

    /** How far the dinosaur has turned to its right by {@code time}, in degrees. */
    public float turn(float time) {
        return rootTurn == null ? 0.0F : rootTurn.sample(time, 1) * Mth.RAD_TO_DEG;
    }

    private record Track(int bone, boolean rotation, float[] times, float[] values, boolean[] smooth) {
        static Track read(int bone, boolean rotation, JsonElement json) {
            TreeMap<Float, JsonElement> keys = new TreeMap<>();
            if (json.isJsonObject() && !json.getAsJsonObject().has("vector")) {
                json.getAsJsonObject().entrySet().forEach(key -> keys.put(Float.parseFloat(key.getKey()), key.getValue()));
            } else {
                keys.put(0.0F, json);
            }
            float[] times = new float[keys.size()];
            float[] values = new float[times.length * 3];
            boolean[] smooth = new boolean[times.length];
            int i = 0;
            for (Map.Entry<Float, JsonElement> key : keys.entrySet()) {
                JsonElement value = key.getValue();
                times[i] = key.getKey();
                smooth[i] = value.isJsonObject() && GsonHelper.getAsString(value.getAsJsonObject(), "lerp_mode", "").equals("catmullrom");
                while (value.isJsonObject()) {
                    JsonObject object = value.getAsJsonObject();
                    value = object.has("post") ? object.get("post") : object.get("vector");
                }
                JsonArray vector = GsonHelper.convertToJsonArray(value, "keyframe");
                for (int axis = 0; axis < 3; axis++) {
                    values[i * 3 + axis] = vector.get(axis).getAsFloat() * (rotation ? Mth.DEG_TO_RAD : 1.0F);
                }
                i++;
            }
            return new Track(bone, rotation, times, values, smooth);
        }

        float sample(float time, int axis) {
            int found = Arrays.binarySearch(times, time);
            int next = found >= 0 ? found : -found - 1;
            if (next == 0 || found >= 0) {
                return value(next, axis);
            }
            if (next == times.length) {
                return value(next - 1, axis);
            }
            float delta = (time - times[next - 1]) / (times[next] - times[next - 1]);
            if (smooth[next - 1] || smooth[next]) {
                return Mth.catmullrom(delta, value(next - 2, axis), value(next - 1, axis), value(next, axis), value(next + 1, axis));
            }
            return Mth.lerp(delta, value(next - 1, axis), value(next, axis));
        }

        private float value(int key, int axis) {
            return values[Mth.clamp(key, 0, times.length - 1) * 3 + axis];
        }
    }
}
