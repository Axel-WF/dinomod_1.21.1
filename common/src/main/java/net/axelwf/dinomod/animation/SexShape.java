package net.axelwf.dinomod.animation;

import java.util.List;
import java.util.Map;
import net.minecraft.util.Mth;

/** How the body of one sex differs from the model. Shared by all of a species. {@link net.axelwf.dinomod.entity.Sexes} says how. */
public final class SexShape {
    /** Size of what only one sex has when it starts to grow. */
    public static final float SPROUT = 0.3F;

    private final float[] sizes;
    private final float[] sunken;
    private final boolean[] missing;
    /** What the other sex does not have. */
    private final boolean[] special;
    private final boolean[] shed;

    /**
     * @param sunken pixels by which a part is lowered into the body, like in {@link NewbornShape.Parts}
     * @param hidden bones it does not have, by the start of their names
     * @param hiddenOnOther the same for the other sex
     * @param shed bones that fall off
     */
    public SexShape(Skeleton skeleton, Map<String, Float> sizes, Map<String, Float> sunken, List<String> hidden, List<String> hiddenOnOther, List<String> shed) {
        this.sizes = NewbornShape.spread(skeleton, sizes);
        this.sunken = NewbornShape.sink(skeleton, sunken);
        this.missing = find(skeleton, hidden);
        this.special = find(skeleton, hiddenOnOther);
        this.shed = find(skeleton, shed);
    }

    private static boolean[] find(Skeleton skeleton, List<String> starts) {
        boolean[] found = new boolean[skeleton.bones().size()];
        for (int i = 0; i < found.length; i++) {
            Skeleton.Bone bone = skeleton.bones().get(i);
            String plain = bone.name().replaceFirst("^(left|right)_", "");
            found[i] = bone.parent() >= 0 && found[bone.parent()] || starts.stream().anyMatch(start -> bone.name().startsWith(start) || plain.startsWith(start));
        }
        return found;
    }

    /**
     * @param result the size of each bone compared to the model, 0 for what is not there
     * @param lowered by how many pixels each bone is lowered
     * @param maturity from 0, when both sexes look alike, to 1
     * @param regrown size of what falls off, 0 while it is gone
     */
    public void fill(float[] result, float[] lowered, float maturity, float regrown) {
        for (int i = 0; i < result.length; i++) {
            boolean there = !missing[i] && !(special[i] && maturity <= 0.0F);
            result[i] = !there ? 0.0F : Mth.lerp(maturity, 1.0F, sizes[i]) * (special[i] ? Mth.lerp(maturity, SPROUT, 1.0F) : 1.0F) * (shed[i] ? regrown : 1.0F);
            lowered[i] = maturity * sunken[i];
        }
    }
}
