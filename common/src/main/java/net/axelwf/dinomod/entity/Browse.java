package net.axelwf.dinomod.entity;

import java.util.List;
import net.axelwf.dinomod.animation.NeckReach;
import org.joml.Vector3f;

/**
 * How a species eats leaves out of treetops, see {@link Browsing}.
 *
 * @param reach where its mouth gets to
 * @param neck the bones that bend down for lower ones
 * @param lowest height above its feet that it goes for, in blocks at scale 1. Under that it eats from the ground
 * @param leaves how many it takes at once at most
 */
public record Browse(NeckReach reach, List<String> neck, float lowest, int leaves) {
    private static final float BITE_SECONDS = 1.75F;
    private static final float MOST_BEND = 130.0F;

    /** @param mouth from the joint of the last bone of its neck, in pixels of the resting model */
    public static Browse of(DinosaurSpecies species, List<String> neck, Vector3f mouth, float lowest, int leaves) {
        return new Browse(new NeckReach(species.skeleton(), species.animations().get(DinosaurAction.BROWSE.animation()), BITE_SECONDS, neck, mouth, MOST_BEND), neck, lowest, leaves);
    }
}
