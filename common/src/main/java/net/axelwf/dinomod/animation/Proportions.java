package net.axelwf.dinomod.animation;

import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Gives one growing dinosaur its big head and short legs, and keeps both where they belong: on the ground, and out of it. Also gives each sex its own shape. */
public final class Proportions {
    /** How often the neck may bend to get the head out of the ground. Each time gets much closer. */
    private static final int LIFTS = 3;
    /** In pixels. */
    private static final float CLOSE_ENOUGH = 0.5F;

    private final NewbornShape newborn;
    private final Skeleton skeleton;
    private float grown = 1.0F;
    /** How much its face looks like the one of an adult, from 0 to 1. */
    private float changed = 1.0F;
    /** Only while it grows. */
    private Matrix4f @Nullable [] frames;
    /** Size of each bone compared to the model, apart from its age. Null if it looks like that. */
    private float @Nullable [] own;
    /** By how many pixels its sex lowers each bone. Null together with that. */
    private float @Nullable [] sunken;

    public Proportions(NewbornShape newborn) {
        this.newborn = newborn;
        this.skeleton = newborn.skeleton;
    }

    /**
     * @param grown from 0 for a newborn to 1 for an adult
     * @param own what its sex changes, see {@link SexShape}, or null
     * @param sunken the same
     */
    public void set(float grown, float @Nullable [] own, float @Nullable [] sunken) {
        this.grown = grown;
        this.own = own;
        this.sunken = sunken;
        changed = newborn.face == null ? grown : newborn.face.changed(grown);
        if (grown == 1.0F) {
            frames = null;
        } else if (frames == null) {
            frames = skeleton.createFrames();
        }
    }

    /** Size of a bone compared to the model, apart from the scale of the whole dinosaur. 0 for what it does not have. */
    public float size(int bone) {
        return own == null ? sizeForAge(bone) : sizeForAge(bone) * own[bone];
    }

    private float sizeForAge(int bone) {
        if (!newborn.inFace[bone]) {
            return Mth.lerp(grown, newborn.sizes[bone], 1.0F);
        }
        int parent = skeleton.bones().get(bone).parent();
        return sizeForAge(parent) * Mth.lerp(changed, newborn.sizes[bone] / newborn.sizes[parent], 1.0F);
    }

    /** The same for the legs, or 1 without any. */
    public float legSize() {
        return newborn.leg < 0 ? 1.0F : size(newborn.leg);
    }

    /**
     * Changes a finished pose of the adult into one of this dinosaur.
     *
     * @param grounded from 0 when something else than the ground carries it to 1
     */
    public void apply(Pose pose, float grounded) {
        if (frames == null) {
            if (own != null) {
                resize(pose);
            }
            return;
        }
        if (newborn.soles.length == 0 || grounded <= 0.0F) {
            resize(pose);
            return;
        }
        skeleton.apply(pose, frames);
        float feet = lowestSole();
        float clearance = Math.max(skeleton.lowestPoint(newborn.trunk, frames).y, 0.0F);
        float chin = skeleton.lowestPoint(newborn.head, frames).y;
        float limit = chin > 0.0F ? chin * newborn.chinHeight : chin;
        resize(pose);
        skeleton.apply(pose, frames);
        // Down to where the feet of the adult were. The trunk stops at the ground, so this ends by itself when it lies down.
        float drop = Mth.clamp(lowestSole() - feet, 0.0F, clearance) * grounded;
        pose.raise(newborn.body, -drop);
        if (newborn.neck.length > 0 && skeleton.lowestPoint(newborn.head, frames).y - drop < limit) {
            skeleton.apply(pose, frames);
            // Lying on its side, bending the neck would not get the head any higher.
            float sideways = Math.abs(frames[newborn.body].m01());
            liftHead(pose, limit, grounded * Math.max(1.0F - sideways, 0.0F));
        }
    }

    private void resize(Pose pose) {
        for (int i = 0; i < newborn.sizes.length; i++) {
            int parent = skeleton.bones().get(i).parent();
            float whole = parent < 0 ? 1.0F : size(parent);
            pose.resize(i, whole == 0.0F ? 0.0F : size(i) / whole);
            float young = 1.0F - (newborn.inFace[i] ? changed : grown);
            pose.move(i, 0.0F, -newborn.sunken[i] * young - (sunken == null ? 0.0F : sunken[i]), newborn.pulled[i] * young);
        }
    }

    private float lowestSole() {
        if (newborn.onTips) {
            return skeleton.lowestPoint(newborn.soles, frames).y;
        }
        float lowest = Float.POSITIVE_INFINITY;
        for (int sole : newborn.soles) {
            lowest = Math.min(lowest, joint(sole).y);
        }
        return lowest;
    }

    private Vector3f joint(int bone) {
        return frames[bone].transformPosition(skeleton.bones().get(bone).pivot(), new Vector3f());
    }

    /** Bends the neck up until no part of the head is lower than {@code limit}, in pixels. */
    private void liftHead(Pose pose, float limit, float weight) {
        Vector3f chin = skeleton.lowestPoint(newborn.head, frames);
        float wanted = Mth.lerp(weight, chin.y, limit);
        for (int i = 0; i < LIFTS && chin.y < wanted - CLOSE_ENOUGH; i++) {
            Vector3f neck = joint(newborn.neck[0]);
            float reach = (float) Mth.length(chin.y - neck.y, chin.z - neck.z);
            float turn = angle(wanted - neck.y, reach) - angle(chin.y - neck.y, reach);
            for (int bone : newborn.neck) {
                pose.rotate(bone, -turn / newborn.neck.length, 0.0F, 0.0F);
            }
            skeleton.apply(pose, frames);
            chin = skeleton.lowestPoint(newborn.head, frames);
        }
    }

    private static float angle(float height, float reach) {
        return (float) Math.asin(Mth.clamp(height / reach, -1.0F, 1.0F));
    }
}
