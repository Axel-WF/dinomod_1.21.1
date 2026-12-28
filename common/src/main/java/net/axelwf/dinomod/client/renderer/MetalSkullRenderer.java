package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.axelwf.dinomod.animation.Bounds;
import net.axelwf.dinomod.client.compendium.IconArt;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.zoo.MetalSkull;
import net.axelwf.dinomod.zoo.MetalSkullBlock;
import net.axelwf.dinomod.zoo.MetalSkullBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Draws a {@link SkullFigure} on its base, and writes on the sign whose it is. The base is part of the world like any other block. */
public final class MetalSkullRenderer implements BlockEntityRenderer<MetalSkullBlockEntity> {
    private static final int VIEW_DISTANCE = 48;
    /** From further away nobody can read the sign, in blocks. */
    private static final float READABLE = 10.0F;
    private static final float PIXEL = 1.0F / 16.0F;
    /** Of the sign: how high its middle is, how far in front, and blocks for each pixel of a letter. */
    private static final float SIGN = 1.35F * PIXEL;
    private static final float FRONT = 8.45F * PIXEL;
    private static final float SCALE = 12.8F / 124.0F * PIXEL;
    /** Room for a line, in pixels of its letters. */
    private static final int ROOM = 100;
    private static final int LINE = 9;
    private static final int TEXT = 0x4C2E14;

    private final Font font;

    /** The game makes a new one whenever resources reload. */
    public MetalSkullRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
        SkullFigure.forget();
    }

    public static void startFrame() {
        SkullFigure.startFrame();
    }

    @Override
    public void render(MetalSkullBlockEntity block, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        MetalSkull skull = block.skull();
        SkullFigure figure = skull == null ? null : SkullFigure.of(skull.species());
        if (figure == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-block.getBlockState().getValue(MetalSkullBlock.FACING).toYRot()));
        if (isInView(figure.box(), pose.last())) {
            figure.draw(pose.last(), buffers, skull.metal(), light, true);
            Matrix4f place = pose.last().pose();
            // The camera is at 0, 0, 0.
            if (place.m30() * place.m30() + place.m31() * place.m31() + place.m32() * place.m32() < READABLE * READABLE) {
                pose.translate(0.0F, SIGN, FRONT);
                pose.scale(SCALE, -SCALE, SCALE);
                write(skull.species().getDescription(), -LINE, pose, buffers, light);
                write(skull.description(), 0, pose, buffers, light);
            }
        }
        pose.popPose();
    }

    /** Chunks are big, and most of what is in one is somewhere beside the screen. */
    private static boolean isInView(Bounds box, PoseStack.Pose pose) {
        Matrix4f view = new Matrix4f(RenderSystem.getProjectionMatrix()).mul(RenderSystem.getModelViewMatrix()).mul(pose.pose());
        return view.testAab(box.min().x, box.min().y, box.min().z, box.max().x, box.max().y, box.max().z);
    }

    private void write(Component line, int y, PoseStack pose, MultiBufferSource buffers, int light) {
        int width = font.width(line) - 1;
        float size = Math.min((float) ROOM / Math.max(width, 1), 1.0F);
        pose.pushPose();
        pose.scale(size, size, 1.0F);
        font.drawInBatch(line, -width / 2.0F, (y + (1.0F - size) * font.lineHeight / 2.0F) / size, TEXT, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
        pose.popPose();
    }

    /** Only antlers are bigger than the block, and can be in view when that is not. */
    @Override
    public boolean shouldRenderOffScreen(MetalSkullBlockEntity block) {
        return block.skull() != null && SkullFigure.isGiant(block.skull().species());
    }

    /** NeoForge asks for this instead, by overriding a method that does not exist here. It would only look at the block otherwise. */
    public AABB getRenderBoundingBox(BlockEntity block) {
        BlockPos pos = block.getBlockPos();
        SkullFigure figure = block instanceof MetalSkullBlockEntity one && one.skull() != null && SkullFigure.isGiant(one.skull().species()) ? SkullFigure.of(one.skull().species()) : null;
        if (figure == null) {
            return new AABB(pos);
        }
        Direction facing = block.getBlockState().getValue(MetalSkullBlock.FACING);
        Matrix4f turn = new Matrix4f().translation(pos.getX() + 0.5F, pos.getY(), pos.getZ() + 0.5F).rotate(Axis.YP.rotationDegrees(-facing.toYRot()));
        Vector3f one = turn.transformPosition(new Vector3f(figure.box().min()));
        Vector3f other = turn.transformPosition(new Vector3f(figure.box().max()));
        return new AABB(one.x, one.y, one.z, other.x, other.y, other.z);
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    // ---- as an item

    /** As an icon where things are flat, and as itself everywhere else. */
    public static void renderItem(@Nullable MetalSkull skull, ItemDisplayContext context, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (skull == null) {
            return;
        }
        if (context == ItemDisplayContext.GUI) {
            PoseStack.Pose last = pose.last();
            var buffer = buffers.getBuffer(RenderType.entityCutout(IconArt.skull(skull.species(), skull.metal())));
            for (int i = 0; i < 4; i++) {
                float x = i == 0 || i == 3 ? 0.0F : 1.0F;
                float y = i < 2 ? 0.0F : 1.0F;
                buffer.addVertex(last, x, y, 0.5F).setColor(-1).setUv(x, 1.0F - y).setOverlay(overlay).setLight(LightTexture.FULL_BRIGHT).setNormal(last, 0.0F, 0.0F, 1.0F);
            }
            return;
        }
        Minecraft.getInstance().getBlockRenderer().renderSingleBlock(ModBlocks.METAL_SKULL.get().defaultBlockState().setValue(MetalSkullBlock.FACING, Direction.SOUTH).setValue(MetalSkullBlock.METAL, skull.metal()), pose, buffers, light, overlay);
        SkullFigure figure = SkullFigure.of(skull.species());
        if (figure != null) {
            pose.pushPose();
            pose.translate(0.5F, 0.0F, 0.5F);
            figure.draw(pose.last(), buffers, skull.metal(), light, false);
            pose.popPose();
        }
    }
}
