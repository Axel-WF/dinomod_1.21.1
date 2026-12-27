package net.axelwf.dinomod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** A patch of foam that drifts away from a splash. */
public final class FoamParticle extends SurfaceParticle {
    private static final int SHORTEST = 25;
    private static final int LONGER = 20;
    private static final float ALPHA = 0.85F;
    /** Blocks per tick for one as wide as a block. */
    private static final double SPEED = 0.07;
    /** From its middle to its edge in the beginning and at the end, for one as wide as a block. */
    private static final float NARROW = 0.25F;
    private static final float WIDE = 0.6F;

    private final float size;

    /**
     * @param angle where to it drifts, in radians
     * @param size how wide the animal is, in blocks
     */
    public FoamParticle(ClientLevel level, Vec3 place, double angle, float size) {
        // Patches at the same height would flicker where they overlap.
        super(level, place.x, place.y + 0.02 * level.random.nextDouble(), place.z, "foam", SHORTEST + level.random.nextInt(LONGER), ALPHA);
        double speed = SPEED * size * (0.6 + 0.6 * random.nextDouble());
        xd = Math.cos(angle) * speed;
        zd = Math.sin(angle) * speed;
        friction = 0.9F;
        this.size = size * (0.7F + 0.6F * random.nextFloat());
    }

    @Override
    public float getQuadSize(float partialTick) {
        return size * Mth.lerp((float) Math.sqrt((age + partialTick) / lifetime), NARROW, WIDE);
    }
}
