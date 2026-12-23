package net.axelwf.dinomod.animation;

import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * How a body without ground under it tilts: along its way, and into its curves. Works from its positions alone,
 * because only the side that moves a dinosaur knows its speed.
 */
public final class Attitude {
    private static final float EASING = 0.25F;
    /** Blocks per tick from which it points along its way, and from which it does so completely. */
    private static final float SLOW = 0.1F;
    private static final float FAST = 0.45F;
    private static final float MAX_BANK = 55.0F * Mth.DEG_TO_RAD;
    /** Blocks per tick squared. A bank angle is right when the body feels no pull to the side. */
    private static final float GRAVITY = 0.08F;

    private float pitch;
    private float pitchO;
    private float bank;
    private float bankO;

    /**
     * @param moved blocks it covered this tick
     * @param turned degrees it turned this tick, positive to the right
     * @param free whether nothing but its own way decides how it tilts
     */
    public void tick(Vec3 moved, float turned, boolean free) {
        pitchO = pitch;
        bankO = bank;
        float speed = (float) moved.length();
        float along = Mth.clamp((speed - SLOW) / (FAST - SLOW), 0.0F, 1.0F);
        float wantedPitch = free && speed > 0.0F ? (float) -Mth.atan2(moved.y, moved.horizontalDistance()) * along : 0.0F;
        float wantedBank = free ? (float) Math.atan(speed * turned * Mth.DEG_TO_RAD / GRAVITY) : 0.0F;
        pitch += (wantedPitch - pitch) * EASING;
        bank += (Mth.clamp(wantedBank, -MAX_BANK, MAX_BANK) - bank) * EASING;
    }

    /** Radians its nose points down. */
    public float pitch(float partialTick) {
        return Mth.lerp(partialTick, pitchO, pitch);
    }

    /** Radians it leans to the right. */
    public float bank(float partialTick) {
        return Mth.lerp(partialTick, bankO, bank);
    }

    /** Tilts the whole pose around the pivot of one of its bones. */
    public void apply(Pose pose, int root, Vector3f center, float partialTick) {
        float pitch = pitch(partialTick);
        float bank = bank(partialTick);
        if (Math.abs(pitch) < 1.0E-4F && Math.abs(bank) < 1.0E-4F) {
            return;
        }
        Quaternionf tilt = new Quaternionf().rotateX(-pitch).rotateZ(-bank);
        Vector3f angles = Pose.angles(tilt);
        pose.rotate(root, -angles.x, -angles.y, angles.z);
        Vector3f shift = new Vector3f(center).sub(tilt.transform(new Vector3f(center)));
        pose.move(root, -shift.x, shift.y, shift.z);
    }
}
