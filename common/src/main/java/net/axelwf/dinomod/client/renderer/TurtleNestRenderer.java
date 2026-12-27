package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.List;
import java.util.stream.IntStream;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.model.BedrockGeometry;
import net.axelwf.dinomod.nest.TurtleNestBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/** Draws the nest of a turtle around the corner where its four blocks meet, with as much sand as there still is, and the eggs that somebody can take. */
public final class TurtleNestRenderer implements BlockEntityRenderer<TurtleNestBlockEntity> {
    private static final int VIEW_DISTANCE = 96;
    private static final int LAYERS = 3;
    /** Eggs lie around crooked: degrees for each block to the side, and how far they lean. */
    private static final double TURN = 130.0;
    private static final float LEAN = 14.0F;
    private static final ResourceLocation TEXTURE = DinoMod.id("textures/block/turtle_nest.png");
    private static final ResourceLocation RED_TEXTURE = DinoMod.id("textures/block/turtle_nest_red.png");

    private final ModelPart nest;
    private final ModelPart eggs;
    /** The last one is on top. */
    private final List<ModelPart> sand;
    private final EggRenderer.Shells shells;

    /** The game makes a new one whenever resources reload. */
    public TurtleNestRenderer(BlockEntityRendererProvider.Context context) {
        nest = BedrockGeometry.bake(DinosaurRenderer.read(Minecraft.getInstance().getResourceManager(), "geo/block/turtle_nest.geo.json")).getChild("nest");
        eggs = nest.getChild("eggs");
        sand = IntStream.rangeClosed(1, LAYERS).mapToObj(layer -> nest.getChild("sand_" + layer)).toList();
        shells = EggRenderer.Shells.load(Minecraft.getInstance().getResourceManager(), "turtle_nest/");
    }

    @Override
    public void render(TurtleNestBlockEntity block, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int brushed = block.brushed();
        pose.pushPose();
        pose.translate(1.0F, 0.0F, 1.0F);
        pose.scale(-1.0F, -1.0F, 1.0F);
        // Models of creatures hang from 24 pixels above the ground.
        pose.translate(0.0F, -1.5F, 0.0F);
        for (int layer = 0; layer < LAYERS; layer++) {
            sand.get(layer).visible = layer < LAYERS - brushed;
        }
        eggs.visible = block.isFull() && brushed > 0;
        nest.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(block.isRed() ? RED_TEXTURE : TEXTURE)), light, overlay);
        pose.popPose();
        if (brushed == LAYERS) {
            block.eggs((egg, place) -> {
                pose.pushPose();
                pose.translate(place.x, place.y, place.z);
                pose.mulPose(Axis.YP.rotationDegrees((float) (place.x * TURN)));
                pose.mulPose(Axis.ZP.rotationDegrees(LEAN));
                shells.render(egg, pose, buffers, light, overlay);
                pose.popPose();
            });
        }
    }

    /** It is bigger than its block, so it can be in view when that is not. */
    @Override
    public boolean shouldRenderOffScreen(TurtleNestBlockEntity nest) {
        return true;
    }

    /** NeoForge asks for this instead, see {@link NestRenderer}. */
    public AABB getRenderBoundingBox(BlockEntity nest) {
        return new AABB(nest.getBlockPos()).expandTowards(1.0, 0.0, 1.0).inflate(0.2);
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }
}
