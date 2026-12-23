package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.FastColor;

/** Draws one color region in the dinosaur's color. */
final class RegionLayer<T extends DinosaurEntity> extends RenderLayer<T, DinosaurModel<T>> {
    private final RegionTextures.Region region;

    RegionLayer(RenderLayerParent<T, DinosaurModel<T>> parent, RegionTextures.Region region) {
        super(parent);
        this.region = region;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!entity.isInvisible()) {
            getParentModel().renderBones(region.bones(), pose, buffers.getBuffer(RenderType.entityCutoutNoCull(region.texture())), light,
                LivingEntityRenderer.getOverlayCoords(entity, 0.0F), FastColor.ARGB32.opaque(entity.color(region.number()).rgb()));
        }
    }
}
