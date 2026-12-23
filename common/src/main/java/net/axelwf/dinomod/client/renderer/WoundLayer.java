package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** Draws the wounds over the skin and under the saddle, more of them the less health it has left. */
final class WoundLayer<T extends DinosaurEntity> extends RenderLayer<T, DinosaurModel<T>> {
    private static final int UNTINTED = -1;

    private final WoundTextures wounds;

    WoundLayer(RenderLayerParent<T, DinosaurModel<T>> parent, WoundTextures wounds) {
        super(parent);
        this.wounds = wounds;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        WoundTextures.Stage stage = entity.isInvisible() ? null : wounds.at(1.0F - entity.getHealth() / entity.getMaxHealth());
        if (stage != null) {
            getParentModel().renderBones(stage.bones(), pose, buffers.getBuffer(RenderType.entityCutoutNoCull(stage.texture())), light,
                LivingEntityRenderer.getOverlayCoords(entity, 0.0F), UNTINTED);
        }
    }
}
