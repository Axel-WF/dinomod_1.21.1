package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Steal;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.RenderLayer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Draws what it has stolen, crosswise between its jaws. See {@link net.axelwf.dinomod.entity.Stealing}. */
final class MouthLayer<T extends DinosaurEntity> extends RenderLayer<T, DinosaurModel<T>> {
    private final ItemInHandRenderer items;

    MouthLayer(RenderLayerParent<T, DinosaurModel<T>> parent, ItemInHandRenderer items) {
        super(parent);
        this.items = items;
    }

    @Override
    public void render(PoseStack pose, MultiBufferSource buffers, int light, T entity, float limbSwing, float limbSwingAmount,
                       float partialTick, float ageInTicks, float netHeadYaw, float headPitch) {
        ItemStack loot = entity.stealing().loot();
        Steal steal = entity.steal();
        if (loot.isEmpty() || steal == null) {
            return;
        }
        pose.pushPose();
        getParentModel().translateTo("head", pose);
        Vector3f mouth = steal.mouth();
        Vector3f turn = steal.turn();
        // Models hang upside down.
        pose.translate(mouth.x / 16.0F, -mouth.y / 16.0F, mouth.z / 16.0F);
        pose.mulPose(new Quaternionf().rotationZYX(turn.z * Mth.DEG_TO_RAD, turn.y * Mth.DEG_TO_RAD, turn.x * Mth.DEG_TO_RAD));
        pose.scale(steal.itemSize(), steal.itemSize(), steal.itemSize());
        items.renderItem(entity, loot, ItemDisplayContext.NONE, false, pose, buffers, light);
        pose.popPose();
    }
}
