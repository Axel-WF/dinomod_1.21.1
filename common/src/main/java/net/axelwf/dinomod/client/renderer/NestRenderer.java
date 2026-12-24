package net.axelwf.dinomod.client.renderer;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.stream.IntStream;
import net.axelwf.dinomod.client.model.BedrockGeometry;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.nest.NestBlock;
import net.axelwf.dinomod.nest.NestBlockEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.AABB;

/** Draws a whole nest, its eggs in the colors of their babies, and what its family left lying around. */
public final class NestRenderer implements BlockEntityRenderer<NestBlockEntity> {
    private static final int VIEW_DISTANCE = 128;
    /** More than half of the biggest one with everything around it, in blocks. */
    private static final double REACH = 5.0;

    private final Map<EggTraits.Size, Model> models = new EnumMap<>(EggTraits.Size.class);

    /** The game makes a new one whenever resources reload. */
    public NestRenderer(BlockEntityRendererProvider.Context context) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        for (EggTraits.Size size : EggTraits.Size.values()) {
            models.put(size, Model.load(resources, "nest_" + size.getSerializedName()));
        }
    }

    @Override
    public void render(NestBlockEntity block, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!(block.getBlockState().getBlock() instanceof NestBlock nest)) {
            return;
        }
        Model model = models.get(nest.size());
        DinosaurSpecies species = block.species() == null ? null : DinosaurSpecies.of(block.species());
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(block.yaw()));
        pose.scale(-1.0F, -1.0F, 1.0F);
        // Models of creatures hang from 24 pixels above the ground.
        pose.translate(0.0F, -1.5F, 0.0F);
        // A new nest has nothing lying around.
        model.shells().visible = false;
        model.eggs().visible = false;
        model.meal().visible = species != null && !species.diet().grazes();
        model.nest().render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(model.textures().base())), light, overlay);
        model.shells().visible = true;
        model.eggs().visible = true;
        model.nest().translateAndRotate(pose);
        if (species != null) {
            renderShell(model, model.shells(), DinosaurEgg.plain(block.species()), pose, buffers, light, overlay);
        }
        model.eggs().translateAndRotate(pose);
        for (int spot = 0; spot < NestBlockEntity.MOST_EGGS; spot++) {
            DinosaurEgg egg = block.egg(spot);
            if (egg != null) {
                ModelPart part = model.egg().get(spot);
                part.xScale = part.yScale = part.zScale = egg.drawnSize();
                renderShell(model, part, egg, pose, buffers, light, overlay);
            }
        }
        pose.popPose();
    }

    private static void renderShell(Model model, ModelPart part, DinosaurEgg egg, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        for (RegionTextures.Region region : model.textures().regions()) {
            part.render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(region.texture())), light, overlay, FastColor.ARGB32.opaque(egg.shellColor(region.number()).rgb()));
        }
    }

    /** It is much bigger than its block, so it can be in view when that is not. */
    @Override
    public boolean shouldRenderOffScreen(NestBlockEntity nest) {
        return true;
    }

    /** NeoForge asks for this instead, by overriding a method that does not exist here. It would only look at the block otherwise. */
    public AABB getRenderBoundingBox(BlockEntity nest) {
        return new AABB(nest.getBlockPos()).inflate(REACH);
    }

    @Override
    public int getViewDistance() {
        return VIEW_DISTANCE;
    }

    private record Model(ModelPart nest, ModelPart shells, ModelPart meal, ModelPart eggs, List<ModelPart> egg, RegionTextures textures) {
        private static Model load(ResourceManager resources, String name) {
            JsonObject geometry = DinosaurRenderer.read(resources, "geo/block/" + name + ".geo.json");
            ModelPart nest = BedrockGeometry.bake(geometry).getChild("nest");
            ModelPart eggs = nest.getChild("eggs");
            String texture = "textures/block/" + name;
            return new Model(nest, nest.getChild("shells"), nest.getChild("meal"), eggs, IntStream.rangeClosed(1, NestBlockEntity.MOST_EGGS).mapToObj(spot -> eggs.getChild("egg_" + spot)).toList(),
                RegionTextures.load(resources, name, texture + ".png", texture + "_regions.png", region -> region <= DinosaurEgg.SHELL_REGIONS, geometry));
        }
    }
}
