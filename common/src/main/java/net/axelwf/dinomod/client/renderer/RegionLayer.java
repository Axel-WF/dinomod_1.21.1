package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;

/** Draws one color region in the dinosaur's color, and its glow on top. */
final class RegionLayer<T extends DinosaurEntity> extends RenderLayer<T, DinosaurModel<T>> {
    private final RegionTextures.Region region;

    RegionLayer(RenderLayerParent<T, DinosaurModel<T>> parent, RegionTextures.Region region) {
        super(parent);
        this.region = region;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isInvisible()) {
            return;
        }
        int color = FastColor.ARGB32.opaque(entity.color(region.number()).rgb());
        getParentModel().renderBones(region.bones(), pose, buffers.getBuffer(RenderType.entityCutoutNoCull(region.texture())), light,
            LivingEntityRenderer.getOverlayCoords(entity, 0.0F), color);
        int glow = Math.round(entity.glow(region.number(), partialTick) * 255.0F);
        if (glow > 0) {
            // What spider eyes use. It adds its color to what is there, so darker means less glow.
            getParentModel().renderBones(region.bones(), pose, buffers.getBuffer(RenderType.eyes(region.texture())), LightTexture.FULL_BRIGHT,
                OverlayTexture.NO_OVERLAY, FastColor.ARGB32.multiply(color, FastColor.ARGB32.color(255, glow, glow, glow)));
        }
    }
}
