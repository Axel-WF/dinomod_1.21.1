package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/** Draws the saddle, and what shines on it. It is a model of its own, whose bones move with the dinosaur's bones of the same name. */
final class SaddleLayer<T extends DinosaurEntity> extends RenderLayer<T, DinosaurModel<T>> {
    /** How far a chest opens, in radians. Further, and the lid would touch what stands behind it. */
    private static final float LID_ANGLE = 60.0F * Mth.DEG_TO_RAD;

    private final ModelPart saddle;
    private final Map<ModelPart, ModelPart> bones;
    private final RenderType texture;
    /** Null for a saddle on which nothing shines. */
    private final @Nullable RenderType glow;
    /** Those that do not always look the same, see {@link DinosaurEntity#saddleLoad} and {@link DinosaurEntity#saddleEmbers}. */
    private final Map<String, Optional<ModelPart>> changing = new HashMap<>();

    SaddleLayer(RenderLayerParent<T, DinosaurModel<T>> parent, ModelPart saddle, ResourceLocation texture, @Nullable ResourceLocation glow) {
        super(parent);
        this.saddle = saddle;
        this.bones = getParentModel().matchBones(saddle);
        this.texture = RenderType.entityCutoutNoCull(texture);
        // What spider eyes use.
        this.glow = glow == null ? null : RenderType.eyes(glow);
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (entity.isSaddled() && !entity.isInvisible()) {
            bones.forEach(ModelPart::copyFrom);
            for (String bone : entity.saddleLoad()) {
                find(bone).ifPresent(part -> part.visible = entity.isPacked());
            }
            for (String bone : entity.saddleStowed()) {
                find(bone).ifPresent(part -> part.visible = !entity.rolling().isBall());
            }
            if (entity.saddleLid() != null) {
                find(entity.saddleLid()).ifPresent(part -> part.xRot = part.getInitialPose().xRot - LID_ANGLE * entity.stations().lid(partialTick));
            }
            saddle.render(pose, buffers.getBuffer(texture), light, LivingEntityRenderer.getOverlayCoords(entity, 0.0F));
            if (glow != null) {
                boolean burning = entity.stations().isBurning();
                entity.saddleEmbers().forEach(bone -> find(bone).ifPresent(part -> part.skipDraw = !burning));
                saddle.render(pose, buffers.getBuffer(glow), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
                entity.saddleEmbers().forEach(bone -> find(bone).ifPresent(part -> part.skipDraw = false));
            }
        }
    }

    private Optional<ModelPart> find(String bone) {
        return changing.computeIfAbsent(bone, name -> DinosaurModel.findBone(saddle, name));
    }
}
