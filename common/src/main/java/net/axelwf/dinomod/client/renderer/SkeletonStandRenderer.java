package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import net.axelwf.dinomod.zoo.Exhibit;
import net.axelwf.dinomod.zoo.SkeletonStandBlock;
import net.axelwf.dinomod.zoo.SkeletonStandBlockEntity;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;

/** Draws a {@link StandFigure} on each stand, and writes on the sign who it is. */
public final class SkeletonStandRenderer implements BlockEntityRenderer<SkeletonStandBlockEntity> {
    private static final int VIEW_DISTANCE = 128;
    private static final float PIXEL = 1.0F / 16.0F;
    /** From further away nobody can read it, in blocks. */
    private static final float READABLE = 20.0F;
    /** Blocks for each pixel of a letter. */
    private static final float SCALE = 0.006F;
    private static final int LINE = 10;
    private static final int TEXT = 0x2A1B0A;
    /** So far in front of the brass that it does not flicker. */
    private static final float FRONT = 0.05F * PIXEL;
    private static final Sign FLOOR = new Sign(3.9F * PIXEL, 6.6F * PIXEL, Axis.XP.rotationDegrees(-45.0F));
    private static final Sign CEILING = new Sign(10.1F * PIXEL, 7.0F * PIXEL, Axis.XP.rotationDegrees(22.5F));
    /** By side of the sign. */
    private static final Quaternionf[] FACING = new Quaternionf[4];

    static {
        Direction.Plane.HORIZONTAL.forEach(side -> FACING[side.get2DDataValue()] = Axis.YP.rotationDegrees(-side.toYRot()));
    }

    /** Counts the frames, see {@link StandFigure#isWanted}. */
    private static int frame;

    private final Font font;

    /** Where the middle of a sign is, in blocks from the middle of the bottom of the block, and how far it leans. */
    private record Sign(float height, float front, Quaternionf lean) {
    }

    /** The game makes a new one whenever resources reload. */
    public SkeletonStandRenderer(BlockEntityRendererProvider.Context context) {
        font = context.getFont();
        StandFigure.forgetModels();
    }

    public static void startFrame() {
        frame++;
    }

    static int frame() {
        return frame;
    }

    @Override
    public void render(SkeletonStandBlockEntity stand, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        StandFigure figure = figure(stand);
        if (figure == null) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(FACING[stand.getBlockState().getValue(SkeletonStandBlock.FACING).get2DDataValue()]);
        if (figure.isWanted(pose.last(), frame)) {
            figure.draw(pose, buffers, light);
            Matrix4f place = pose.last().pose();
            // The camera is at 0, 0, 0.
            if (place.m30() * place.m30() + place.m31() * place.m31() + place.m32() * place.m32() < READABLE * READABLE) {
                write(figure.sign(), stand.isHanging() ? CEILING : FLOOR, pose, buffers, light);
            }
        }
        pose.popPose();
    }

    private void write(List<StandFigure.Line> lines, Sign sign, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.translate(0.0F, sign.height(), sign.front());
        pose.mulPose(sign.lean());
        pose.translate(0.0F, 0.0F, FRONT);
        pose.scale(SCALE, -SCALE, SCALE);
        for (int i = 0; i < lines.size(); i++) {
            StandFigure.Line line = lines.get(i);
            pose.pushPose();
            pose.translate(0.0F, (i - lines.size() / 2.0F + 0.5F) * LINE, 0.0F);
            pose.scale(line.size(), line.size(), 1.0F);
            font.drawInBatch(line.text(), -line.width() / 2.0F, -font.lineHeight / 2.0F + 0.5F, TEXT, false, pose.last().pose(), buffers, Font.DisplayMode.POLYGON_OFFSET, 0, light);
            pose.popPose();
        }
    }

    /** Makes a new one if something has changed. Null if there is nobody. */
    private static @Nullable StandFigure figure(SkeletonStandBlockEntity stand) {
        if (stand.item().isEmpty() || stand.getLevel() == null) {
            return null;
        }
        if (stand.figure() instanceof StandFigure figure && !figure.isOutdated()) {
            return figure;
        }
        Exhibit exhibit = Exhibit.from(stand.item());
        StandFigure figure = exhibit == null ? null : StandFigure.of(exhibit, stand.isEmbalmed(), stand.pose(), stand.turn(), stand.isBehind(), stand.isHanging(), stand.getLevel());
        stand.setFigure(figure);
        return figure;
    }

    /** It is much bigger than its block, so it can be in view when that is not. */
    @Override
    public boolean shouldRenderOffScreen(SkeletonStandBlockEntity stand) {
        return true;
    }

    /** NeoForge asks for this instead, by overriding a method that does not exist here. It would only look at the block otherwise. */
    public AABB getRenderBoundingBox(BlockEntity block) {
        StandFigure figure = block instanceof SkeletonStandBlockEntity stand ? figure(stand) : null;
        return figure == null ? new AABB(block.getBlockPos()) : figure.worldBox(block.getBlockPos(), block.getBlockState().getValue(SkeletonStandBlock.FACING));
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }
}
