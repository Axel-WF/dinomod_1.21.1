package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.zoo.SteelGateBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/** Draws the bars of a gate, which roll up into its drum. Drum and rails are normal block models. */
public final class SteelGateRenderer implements BlockEntityRenderer<SteelGateBlockEntity> {
    private static final int VIEW_DISTANCE = 192;
    private static final int BARS = 4;
    private static final float PIXEL = 1.0F / 16.0F;
    /** Where the bars go into the drum. */
    private static final float DRUM = 5.0F * PIXEL;
    private static final float UP = 1.0F;
    private static final float DOWN = 0.5F;
    private static final float ALONG_Z = 0.8F;
    private static final float ALONG_X = 0.6F;

    private final TextureAtlasSprite steel;

    /** The game makes a new one whenever resources reload. */
    public SteelGateRenderer(BlockEntityRendererProvider.Context context) {
        steel = Minecraft.getInstance().getTextureAtlas(InventoryMenu.BLOCK_ATLAS).apply(DinoMod.id("block/dark_steel"));
    }

    @Override
    public void render(SteelGateBlockEntity gate, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (gate.getLevel() == null || !gate.isTop()) {
            return;
        }
        boolean alongX = gate.axis() == Direction.Axis.X;
        pose.pushPose();
        if (!alongX) {
            pose.translate(0.5F, 0.0F, 0.5F);
            pose.mulPose(Axis.YP.rotationDegrees(90.0F));
            pose.translate(-0.5F, 0.0F, -0.5F);
        }
        Brush brush = new Brush(pose.last(), buffers.getBuffer(RenderType.solid()), steel, alongX ? ALONG_Z : ALONG_X, alongX ? ALONG_X : ALONG_Z);
        // Turned like that, it begins in the south.
        Direction.AxisDirection first = alongX ? Direction.AxisDirection.NEGATIVE : Direction.AxisDirection.POSITIVE;
        // Everything moves with the lower edge, in pieces of one block.
        for (float low = -gate.length(partialTick); low < DRUM; low++) {
            float high = Math.min(low + 1.0F, DRUM);
            int brightness = LevelRenderer.getLightColor(gate.getLevel(), gate.getBlockPos().above(Math.min(Mth.floor((low + high) / 2.0F), 0)));
            for (int bar = 0; bar < BARS; bar++) {
                float left = (1 + bar * 4) * PIXEL;
                brush.box(left, low, 7.0F * PIXEL, left + 2.0F * PIXEL, high, 9.0F * PIXEL, brightness);
            }
            if (low + PIXEL < DRUM) {
                // It ends inside of a rail, or it would flicker on the outside of that, and meets the one of the next panel otherwise. So nobody sees its ends.
                int below = -Math.min(Mth.floor(low + 2.0F * PIXEL), 0);
                float left = gate.hasRail(below, first) ? PIXEL : 0.0F;
                float right = gate.hasRail(below, first.opposite()) ? 1.0F - PIXEL : 1.0F;
                brush.sides(left, low + PIXEL, 6.5F * PIXEL, right, Math.min(low + 3.0F * PIXEL, DRUM), 9.5F * PIXEL, brightness);
            }
        }
        pose.popPose();
    }

    /** The bars hang far below their block, so they can be in view when that is not. */
    @Override
    public boolean shouldRenderOffScreen(SteelGateBlockEntity gate) {
        return true;
    }

    /** NeoForge asks for this instead, by overriding a method that does not exist here. It would only look at the block otherwise. */
    public AABB getRenderBoundingBox(BlockEntity gate) {
        BlockPos pos = gate.getBlockPos();
        return new AABB(pos).setMinY(gate.getLevel() == null ? pos.getY() : gate.getLevel().getMinBuildHeight());
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    /**
     * Draws boxes that look like those of block models.
     *
     * @param front how bright the sides are that one walks towards
     * @param end the same for the other two
     */
    private record Brush(PoseStack.Pose pose, VertexConsumer buffer, TextureAtlasSprite texture, float front, float end) {
        void box(float x0, float y0, float z0, float x1, float y1, float z1, int light) {
            sides(x0, y0, z0, x1, y1, z1, light);
            face(Direction.EAST, end, light, z0, z1, y0, y1, new float[][] {{x1, y0, z1}, {x1, y0, z0}, {x1, y1, z0}, {x1, y1, z1}});
            face(Direction.WEST, end, light, z0, z1, y0, y1, new float[][] {{x0, y0, z0}, {x0, y0, z1}, {x0, y1, z1}, {x0, y1, z0}});
        }

        /** A box without its ends. */
        void sides(float x0, float y0, float z0, float x1, float y1, float z1, int light) {
            face(Direction.SOUTH, front, light, x0, x1, y0, y1, new float[][] {{x0, y0, z1}, {x1, y0, z1}, {x1, y1, z1}, {x0, y1, z1}});
            face(Direction.NORTH, front, light, x0, x1, y0, y1, new float[][] {{x1, y0, z0}, {x0, y0, z0}, {x0, y1, z0}, {x1, y1, z0}});
            face(Direction.UP, UP, light, x0, x1, z0, z1, new float[][] {{x0, y1, z1}, {x1, y1, z1}, {x1, y1, z0}, {x0, y1, z0}});
            face(Direction.DOWN, DOWN, light, x0, x1, z0, z1, new float[][] {{x0, y0, z0}, {x1, y0, z0}, {x1, y0, z1}, {x0, y0, z1}});
        }

        /** Its pixels are as big as those of every other block, and move along with it. */
        private void face(Direction side, float shade, int light, float left, float right, float low, float high, float[][] corners) {
            float u0 = texture.getU(left);
            float u1 = texture.getU(right);
            float v0 = texture.getV(1.0F - Math.min(high - low, 1.0F));
            float v1 = texture.getV(1.0F);
            for (int i = 0; i < corners.length; i++) {
                buffer.addVertex(pose, corners[i][0], corners[i][1], corners[i][2]).setColor(shade, shade, shade, 1.0F)
                    .setUv(i == 0 || i == 3 ? u0 : u1, i < 2 ? v1 : v0).setLight(light).setNormal(pose, side.getStepX(), side.getStepY(), side.getStepZ());
            }
        }
    }
}
