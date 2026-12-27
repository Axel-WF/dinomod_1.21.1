package net.axelwf.dinomod.client.particle;

import net.axelwf.dinomod.DinoMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;

/** Pictures from {@code textures/particle}. Architectury cannot register particles on Fabric, and those that only the client makes need no type anyway. */
final class WaterSprites {
    private WaterSprites() {
    }

    static TextureAtlasSprite get(String name) {
        return ((TextureAtlas) Minecraft.getInstance().getTextureManager().getTexture(TextureAtlas.LOCATION_PARTICLES)).getSprite(DinoMod.id(name));
    }
}
