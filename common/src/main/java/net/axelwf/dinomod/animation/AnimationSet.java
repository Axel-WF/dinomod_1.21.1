package net.axelwf.dinomod.animation;

import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import java.util.HashMap;
import java.util.Map;
import net.minecraft.util.GsonHelper;

/** A species' animations, by the last part of their name: {@code animation.tyrannosaurus.walk} is {@code walk}. */
public final class AnimationSet {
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
