package net.axelwf.dinomod.animation;

import net.minecraft.util.Mth;

/**
 * Tells a body that jumps or falls from one that only steps up and down, and how fast it rises and drops.
 * Works from its height alone, because only the side that moves a dinosaur knows its speed.
 */
final class Airtime {
    /** It takes longer than this off the ground to count... */
    private static final int MIN_TICKS = 2;
    /** ...and a rise or a drop of this many blocks. The drop is a bit more than the highest step. */
    private static final float MIN_RISE = 0.5F;
    private static final float MIN_DROP = 1.3F;
    private static final float BLEND_SPEED = 0.4F;
    /** Evens out the jumps in positions that arrive over the network. */
    private static final float SMOOTHING = 0.6F;

    private int ticks;
    private float height;
    private float speed;
    private float speedO;
    private float weight;
    private float weightO;
    private float impact;
    private boolean flying;
    private boolean landed;

    /** @param rise blocks it went up this tick */
    void tick(float rise, boolean grounded) {
        speedO = speed;
        weightO = weight;
        speed += (rise - speed) * SMOOTHING;
        landed = flying && grounded;
        if (grounded) {
            flying = false;
            ticks = 0;
            height = 0.0F;
        } else {
            if (ticks++ == 0) {
                impact = 0.0F;
            }
            height += rise;
            impact = Math.max(impact, -speed);
            flying |= ticks > MIN_TICKS && (height > MIN_RISE || height < -MIN_DROP);
        }
        weight = Mth.approach(weight, flying ? 1.0F : 0.0F, BLEND_SPEED);
    }

    boolean isFlying() {
        return flying;
    }

    /** True on the tick it comes down. */
    boolean hasLanded() {
        return landed;
    }

    /** Blocks per tick it came down with. */
    float impact() {
        return impact;
    }

    /** Blocks per tick upwards. */
    float speed(float partialTick) {
        return Mth.lerp(partialTick, speedO, speed);
    }

    float weight(float partialTick) {
        return Mth.lerp(partialTick, weightO, weight);
    }
}
