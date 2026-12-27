package net.axelwf.dinomod.client.particle;

import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Camera;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.util.Mth;
import org.joml.Quaternionf;

/** Something that lies flat on the water and fades. Vanilla's particles always face the camera, so from a boat nobody would see them as rings. */
abstract class SurfaceParticle extends TextureSheetParticle {
    private static final Quaternionf FROM_ABOVE = new Quaternionf().rotationX(-Mth.HALF_PI);
    private static final Quaternionf FROM_BELOW = new Quaternionf().rotationX(Mth.HALF_PI);

    private final float strongest;

    SurfaceParticle(ClientLevel level, double x, double y, double z, String sprite, int lifetime, float strongest) {
        super(level, x, y, z);
        setSprite(WaterSprites.get(sprite));
        this.lifetime = lifetime;
        this.strongest = strongest;
        hasPhysics = false;
        alpha = strongest;
    }

    @Override
    public void tick() {
        super.tick();
        alpha = strongest * (1.0F - (float) age / lifetime);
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
