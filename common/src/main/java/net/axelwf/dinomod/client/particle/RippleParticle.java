package net.axelwf.dinomod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;

/** A ring on the water that gets wider. */
public final class RippleParticle extends SurfaceParticle {
    private static final int SHORTEST = 10;
    private static final int LONGER = 7;
    /** From its middle to its edge in the beginning and at the end, in blocks. */
    private static final float NARROW = 0.08F;
    private static final float WIDE = 0.34F;
    private static final float ALPHA = 0.32F;
    private static final float BIG_ALPHA = 0.8F;

    private final float size;

    /** The ring of a small one. */
    public RippleParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z, "ripple", SHORTEST + level.random.nextInt(LONGER), ALPHA);
        size = 1.0F;
        setColor(0.68F, 0.87F, 0.95F);
    }

    /** @param size so many times as wide as that of a small one. It is white, and a big one takes longer */
    public RippleParticle(ClientLevel level, double x, double y, double z, float size) {
        super(level, x, y, z, "foam_ring", (int) (SHORTEST * (1.0F + Mth.sqrt(size) / 2.0F)), BIG_ALPHA);
        this.size = size;
    }

    @Override
    public float getQuadSize(float partialTick) {
        return size * Mth.lerp((float) Math.sqrt((age + partialTick) / lifetime), NARROW, WIDE);
    }
}
