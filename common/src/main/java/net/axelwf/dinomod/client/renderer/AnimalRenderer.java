package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Map;
import java.util.stream.Collectors;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animal.AnimalSpecies;
import net.axelwf.dinomod.animal.RemadeAnimal;
import net.axelwf.dinomod.animal.Variant;
import net.axelwf.dinomod.animation.AnimationSet;
import net.axelwf.dinomod.client.model.BedrockGeometry;
import net.axelwf.dinomod.client.model.DinosaurModel;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.animal.Animal;

/** Draws a remade animal with one picture and nothing on top of it, so it costs about as much as one of vanilla's. */
public class AnimalRenderer<T extends Animal & RemadeAnimal> extends MobRenderer<T, DinosaurModel<T>> {
    private final Map<Variant, ResourceLocation> textures;
    private final ResourceLocation young;

    public AnimalRenderer(EntityRendererProvider.Context context, AnimalSpecies species, float shadowRadius) {
        super(context, new DinosaurModel<>(BedrockGeometry.bake(DinosaurRenderer.read(context.getResourceManager(), DinosaurSpecies.geometryPath(species.name()))), species.skeleton(),
            AnimationSet.read(DinosaurRenderer.read(context.getResourceManager(), DinosaurSpecies.animationPath(species.name())), species.skeleton())), shadowRadius);
        this.textures = species.variants().stream().collect(Collectors.toMap(variant -> variant, variant -> DinoMod.id(species.texture(variant))));
        this.young = DinoMod.id(species.youngTexture());
    }

    @Override
    public ResourceLocation getTextureLocation(T animal) {
        return animal.isBaby() ? young : textures.get(animal.body().variant());
    }

    @Override
    protected void scale(T animal, PoseStack pose, float partialTick) {
        float size = animal.getAgeScale();
        pose.scale(size, size, size);
    }
}
