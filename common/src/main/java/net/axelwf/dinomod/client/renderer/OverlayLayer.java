package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Set;
import java.util.stream.Collectors;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.Skeleton;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;

/** Draws an {@link Overlay} over the skin and under the wounds. */
final class OverlayLayer<T extends DinosaurEntity> extends RenderLayer<T, DinosaurModel<T>> {
    private static final int UNTINTED = -1;

    private final Overlay overlay;
    private final RenderType texture;
    private final Set<String> bones;

    OverlayLayer(RenderLayerParent<T, DinosaurModel<T>> parent, DinosaurSpecies species, Overlay overlay) {
        super(parent);
        this.overlay = overlay;
        this.texture = RenderType.entityCutoutNoCull(DinoMod.id(DinosaurSpecies.texturePath(species.name() + "_" + overlay.name())));
        this.bones = species.skeleton().bones().stream().map(Skeleton.Bone::name).filter(bone -> bone.startsWith(overlay.bones())).collect(Collectors.toSet());
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        if (!entity.isInvisible() && overlay.shows().test(entity)) {
            getParentModel().renderBones(bones, pose, buffers.getBuffer(texture), light, LivingEntityRenderer.getOverlayCoords(entity, 0.0F), UNTINTED);
        }
    }
}
