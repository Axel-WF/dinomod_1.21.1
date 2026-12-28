package net.axelwf.dinomod.client.renderer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.PoseStack;
import java.io.IOException;
import java.io.Reader;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.client.model.BedrockGeometry;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Draws a species with its model, texture and animations from the resource packs, so all three reload with F3+T. */
public class DinosaurRenderer<T extends DinosaurEntity> extends MobRenderer<T, DinosaurModel<T>> {
    private final RegionTextures textures;
    /** For species with a net. */
    private final @Nullable SlingLayer<T> sling;
    /** For those that come in shoals. */
    private final @Nullable SkinSheet skins;

    /** @param overlays pictures over its skin that only show now and then, the lowest one first */
    public DinosaurRenderer(EntityRendererProvider.Context context, DinosaurSpecies species, float shadowRadius, Overlay... overlays) {
        this(context, species, shadowRadius, false, overlays);
    }

    /** @param shoals whether there are so many at once that each has to be cheap to draw. Then nothing on them can glow */
    public DinosaurRenderer(EntityRendererProvider.Context context, DinosaurSpecies species, float shadowRadius, boolean shoals, Overlay... overlays) {
        super(context, loadModel(context.getResourceManager(), species), shadowRadius);
        JsonObject geometry = read(context.getResourceManager(), DinosaurSpecies.geometryPath(species.name()));
        this.textures = RegionTextures.load(context.getResourceManager(), species.name(), DinosaurSpecies.texturePath(species.name()), DinosaurSpecies.regionMapPath(species.name()),
            species.palette()::uses, geometry);
        this.skins = shoals ? new SkinSheet(species.name(), textures) : null;
        if (skins == null) {
            textures.regions().forEach(region -> addLayer(new RegionLayer<>(this, region)));
        }
        addLayer(new HaloLayer<>(this, context.getEntityRenderDispatcher()));
        for (Overlay overlay : overlays) {
            addLayer(new OverlayLayer<>(this, species, overlay));
        }
        addLayer(new WoundLayer<>(this, WoundTextures.load(context.getResourceManager(), species, geometry)));
        if (species.wearsSaddle()) {
            addLayer(new SaddleLayer<>(this, BedrockGeometry.bake(read(context.getResourceManager(), DinosaurSpecies.saddleGeometryPath(species.name()))),
                DinoMod.id(DinosaurSpecies.saddleTexturePath(species.name())), findIfThere(context.getResourceManager(), DinosaurSpecies.saddleGlowPath(species.name()))));
        }
        addLayer(new MouthLayer<>(this, context.getItemInHandRenderer()));
        addLayer(new HaulLayer<>(this, context.getBlockRenderDispatcher()));
        addLayer(new JawsLayer<>(this, context.getEntityRenderDispatcher()));
        this.sling = findIfThere(context.getResourceManager(), DinosaurSpecies.netGeometryPath(species.name())) == null ? null
            : new SlingLayer<>(this, read(context.getResourceManager(), DinosaurSpecies.netGeometryPath(species.name())), DinoMod.id(DinosaurSpecies.netTexturePath(species.name())));
        if (sling != null) {
            addLayer(sling);
        }
    }

    private static <T extends DinosaurEntity> DinosaurModel<T> loadModel(ResourceManager resources, DinosaurSpecies species) {
        return new DinosaurModel<>(
            BedrockGeometry.bake(read(resources, DinosaurSpecies.geometryPath(species.name()))),
            species.skeleton(),
            AnimationSet.read(read(resources, DinosaurSpecies.animationPath(species.name())), species.skeleton()));
    }

    private static @Nullable ResourceLocation findIfThere(ResourceManager resources, String path) {
        ResourceLocation id = DinoMod.id(path);
        return resources.getResource(id).isPresent() ? id : null;
    }

    static JsonObject read(ResourceManager resources, String path) {
        ResourceLocation id = DinoMod.id(path);
        try (Reader reader = resources.openAsReader(id)) {
            return GsonHelper.parse(reader);
        } catch (IOException | JsonParseException e) {
            throw new IllegalStateException("Could not load " + id, e);
        }
    }

    /** Its whole look in one new picture. */
    NativeImage painting(DinosaurEntity dinosaur) {
        NativeImage plain = RegionTextures.pixels(textures.base());
        NativeImage image = new NativeImage(plain.getWidth(), plain.getHeight(), false);
        textures.paint(dinosaur, image, 0, 0);
        return image;
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return skins == null ? textures.base() : skins.texture();
    }

    @Override
    public void render(T entity, float yaw, float partialTick, PoseStack pose, MultiBufferSource buffers, int light) {
        Player host = entity.perching().host();
        if (host != null) {
            entity.perching().face(host);
        }
        if (sling != null) {
            sling.begin(pose);
        }
        if (skins != null) {
            model.dress(buffer -> skins.look(entity, buffer));
        }
        super.render(entity, yaw, partialTick, pose, buffers, light);
    }

    /** On a shoulder it is drawn where the player is drawn, no matter which of them has ticked first. */
    @Override
    public Vec3 getRenderOffset(T entity, float partialTick) {
        Player host = entity.perching().host();
        return host == null ? super.getRenderOffset(entity, partialTick) : entity.perching().place(host, partialTick)
            .subtract(Mth.lerp(partialTick, entity.xOld, entity.getX()), Mth.lerp(partialTick, entity.yOld, entity.getY()), Mth.lerp(partialTick, entity.zOld, entity.getZ()));
    }

    /** In first person nobody sees what sits right next to his own eyes. */
    @Override
    public boolean shouldRender(T entity, Frustum frustum, double x, double y, double z) {
        return !(entity.perching().isActive() && Minecraft.getInstance().options.getCameraType().isFirstPerson() && entity.perching().host() == Minecraft.getInstance().getCameraEntity())
            && super.shouldRender(entity, frustum, x, y, z);
    }

    /** Under the ground it casts none, or that would give it away. On a shoulder the player has one already. Nobody sees that of a small fish, but it would tear its shoal apart, see {@link SkinSheet}. */
    @Override
    protected float getShadowRadius(T entity) {
        return entity.hiding().isCovered() || entity.perching().isActive() || skins != null && entity.isDiving() ? 0.0F : super.getShadowRadius(entity);
    }

    /** Vanilla tips mobs over when they die, but this one may already be lying down. */
    @Override
    protected float getFlipDegrees(T entity) {
        return entity.isKnockedOut() ? 0.0F : super.getFlipDegrees(entity);
    }

    /** Where males and females look different, their names say what they are as well. */
    @Override
    protected void renderNameTag(T entity, Component name, PoseStack pose, MultiBufferSource buffers, int light, float partialTick) {
        super.renderNameTag(entity, entity.dimorphism().isVisible() ? Component.empty().append(name).append(entity.isFemale() ? " \u2640" : " \u2642") : name, pose, buffers, light, partialTick);
    }

    /** The crosshair rests on a part, never on the dinosaur itself. */
    @Override
    protected boolean shouldShowName(T entity) {
        return super.shouldShowName(entity)
            || entity.hasCustomName() && entityRenderDispatcher.crosshairPickEntity instanceof DinosaurPart part && part.dinosaur() == entity;
    }
}
