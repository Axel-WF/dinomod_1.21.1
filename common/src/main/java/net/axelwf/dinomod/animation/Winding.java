package net.axelwf.dinomod.animation;

import java.util.Arrays;
import net.minecraft.util.Mth;

/** A long row of segments that follow the first one around every curve, one after the other. */
public final class Winding {
    /** Share of the way to the one before it that each turns per segment it has walked, and per tick while it only turns. */
    private static final float FOLLOWING = 1.2F;
    private static final float TURNING = 0.06F;
    /** Most degrees between two of them. */
    private static final float MOST = 24.0F;
    private static final float STRAIGHTENING = 0.3F;

    private final int[] bones;
    private final float length;
    /** Degrees each of them points to the side, seen from the one before it. */
    private final float[] bends;
    private final float[] bendsO;

    /**
     * @param bones from the front to the back, each hanging on the one before it
     * @param length of one of them, in blocks at scale 1
     */
    public Winding(int[] bones, float length) {
        this.bones = bones;
        this.length = length;
        this.bends = new float[bones.length];
        this.bendsO = new float[bones.length];
    }

    /**
     * @param turned degrees the front has turned in this tick
     * @param distance blocks it has walked at scale 1
     * @param straight whether it holds its body in another way right now
     */
    public void tick(float turned, float distance, boolean straight) {
        System.arraycopy(bends, 0, bendsO, 0, bends.length);
        if (straight) {
            for (int i = 0; i < bends.length; i++) {
                bends[i] -= bends[i] * STRAIGHTENING;
            }
            return;
        }
        float share = Math.min(distance / length * FOLLOWING + (turned == 0.0F ? 0.0F : TURNING), 1.0F);
        // What the one in front of it has turned leaves it behind, and then it makes up for a share of that.
        float ahead = turned;
        for (int i = 0; i < bends.length; i++) {
            float behind = bends[i] - ahead;
            float own = -behind * share;
            float bend = Mth.clamp(behind + own, -MOST, MOST);
            ahead += bend - bends[i];
            bends[i] = bend;
        }
    }

    public void apply(Pose pose, float partialTick) {
        for (int i = 0; i < bones.length; i++) {
            pose.rotate(bones[i], 0.0F, Mth.lerp(partialTick, bendsO[i], bends[i]) * Mth.DEG_TO_RAD, 0.0F);
        }
    }

    /** For tests: how much it is bent all in all, in degrees. */
    @Override
    public String toString() {
        return Arrays.toString(bends);
    }
}
