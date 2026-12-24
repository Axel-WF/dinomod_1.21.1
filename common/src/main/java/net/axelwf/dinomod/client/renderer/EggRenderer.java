package net.axelwf.dinomod.client.renderer;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.EnumMap;
import java.util.Map;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.model.BedrockGeometry;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.egg.EggBlockEntity;
import net.axelwf.dinomod.egg.EggTraits;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;

/** Draws an egg on the ground in the colors of its baby, with frost, cracks and moss when something is wrong. */
public final class EggRenderer implements BlockEntityRenderer<EggBlockEntity> {
    private static final int WHITE = 0xFFFFFF;
    /** Even the first sign is easy to see. */
    private static final float FAINTEST = 0.35F;
    /** How far it rocks before it hatches, in degrees, and how often it does. */
    private static final float ROCKING = 7.0F;
    private static final float MAX_CROOKED = 15.0F;

    private final Map<EggTraits.Size, Model> models = new EnumMap<>(EggTraits.Size.class);

    /** The game makes a new one whenever resources reload. */
    public EggRenderer(BlockEntityRendererProvider.Context context) {
        ResourceManager resources = Minecraft.getInstance().getResourceManager();
        for (EggTraits.Size size : EggTraits.Size.values()) {
            models.put(size, Model.load(resources, "egg_" + size.getSerializedName()));
        }
    }

    @Override
    public void render(EggBlockEntity block, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        DinosaurEgg egg = block.egg();
        if (egg == null) {
            return;
        }
        Model model = models.get(egg.traits().size());
        pose.pushPose();
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(yaw(Mth.getSeed(block.getBlockPos()))));
        if (block.isRestless() && block.getLevel() != null) {
            float time = block.getLevel().getGameTime() % 60L + partialTick;
            pose.mulPose(Axis.ZP.rotationDegrees(ROCKING * Mth.sin(time * 1.2F) * Math.max(1.0F - time / 20.0F, 0.0F)));
        }
        float size = egg.drawnSize();
        pose.scale(-size, -size, size);
        // Models of creatures hang from 24 pixels above the ground.
        pose.translate(0.0F, -1.5F, 0.0F);
        if (block.hasStraw()) {
            model.straw().render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(model.textures().base())), light, overlay);
        }
        for (RegionTextures.Region region : model.textures().regions()) {
            model.shell().render(pose, buffers.getBuffer(RenderType.entityCutoutNoCull(region.texture())), light, overlay, FastColor.ARGB32.opaque(egg.shellColor(region.number()).rgb()));
        }
        sign(model, model.frost(), block.frost(), pose, buffers, light, overlay);
        sign(model, model.cracks(), block.cracks(), pose, buffers, light, overlay);
        sign(model, model.moss(), block.moss(), pose, buffers, light, overlay);
        pose.popPose();
    }

    /** Any side to the front, and a bit crooked. Not more, because it looks flat over its corners. */
    private static float yaw(long seed) {
        return 90.0F * (seed & 3L) + ((seed >> 2 & 15L) / 7.5F - 1.0F) * MAX_CROOKED;
    }

    private static void sign(Model model, ResourceLocation texture, float strength, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (strength > 0.0F) {
            int alpha = Mth.floor(Mth.lerp(strength, FAINTEST, 1.0F) * 255.0F);
            model.shell().render(pose, buffers.getBuffer(RenderType.entityTranslucent(texture)), light, overlay, FastColor.ARGB32.color(alpha, WHITE));
        }
    }

    private record Model(ModelPart shell, ModelPart straw, RegionTextures textures, ResourceLocation frost, ResourceLocation cracks, ResourceLocation moss) {
        private static Model load(ResourceManager resources, String name) {
            JsonObject geometry = DinosaurRenderer.read(resources, "geo/block/" + name + ".geo.json");
            ModelPart model = BedrockGeometry.bake(geometry);
            String texture = "textures/block/" + name;
            return new Model(model.getChild("egg"), model.getChild("straw"),
                RegionTextures.load(resources, name, texture + ".png", texture + "_regions.png", region -> region <= DinosaurEgg.SHELL_REGIONS, geometry),
                DinoMod.id(texture + "_frost.png"), DinoMod.id(texture + "_cracks.png"), DinoMod.id(texture + "_moss.png"));
        }
    }
}
