package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;

/**
 * For things of light. Vanilla draws everything that is see-through from the back to the front, so one would see all insides of a model.
 * This one keeps the order it gets. When the front comes first, nothing behind it is drawn any more. The rest is vanilla's own, so shader packs know it.
 */
final class HologramRenderType extends RenderType {
    private HologramRenderType(RenderType like) {
        super("dinomod_hologram", like.format(), like.mode(), like.bufferSize(), false, false, () -> {
            like.setupRenderState();
            RenderSystem.depthMask(true);
        }, like::clearRenderState);
    }

    static RenderType of(ResourceLocation texture) {
        return new HologramRenderType(RenderType.entityTranslucentEmissive(texture, false));
    }
}
