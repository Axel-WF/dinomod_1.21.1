package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.resources.ResourceLocation;

/** Draws the saddle. It is a model of its own, whose bones move with the dinosaur's bones of the same name. */
final class SaddleLayer<T extends DinosaurEntity> extends RenderLayer<T, DinosaurModel<T>> {
    private final ModelPart saddle;
    private final Map<ModelPart, ModelPart> bones;
    private final ResourceLocation texture;
    /** Those that show whether it carries something, see {@link DinosaurEntity#saddleLoad}. */
    private final Map<String, Optional<ModelPart>> load = new HashMap<>();

    SaddleLayer(RenderLayerParent<T, DinosaurModel<T>> parent, ModelPart saddle, ResourceLocation texture) {
        super(parent);
        this.saddle = saddle;
        this.bones = getParentModel().matchBones(saddle);
        this.texture = texture;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isSaddled() && !entity.isInvisible()) {
            bones.forEach(ModelPart::copyFrom);
            for (String bone : entity.saddleLoad()) {
                load.computeIfAbsent(bone, name -> DinosaurModel.findBone(saddle, name)).ifPresent(part -> part.visible = entity.isPacked());
            }
            saddle.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(texture)), light, LivingEntityRenderer.getOverlayCoords(entity, 0.0F));
        }
    }
}
