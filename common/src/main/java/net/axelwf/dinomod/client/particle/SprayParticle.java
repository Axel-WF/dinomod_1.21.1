package net.axelwf.dinomod.client.particle;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.TextureSheetParticle;

/** A drop from a splash. Those of vanilla are as dark as the sea, where nobody sees them. */
public final class SprayParticle extends TextureSheetParticle {
    private static final int SHORTEST = 8;
    private static final int LONGER = 8;
    private static final float SIZE = 0.05F;

    public SprayParticle(ClientLevel level, double x, double y, double z, double speedX, double speedY, double speedZ) {
        super(level, x, y, z);
        xd = speedX;
        yd = speedY;
        zd = speedZ;
        gravity = 0.6F;
        hasPhysics = false;
        setSprite(WaterSprites.get("spray"));
        lifetime = SHORTEST + random.nextInt(LONGER);
        quadSize = SIZE * (0.6F + 0.8F * random.nextFloat());
    }

    @Override
    public ParticleRenderType getRenderType() {
        return ParticleRenderType.PARTICLE_SHEET_TRANSLUCENT;
    }
}
