package net.axelwf.dinomod.animation;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;
import java.util.stream.IntStream;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** How the body of a newborn differs from the adult model. Shared by all dinosaurs of a species. */
public final class NewbornShape {
    private static final List<String> TRUNK = List.of("body", "torso", "chest", "belly", "belly_hips", "keel", "abdomen_2", "abdomen_4");
    private static final Set<String> SOLES = Set.of("toe_middle", "finger_middle");
    /** The feet of a spider stand on their tips instead of a joint. */
    private static final Set<String> TIPS = Set.of("leg_1_foot", "leg_2_foot", "leg_3_foot", "leg_4_foot");
    /** Fingers and toes this close to the ground stand on it, in pixels. */
    private static final float ON_THE_GROUND = 8.0F;

    final Skeleton skeleton;
    /** Size of each bone compared to the adult's. Not compared to the bone it hangs on. */
    final float[] sizes;
    /** How far each bone is lowered into the one it hangs on, in pixels. */
    final float[] sunken;
    /** The same towards its tail. */
    final float[] pulled;
    /** Bones whose joint touches the ground. Empty without legs. */
    final int[] soles;
    /** Any bone that is as big as its legs, or -1 without any. The paws may be bigger. */
    final int leg;
    /** Whether it is the lowest corner of those bones instead. */
    final boolean onTips;
    final int[] trunk;
    final int[] head;
    /** Empty if its head is part of the body. */
    final int[] neck;
    final int body;
    /** How high the chin stays above the ground, compared to the adult's. */
    final float chinHeight;
    /** When the parts of its head change, or null if they do it all the time like the rest of the body. */
    final @Nullable Face face;
    /** Whether a bone hangs on the head and changes with its face. */
    final boolean[] inFace;

    public NewbornShape(Skeleton skeleton, Parts parts) {
        this.skeleton = skeleton;
        List<Skeleton.Bone> bones = skeleton.bones();
        sizes = spread(skeleton, parts.sizes());
        sunken = sink(skeleton, parts.sunken());
        pulled = sink(skeleton, parts.pulled());
        Matrix4f[] frames = skeleton.createFrames();
        skeleton.apply(new Pose(skeleton), frames);
        int[] tips = find(i -> TIPS.contains(withoutSide(bones.get(i).name())));
        onTips = tips.length > 0;
        soles = onTips ? tips : find(i -> SOLES.contains(withoutSide(bones.get(i).name()))
            && frames[i].transformPosition(bones.get(i).pivot(), new Vector3f()).y < ON_THE_GROUND);
        leg = soles.length == 0 ? -1 : skeleton.has("left_thigh") ? skeleton.index("left_thigh") : soles[0];
        trunk = find(i -> TRUNK.contains(bones.get(i).name()));
        int skull = skeleton.index("head");
        head = find(i -> isPartOf(i, skull));
        neck = find(i -> bones.get(i).name().equals("neck_lower") || bones.get(i).name().equals("neck_upper"));
        body = skeleton.index("body");
        chinHeight = parts.chinHeight();
        face = parts.face();
        inFace = new boolean[sizes.length];
        if (face != null) {
            for (int i : head) {
                inFace[i] = i != skull;
            }
        }
    }

    /**
     * The size of every bone, compared to the trunk. Everything that hangs on a listed one gets the same size, unless it is listed too.
     *
     * @param sizes by name without {@code left_} and {@code right_}
     */
    static float[] spread(Skeleton skeleton, Map<String, Float> sizes) {
        checkNames(skeleton, sizes.keySet());
        float[] all = new float[skeleton.bones().size()];
        for (int i = 0; i < all.length; i++) {
            Skeleton.Bone bone = skeleton.bones().get(i);
            Float size = sizes.get(withoutSide(bone.name()));
            all[i] = size != null ? size : bone.parent() < 0 ? 1.0F : all[bone.parent()];
        }
        return all;
    }

    /** How far each bone is lowered into the one it hangs on, in pixels. By name like above, but only the listed ones. */
    static float[] sink(Skeleton skeleton, Map<String, Float> sunken) {
        checkNames(skeleton, sunken.keySet());
        float[] all = new float[skeleton.bones().size()];
        for (int i = 0; i < all.length; i++) {
            all[i] = sunken.getOrDefault(withoutSide(skeleton.bones().get(i).name()), 0.0F);
        }
        return all;
    }

    private static void checkNames(Skeleton skeleton, Set<String> names) {
        Set<String> unknown = new HashSet<>(names);
        skeleton.bones().forEach(bone -> unknown.remove(withoutSide(bone.name())));
        if (!unknown.isEmpty()) {
            throw new IllegalArgumentException("Model has no bones named " + unknown);
        }
    }

    private static String withoutSide(String bone) {
        return bone.startsWith("left_") ? bone.substring(5) : bone.startsWith("right_") ? bone.substring(6) : bone;
    }

    /** From its last foot to its first one, in pixels, or 0 without any. */
    float stride(Matrix4f[] frames) {
        float front = Float.POSITIVE_INFINITY;
        float back = Float.NEGATIVE_INFINITY;
        Vector3f foot = new Vector3f();
        for (int sole : soles) {
            float z = frames[sole].transformPosition(skeleton.bones().get(sole).pivot(), foot).z;
            front = Math.min(front, z);
            back = Math.max(back, z);
        }
        return Math.max(back - front, 0.0F);
    }

    private int[] find(IntPredicate wanted) {
        return IntStream.range(0, sizes.length).filter(wanted).toArray();
    }

    private boolean isPartOf(int bone, int ancestor) {
        while (bone >= 0 && bone != ancestor) {
            bone = skeleton.bones().get(bone).parent();
        }
        return bone == ancestor;
    }

    /**
     * What differs from the adult, by bone, without {@code left_} and {@code right_}.
     *
     * @param sizes compared to the trunk. Everything that hangs on such a bone gets the same size, unless it is listed too
     * @param sunken pixels by which a part is lowered into the body, so that less of it shows. For a sail or a fin of several
     *               pieces, which would get gaps between them if they were smaller. Less than 0 raises it, like claws that are too big for
     *               the short legs
     * @param chinHeight the neck bends up until the chin is at least this high above the ground, as a share of how high the adult's is
     *                   in the same pose. For species that carry their head low. 0 only keeps it out of the ground
     * @param pulled pixels by which a bone is drawn back towards the tail, into the one it hangs on. A long neck gets short that way and stays thick
     * @param face when the parts of its head change, for a newborn whose face lies around the one of the adult. Null if they change all the time
     */
    public record Parts(Map<String, Float> sizes, Map<String, Float> sunken, float chinHeight, Map<String, Float> pulled, @Nullable Face face) {
        /** The same shape as the adult. */
        public static final Parts SAME = new Parts(Map.of());

        public Parts(Map<String, Float> sizes, Map<String, Float> sunken, float chinHeight, Map<String, Float> pulled) {
            this(sizes, sunken, chinHeight, pulled, null);
        }

        public Parts(Map<String, Float> sizes, Map<String, Float> sunken, float chinHeight) {
            this(sizes, sunken, chinHeight, Map.of());
        }

        public Parts(Map<String, Float> sizes, Map<String, Float> sunken) {
            this(sizes, sunken, 0.0F);
        }

        public Parts(Map<String, Float> sizes) {
            this(sizes, Map.of());
        }
    }

    /**
     * Until {@code from} the face looks like the one of a newborn, compared to its head, and from {@code to} on like the one of an adult.
     * If it changed all the time, both would show at once for hours.
     */
    public record Face(float from, float to) {
        float changed(float grown) {
            return Mth.clamp((grown - from) / (to - from), 0.0F, 1.0F);
        }
    }
}
