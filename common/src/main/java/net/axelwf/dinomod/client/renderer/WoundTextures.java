package net.axelwf.dinomod.client.renderer;

import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.util.Set;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import org.jetbrains.annotations.Nullable;

/**
 * Everything that shows on a species as it loses health, in {@link #STAGES} steps that each add to the one before.
 * One picture holds all of them: the more opaque a pixel is, the earlier it shows.
 */
final class WoundTextures {
    private static final int STAGES = 8;
    /** How much less opaque the pixels of each later step are. Those of the first are fully opaque. */
    private static final int ALPHA_STEP = 24;

    private final String species;
    private final JsonObject geometryFile;
    private final int width;
    /** Row by row, like in the picture. */
    private final int[] pixels;
    /** Made when they are needed for the first time, because most dinosaurs are fine. */
    private final Stage[] stages = new Stage[STAGES];

    /** @param bones the ones it covers any part of */
    record Stage(ResourceLocation texture, Set<String> bones) {
    }

    private WoundTextures(String species, JsonObject geometryFile, NativeImage map) {
        this.species = species;
        this.geometryFile = geometryFile;
        this.width = map.getWidth();
        this.pixels = new int[width * map.getHeight()];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = map.getPixelRGBA(i % width, i / width);
        }
    }

    static WoundTextures load(ResourceManager resources, DinosaurSpecies species, JsonObject geometryFile) {
        try (NativeImage map = RegionTextures.read(resources, DinosaurSpecies.woundMapPath(species.name()))) {
            return new WoundTextures(species.name(), geometryFile, map);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load the wounds of " + species.name(), e);
        }
    }

    /**
     * What to draw, or null while it is nearly unhurt.
     *
     * @param damage share of its health it has lost
     */
    @Nullable Stage at(float damage) {
        int number = Math.min((int) (damage * (STAGES + 1)), STAGES);
        if (number <= 0) {
            return null;
        }
        if (stages[number - 1] == null) {
            stages[number - 1] = create(number);
        }
        return stages[number - 1];
    }

    private Stage create(int number) {
        NativeImage image = new NativeImage(width, pixels.length / width, true);
        for (int i = 0; i < pixels.length; i++) {
            if (shows(pixels[i], number)) {
                image.setPixelRGBA(i % width, i / width, pixels[i] | 0xFF000000);
            }
        }
        return new Stage(RegionTextures.register(species + "/wounds_" + number, image),
            RegionTextures.bones(geometryFile, width, pixel -> shows(pixels[pixel], number)));
    }

    private static boolean shows(int pixel, int stage) {
        int alpha = FastColor.ABGR32.alpha(pixel);
        return alpha > 0 && alpha >= 255 - ALPHA_STEP * (stage - 1);
    }
}
