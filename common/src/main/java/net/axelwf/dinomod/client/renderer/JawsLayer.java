package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Grasp;
import net.axelwf.dinomod.entity.Grasping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Vector3f;

/**
 * Draws the prey between its jaws, fixed to its skull however that moves. Drawn at its own place it would lag behind when they roll. The game
 * leaves it out there, and does not turn it around once more, see {@link net.axelwf.dinomod.mixin.client.LivingEntityRendererMixin}.
 */
final class JawsLayer<T extends DinosaurEntity> extends RenderLayer<T, DinosaurModel<T>> {
    private final EntityRenderDispatcher entities;

    JawsLayer(RenderLayerParent<T, DinosaurModel<T>> parent, EntityRenderDispatcher entities) {
        super(parent);
        this.entities = entities;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        Grasp.Mouth mouth = entity.grasping().inMouth();
        LivingEntity prey = mouth == null ? null : entity.grasping().prey();
        if (prey == null || isLookingOut(prey)) {
            return;
        }
        pose.pushPose();
        getParentModel().translateTo(mouth.bone(), pose);
        // Models hang upside down, and what is drawn here does not.
        pose.scale(-1.0F, -1.0F, 1.0F);
        Vector3f place = entity.grasping().placeInMouth(prey);
        pose.translate(place.x / 16.0F, place.y / 16.0F, place.z / 16.0F);
        pose.mulPose(Grasping.turn(prey));
        // It keeps its own size.
        float size = 1.0F / (entity.getScale() * entity.boneSize(entity.grasping().bone()));
        pose.scale(size, size, size);
        pose.translate(0.0F, -Grasping.grip(prey), 0.0F);
        draw(prey, pose, buffers, light, partialTick);
        pose.popPose();
    }

    /** Nobody sees his own body in first person. */
    private static boolean isLookingOut(LivingEntity prey) {
        Minecraft minecraft = Minecraft.getInstance();
        return prey == minecraft.getCameraEntity() && minecraft.options.getCameraType().isFirstPerson();
    }

    private void draw(LivingEntity prey, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        EntityRenderer<? super LivingEntity> renderer = entities.getRenderer(prey);
        renderer.render(prey, prey.getViewYRot(partialTick), partialTick, pose, buffers, light);
    }
}
