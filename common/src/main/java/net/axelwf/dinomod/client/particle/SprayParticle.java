package net.axelwf.dinomod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** Water from a splash. That of vanilla is as dark as the sea, where nobody sees it. */
public final class SprayParticle extends TextureSheetParticle {
    private static final int SHORTEST = 8;
    private static final int LONGER = 8;
    private static final float SIZE = 0.05F;
    private static final float ALPHA = 0.85F;
    /** The last ticks, in which it fades. */
    private static final float FADING = 6.0F;
    /** What {@link #gravity} takes from its speed per tick. */
    private static final double PULL = 0.04;
    private static final float HEAVY = 1.3F;
    /** For an animal as wide as a block. */
    private static final float DROP_SIZE = 0.09F;
    private static final float PIECE_SIZE = 0.48F;

    /** A drop from a small one. */
    public SprayParticle(ClientLevel level, double x, double y, double z, double speedX, double speedY, double speedZ) {
        this(level, x, y, z, speedX, speedY, speedZ, "spray", SIZE);
        gravity = 0.6F;
        lifetime = SHORTEST + random.nextInt(LONGER);
    }

    /**
     * Water that a big one throws up.
     *
     * @param angle where to it flies apart from up, in radians
     * @param height how high it gets, in blocks
     * @param size how wide the animal is, in blocks
     * @param piece whether it is a piece of the column, and not a single drop
     */
    public SprayParticle(ClientLevel level, Vec3 place, double angle, double height, float size, boolean piece) {
        this(level, place, angle, Math.sqrt(2.0 * PULL * HEAVY * height), size, piece ? "splash" : "spray", piece ? PIECE_SIZE : DROP_SIZE);
    }

    private SprayParticle(ClientLevel level, Vec3 place, double angle, double speed, float size, String sprite, float quadSize) {
        this(level, place.x, place.y, place.z, Math.cos(angle) * speed * 0.2, speed, Math.sin(angle) * speed * 0.2, sprite, quadSize * size);
        gravity = HEAVY;
        // Until it is back in the water.
        lifetime = Mth.ceil(2.0 * speed / (PULL * HEAVY));
    }

    private SprayParticle(ClientLevel level, double x, double y, double z, double speedX, double speedY, double speedZ, String sprite, float size) {
        super(level, x, y, z);
        xd = speedX;
        yd = speedY;
        zd = speedZ;
        hasPhysics = false;
        alpha = ALPHA;
        setSprite(WaterSprites.get(sprite));
        quadSize = size * (0.6F + 0.8F * random.nextFloat());
    }

    @Override
    public void tick() {
        super.tick();
        alpha = ALPHA * Math.min(1.0F, (lifetime - age) / FADING);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
