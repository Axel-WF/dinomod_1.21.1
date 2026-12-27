package net.axelwf.dinomod.client.particle;

import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

/** Water from a splash. That of vanilla is as dark as the sea, where nobody sees it. */
public final class SprayParticle extends TextureSheetParticle {
    private static final int SHORTEST = 8;
    private static final int LONGER = 8;
    private static final float SIZE = 0.05F;
    private static final float ALPHA = 0.85F;
    /** The last ticks, in which it fades. */
    private static final float FADING = 3.0F;
    /** What {@link #gravity} takes from its speed per tick. */
    private static final double PULL = 0.04;
    private static final float HEAVY = 1.3F;
    /** Share of its speed that it flies away from the middle. */
    private static final double OUTWARDS = 0.22;
    /** For an animal as wide as a block. */
    private static final float DROP_SIZE = 0.09F;
    private static final float PIECE_SIZE = 0.5F;
    /** Pictures of a piece on its way up, and of what is left of it when it falls. */
    private static final int JETS = 4;
    private static final int REMAINS = 2;
    /** How far a piece leans outwards, in radians. */
    private static final float LEAN = 0.45F;

    private final boolean piece;

    /** A drop from a small one. */
    public SprayParticle(ClientLevel level, double x, double y, double z, double speedX, double speedY, double speedZ) {
        this(level, x, y, z, speedX, speedY, speedZ, "spray", SIZE, false);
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
        this(level, place.x, place.y, place.z, 0.0, Math.sqrt(2.0 * PULL * HEAVY * height), 0.0, piece ? "splash_" + level.random.nextInt(JETS) : "spray", size * (piece ? PIECE_SIZE : DROP_SIZE), piece);
        xd = Math.cos(angle) * yd * OUTWARDS;
        zd = Math.sin(angle) * yd * OUTWARDS;
        gravity = HEAVY;
        // Until it is back in the water.
        lifetime = Mth.ceil(2.0 * yd / (PULL * HEAVY));
        if (piece) {
            Vector3f left = Minecraft.getInstance().gameRenderer.getMainCamera().getLeftVector();
            roll = LEAN * (float) (left.x() * Math.cos(angle) + left.z() * Math.sin(angle));
            oRoll = roll;
        }
    }

    private SprayParticle(ClientLevel level, double x, double y, double z, double speedX, double speedY, double speedZ, String sprite, float size, boolean piece) {
        super(level, x, y, z);
        this.piece = piece;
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
        boolean rising = yd > 0.0;
        super.tick();
        if (piece && rising && yd <= 0.0) {
            // It has come apart by the time it falls.
            setSprite(WaterSprites.get("splash_drops_" + random.nextInt(REMAINS)));
        }
        alpha = ALPHA * Math.min(1.0F, (lifetime - age) / FADING);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
