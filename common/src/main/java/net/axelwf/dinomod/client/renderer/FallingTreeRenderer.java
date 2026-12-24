package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.Map;
import java.util.WeakHashMap;
import net.axelwf.dinomod.entity.FallingTreeEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;

public class FallingTreeRenderer extends EntityRenderer<FallingTreeEntity> {
    private final Map<FallingTreeEntity, Meshes> meshes = new WeakHashMap<>();

    public FallingTreeRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public boolean shouldRender(FallingTreeEntity tree, Frustum frustum, double x, double y, double z) {
        // Its box is only at the stump.
        return true;
    }

    @Override
    public void render(FallingTreeEntity tree, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Meshes parts = meshes.computeIfAbsent(tree, Meshes::of);
        Direction direction = tree.direction();
        pose.pushPose();
        float slide = tree.slide(partialTick);
        pose.translate(slide * direction.getStepX(), -tree.drop(partialTick), slide * direction.getStepZ());
        float angle = tree.angle(partialTick);
        pose.mulPose(direction.getAxis() == Direction.Axis.X ? Axis.ZP.rotationDegrees(-angle * direction.getStepX()) : Axis.XP.rotationDegrees(angle * direction.getStepZ()));
        parts.logs.draw(pose.last(), buffers.getBuffer(RenderType.solid()));
        // They are torn off when it hits the ground.
        if (!tree.hasLanded()) {
            parts.leaves.draw(pose.last(), buffers.getBuffer(RenderType.cutoutMipped()));
        }
        pose.popPose();
    }

    @Override
    public ResourceLocation getTextureLocation(FallingTreeEntity tree) {
        return TextureAtlas.LOCATION_BLOCKS;
    }

    private record Meshes(BlockMesh logs, BlockMesh leaves) {
        static Meshes of(FallingTreeEntity tree) {
            return new Meshes(BlockMesh.of(tree.level(), tree.blocks(), tree.position(), state -> !state.is(BlockTags.LEAVES)),
                BlockMesh.of(tree.level(), tree.blocks(), tree.position(), state -> state.is(BlockTags.LEAVES)));
        }
    }
}
