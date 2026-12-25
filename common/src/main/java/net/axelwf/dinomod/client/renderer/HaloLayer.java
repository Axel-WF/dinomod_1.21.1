package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.SimpleAnimal;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRenderDispatcher;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import org.joml.Vector3f;

/** A soft light around the lantern of an animal: one picture that always faces the camera, in the color of the lantern. */
final class HaloLayer<T extends DinosaurEntity> extends RenderLayer<T, DinosaurModel<T>> {
    /** Black where it adds nothing, like the eyes of a spider. */
    private static final RenderType TEXTURE = RenderType.eyes(DinoMod.id("textures/entity/halo.png"));
    /** The color of the lantern is mixed with this, or it would look cold. */
    private static final int WARM = 0xFFFFE27A;
    /** So far in front of the lantern that the animal does not cover it, in blocks. */
    private static final float FORWARD = 0.12F;
    /** From far away it never gets smaller than this for every block of distance, or nobody would see the spark. */
    private static final float LEAST_WIDTH = 0.03F;

    private final EntityRenderDispatcher dispatcher;

    HaloLayer(RenderLayerParent<T, DinosaurModel<T>> parent, EntityRenderDispatcher dispatcher) {
        super(parent);
        this.dispatcher = dispatcher;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        SimpleAnimal.Lantern lantern = entity.lantern();
        float brightness = lantern == null || entity.isInvisible() ? 0.0F : entity.glow(lantern.region(), partialTick);
        if (brightness == 0.0F) {
            return;
        }
        pose.pushPose();
        getParentModel().translateTo(lantern.bone(), pose);
        Vector3f place = pose.last().pose().getTranslation(new Vector3f());
        float distance = place.length();
        place.mul(1.0F - FORWARD / Math.max(distance, FORWARD));
        pose.last().pose().translation(place).rotate(dispatcher.cameraOrientation()).scale(Math.max(lantern.halo(), distance * LEAST_WIDTH));
        int color = FastColor.ARGB32.lerp(0.5F, FastColor.ARGB32.opaque(entity.color(lantern.region()).rgb()), WARM);
        int shine = Mth.ceil(brightness * 255.0F);
        color = FastColor.ARGB32.multiply(color, FastColor.ARGB32.color(255, shine, shine, shine));
        VertexConsumer buffer = buffers.getBuffer(TEXTURE);
        corner(buffer, pose.last(), 0, 0, color);
        corner(buffer, pose.last(), 1, 0, color);
        corner(buffer, pose.last(), 1, 1, color);
        corner(buffer, pose.last(), 0, 1, color);
        pose.popPose();
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, int x, int y, int color) {
        buffer.addVertex(pose, x - 0.5F, y - 0.5F, 0.0F).setColor(color).setUv(x, 1 - y).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }
}
