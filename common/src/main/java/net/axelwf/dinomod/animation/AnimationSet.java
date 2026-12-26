package net.axelwf.dinomod.animation;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.util.GsonHelper;
import org.joml.Matrix4f;

/** A species' animations, by the last part of their name: {@code animation.tyrannosaurus.walk} is {@code walk}. */
public final class AnimationSet {
    /** Moments of one stride to choose from. */
    private static final int MOMENTS = 20;

    private final Map<String, Animation> animations = new HashMap<>();

    public static AnimationSet read(JsonObject file, Skeleton skeleton) {
        AnimationSet set = new AnimationSet();
        JsonObject json = GsonHelper.getAsJsonObject(file, "animations");
        for (String name : json.keySet()) {
            set.animations.put(name.substring(name.lastIndexOf('.') + 1), new Animation(GsonHelper.getAsJsonObject(json, name), skeleton));
        }
        return set;
    }

    /** The first frame of an animation. */
    public Pose firstPose(String name, Skeleton skeleton) {
        Pose pose = new Pose(skeleton);
        get(name).add(pose, 0.0F, 1.0F);
        return pose;
    }

    /**
     * One moment, for somebody who never moves.
     *
     * @param names each covers a part of the ones before it. Those start with their first frame, only the last one is somewhere else
     * @param time of the last one, in seconds
     */
    public Pose still(List<String> names, float time, Skeleton skeleton) {
        Pose pose = new Pose(skeleton);
        for (String name : names) {
            get(name).replace(pose, name.equals(names.getLast()) ? time : 0.0F, 1.0F);
        }
        return pose;
    }

    /** The moment in which its feet are furthest apart from front to back, in seconds. Without feet that is the first one. */
    public float longestStride(String name, NewbornShape shape) {
        float length = get(name).length();
        Matrix4f[] frames = shape.skeleton.createFrames();
        float longest = 0.0F;
        float moment = 0.0F;
        for (int i = 0; i < MOMENTS; i++) {
            float time = i * length / MOMENTS;
            shape.skeleton.apply(still(List.of(name), time, shape.skeleton), frames);
            float stride = shape.stride(frames);
            if (stride > longest) {
                longest = stride;
                moment = time;
            }
        }
        return moment;
    }

    public boolean has(String name) {
        return animations.containsKey(name);
    }

    public Animation get(String name) {
        Animation animation = animations.get(name);
        if (animation == null) {
            throw new JsonSyntaxException("Missing animation " + name);
        }
        return animation;
    }
}
