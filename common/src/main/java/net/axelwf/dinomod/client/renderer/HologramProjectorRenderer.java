package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.Bounds;
import net.axelwf.dinomod.zoo.Hologram;
import net.axelwf.dinomod.zoo.HologramProjectorBlock;
import net.axelwf.dinomod.zoo.HologramProjectorBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Draws the {@link HologramFigure} above each projector, and the light that comes out of its lens. */
public final class HologramProjectorRenderer implements BlockEntityRenderer<HologramProjectorBlockEntity> {
    /** From further away nobody sees a small one, or a real giant. */
    private static final int VIEW_DISTANCE = 48;
    private static final int GIANT_VIEW_DISTANCE = 96;
    /** It only moves when somebody is so close to its edge, in blocks. */
    private static final float NEAR = 20.0F;
    /** Seconds until it has turned around once. */
    private static final float TURN = 24.0F;
    private static final float LENS = 0.42F;
    private static final RenderType BEAM = RenderType.entityTranslucentEmissive(DinoMod.id("textures/misc/hologram_beam.png"), false);
    private static final int PANES = 3;

    /** The game makes a new one whenever resources reload. */
    public HologramProjectorRenderer(BlockEntityRendererProvider.Context context) {
        HologramFigure.forget();
    }

    @Override
    public void render(HologramProjectorBlockEntity projector, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        HologramFigure figure = figure(projector);
        // The sun of shader packs looks without perspective. Light casts no shadow.
        if (figure == null || RenderSystem.getProjectionMatrix().m33() != 0.0F) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        Matrix4f place = pose.last().pose();
        Bounds box = figure.box();
        Matrix4f view = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).mul(place);
        if (view.testAab(box.min().x, box.min().y, box.min().z, box.max().x, box.max().y, box.max().z) && figure.isFirst(SkeletonStandRenderer.frame())) {
            // The camera is at 0, 0, 0.
            float distance = (float) Mth.length(place.m30(), place.m31(), place.m32());
            figure.advance(projector.getLevel().getGameTime() + (double) partialTick, distance < NEAR + box.max().x);
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(figure.seconds() * 360.0F / TURN % 360.0F - projector.getBlockState().getValue(HologramProjectorBlock.FACING).toYRot()));
            figure.draw(pose.last(), buffers, new Matrix4f(pose.last().pose()).invert().transformPosition(new Vector3f()));
            pose.popPose();
            drawBeam(pose, buffers, figure.lift() - LENS + 0.42F);
        }
        pose.popPose();
    }

    /** Panes that cross each other, wider at the top. */
    private static void drawBeam(PoseStack pose, MultiBufferSource buffers, float high) {
        VertexConsumer buffer = buffers.getBuffer(BEAM);
        for (int i = 0; i < PANES; i++) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(i * 180.0F / PANES));
            PoseStack.Pose last = pose.last();
            float half = high * 0.79F;
            corner(buffer, last, -half, LENS + high, 0.0F, 0.0F);
            corner(buffer, last, -half, LENS, 0.0F, 1.0F);
            corner(buffer, last, half, LENS, 1.0F, 1.0F);
            corner(buffer, last, half, LENS + high, 1.0F, 0.0F);
            pose.popPose();
        }
    }

    private static void corner(VertexConsumer buffer, PoseStack.Pose pose, float x, float y, float u, float v) {
        buffer.addVertex(pose, x, y, 0.0F).setColor(-1).setUv(u, v).setOverlay(OverlayTexture.NO_OVERLAY).setLight(LightTexture.FULL_BRIGHT).setNormal(pose, 0.0F, 1.0F, 0.0F);
    }

    /** Makes a new one if something has changed. Null if it is off. */
    private static @Nullable HologramFigure figure(HologramProjectorBlockEntity projector) {
        Hologram hologram = projector.hologram();
        if (hologram == null || projector.getLevel() == null) {
            return null;
        }
        if (projector.figure() instanceof HologramFigure figure && !figure.isOutdated()) {
            return figure;
        }
        HologramFigure figure = new HologramFigure(hologram.exhibit(), hologram.pose(), hologram.real(), projector.getLevel());
        projector.setFigure(figure);
        return figure;
    }

    @Override
    public boolean shouldRender(HologramProjectorBlockEntity projector, Vec3 camera) {
        Hologram hologram = projector.hologram();
        return hologram != null && Vec3.atCenterOf(projector.getBlockPos()).closerThan(camera, hologram.real() ? GIANT_VIEW_DISTANCE : VIEW_DISTANCE);
    }

    /** It is much bigger than its block, so it can be in view when that is not. */
    @Override
    public boolean shouldRenderOffScreen(HologramProjectorBlockEntity projector) {
        return true;
    }

    /** NeoForge asks for this instead, by overriding a method that does not exist here. It would only look at the block otherwise. */
    public AABB getRenderBoundingBox(BlockEntity block) {
        BlockPos pos = block.getBlockPos();
        HologramFigure figure = block instanceof HologramProjectorBlockEntity projector ? figure(projector) : null;
        if (figure == null) {
            return new AABB(pos);
        }
        Vector3f low = figure.box().min();
        Vector3f high = figure.box().max();
        return new AABB(low.x, low.y, low.z, high.x, high.y, high.z).move(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
    }

    @Override
    public int getViewDistance() {
        return GIANT_VIEW_DISTANCE;
    }
}
