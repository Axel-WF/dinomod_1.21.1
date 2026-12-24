package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Haul;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.joml.Quaternionf;

/** Draws the log it carries home, see {@link Haul}. */
final class HaulLayer<T extends DinosaurEntity> extends RenderLayer<T, DinosaurModel<T>> {
    private final BlockRenderDispatcher blocks;

    HaulLayer(RenderLayerParent<T, DinosaurModel<T>> parent, BlockRenderDispatcher blocks) {
        super(parent);
        this.blocks = blocks;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        // While it fells the next tree the log lies on the ground somewhere.
        if (!(entity.haul().getItem() instanceof BlockItem item) || entity.job() == null || entity.job().haul() == null || entity.action() == DinosaurAction.FELL) {
            return;
        }
        Haul haul = entity.job().haul();
        BlockState log = item.getBlock().defaultBlockState();
        if (log.hasProperty(RotatedPillarBlock.AXIS)) {
            log = log.setValue(RotatedPillarBlock.AXIS, Direction.Axis.X);
        }
        pose.pushPose();
        getParentModel().translateTo(haul.bone(), pose);
        // Models hang upside down.
        pose.translate(haul.place().x / 16.0F, -haul.place().y / 16.0F, haul.place().z / 16.0F);
        pose.mulPose(new Quaternionf().rotationZYX(haul.turn().z * Mth.DEG_TO_RAD, haul.turn().y * Mth.DEG_TO_RAD, haul.turn().x * Mth.DEG_TO_RAD));
        // In pieces as long as they are thick, or the bark would be stretched.
        int pieces = Math.round(haul.length() / haul.width());
        float length = haul.length() / pieces / 16.0F;
        float width = haul.width() / 16.0F;
        pose.translate(-haul.length() / 32.0F, -width / 2.0F, -width / 2.0F);
        for (int i = 0; i < pieces; i++) {
            pose.pushPose();
            pose.translate(i * length, 0.0F, 0.0F);
            pose.scale(length, width, width);
            blocks.renderSingleBlock(log, pose, buffers, light, OverlayTexture.NO_OVERLAY);
            pose.popPose();
        }
        pose.popPose();
    }
}
