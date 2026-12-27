package net.axelwf.dinomod.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/** A ring on the water that gets wider and fades. Vanilla's particles always face the camera, so from a boat nobody would see them as rings. */
public final class RippleParticle extends TextureSheetParticle {
    private static final int SHORTEST = 10;
    private static final int LONGER = 7;
    /** From its middle to its edge in the beginning and at the end, in blocks. */
    private static final float NARROW = 0.08F;
    private static final float WIDE = 0.34F;
    private static final float ALPHA = 0.32F;
    private static final Quaternionf FROM_ABOVE = new Quaternionf().rotationX(-Mth.HALF_PI);
    private static final Quaternionf FROM_BELOW = new Quaternionf().rotationX(Mth.HALF_PI);

    public RippleParticle(ClientLevel level, double x, double y, double z) {
        super(level, x, y, z);
        setSprite(WaterSprites.get("ripple"));
        lifetime = SHORTEST + random.nextInt(LONGER);
        hasPhysics = false;
        alpha = ALPHA;
        setColor(0.68F, 0.87F, 0.95F);
    }

    @Override
    public void tick() {
        super.tick();
        alpha = ALPHA * (1.0F - (float) age / lifetime);
    }

    @Override
    public float getQuadSize(float partialTick) {
        return Mth.lerp((float) Math.sqrt((age + partialTick) / lifetime), NARROW, WIDE);
    }

    @Override
    public void render(VertexConsumer buffer, Camera camera, float partialTick) {
        renderRotatedQuad(buffer, camera, FROM_ABOVE, partialTick);
        renderRotatedQuad(buffer, camera, FROM_BELOW, partialTick);
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
