package net.axelwf.dinomod.client.renderer;

import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.projectile.TranquilizerArrow;
import net.minecraft.client.renderer.entity.ArrowRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public class TranquilizerArrowRenderer extends ArrowRenderer<TranquilizerArrow> {
    private static final ResourceLocation TEXTURE = DinoMod.id("textures/entity/projectiles/tranquilizer_arrow.png");

    public TranquilizerArrowRenderer(EntityRendererProvider.Context context) {
        super(context);
    }

    @Override
    public ResourceLocation getTextureLocation(TranquilizerArrow entity) {
        return TEXTURE;
    }
}
