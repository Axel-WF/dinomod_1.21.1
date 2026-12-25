package net.axelwf.dinomod.client;

import com.mojang.blaze3d.systems.RenderSystem;
import net.axelwf.dinomod.DinoMod;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.material.FogType;

/** Thick fog at the bottom of the misty valley. The mountains around it are clear. */
public final class MistyValleyFog {
    private static final ResourceKey<Biome> VALLEY = ResourceKey.create(Registries.BIOME, DinoMod.id("misty_valley"));
    /** How far one can see in it, in blocks. */
    private static final float SIGHT = 80.0F;
    private static final double CLEAR_ABOVE = 150.0;
    private static final double THICK_BELOW = 95.0;
    /** How far around the camera it looks for the valley, so that the fog does not end at a line. */
    private static final int EDGE = 12;
    private static final float CHANGE_PER_FRAME = 0.02F;

    private static float thickness;

    private MistyValleyFog() {
    }

    public static void apply(Camera camera) {
        Level level = Minecraft.getInstance().level;
        if (level == null || camera.getFluidInCamera() != FogType.NONE) {
            return;
        }
        BlockPos middle = camera.getBlockPosition();
        int inside = 0;
        for (int x = -EDGE; x <= EDGE; x += EDGE) {
            for (int z = -EDGE; z <= EDGE; z += EDGE) {
                inside += level.getBiome(middle.offset(x, 0, z)).is(VALLEY) ? 1 : 0;
            }
        }
        float wanted = inside / 9.0F * (float) Math.clamp((CLEAR_ABOVE - camera.getPosition().y) / (CLEAR_ABOVE - THICK_BELOW), 0.0, 1.0);
        thickness = Mth.lerp(CHANGE_PER_FRAME, thickness, wanted);
        if (thickness > 0.01F && RenderSystem.getShaderFogEnd() > SIGHT) {
            RenderSystem.setShaderFogStart(Mth.lerp(thickness, RenderSystem.getShaderFogStart(), 0.0F));
            RenderSystem.setShaderFogEnd(Mth.lerp(Mth.sqrt(thickness), RenderSystem.getShaderFogEnd(), SIGHT));
        }
    }
}
