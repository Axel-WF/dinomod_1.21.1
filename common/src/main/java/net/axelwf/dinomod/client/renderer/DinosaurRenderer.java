package net.axelwf.dinomod.client.renderer;

import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import java.io.IOException;
import java.io.Reader;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.client.model.BedrockGeometry;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.GsonHelper;

/** Draws a species with its model, texture and animations from the resource packs, so all three reload with F3+T. */
public class DinosaurRenderer<T extends DinosaurEntity> extends MobRenderer<T, DinosaurModel<T>> {
    private final RegionTextures textures;

    public DinosaurRenderer(EntityRendererProvider.Context context, DinosaurSpecies species, float shadowRadius) {
        super(context, loadModel(context.getResourceManager(), species), shadowRadius);
        JsonObject geometry = read(context.getResourceManager(), DinosaurSpecies.geometryPath(species.name()));
        this.textures = RegionTextures.load(context.getResourceManager(), species.name(), DinosaurSpecies.texturePath(species.name()), DinosaurSpecies.regionMapPath(species.name()),
            species.palette()::uses, geometry);
        textures.regions().forEach(region -> addLayer(new RegionLayer<>(this, region)));
        addLayer(new WoundLayer<>(this, WoundTextures.load(context.getResourceManager(), species, geometry)));
        addLayer(new SaddleLayer<>(this, BedrockGeometry.bake(read(context.getResourceManager(), DinosaurSpecies.saddleGeometryPath(species.name()))),
            DinoMod.id(DinosaurSpecies.saddleTexturePath(species.name()))));
    }

    private static <T extends DinosaurEntity> DinosaurModel<T> loadModel(ResourceManager resources, DinosaurSpecies species) {
        return new DinosaurModel<>(
            BedrockGeometry.bake(read(resources, DinosaurSpecies.geometryPath(species.name()))),
            species.skeleton(),
            AnimationSet.read(read(resources, DinosaurSpecies.animationPath(species.name())), species.skeleton()));
    }

    static JsonObject read(ResourceManager resources, String path) {
        ResourceLocation id = DinoMod.id(path);
        try (Reader reader = resources.openAsReader(id)) {
            return GsonHelper.parse(reader);
        } catch (IOException | JsonParseException e) {
            throw new IllegalStateException("Could not load " + id, e);
        }
    }

    @Override
    public ResourceLocation getTextureLocation(T entity) {
        return textures.base();
    }

    /** Vanilla tips mobs over when they die, but this one may already be lying down. */
    @Override
    protected float getFlipDegrees(T entity) {
        return entity.isKnockedOut() ? 0.0F : super.getFlipDegrees(entity);
    }

    /** The crosshair rests on a part, never on the dinosaur itself. */
    @Override
    protected boolean shouldShowName(T entity) {
        return super.shouldShowName(entity)
            || entity.hasCustomName() && entityRenderDispatcher.crosshairPickEntity instanceof DinosaurPart part && part.dinosaur() == entity;
    }
}
