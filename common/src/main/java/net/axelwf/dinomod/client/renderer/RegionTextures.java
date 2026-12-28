package net.axelwf.dinomod.client.renderer;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.IntPredicate;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.ColorPalette;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.util.FastColor;
import net.minecraft.util.GsonHelper;

/**
 * Splits a painted texture into one that keeps its colors, and one per color region that only keeps the shading,
 * so the game can give it any color. The region map says what belongs where.
 *
 * @param base everything outside the regions, like the inside of the mouth
 */
record RegionTextures(ResourceLocation base, List<Region> regions) {
    /** What each region looks like in the region map, from 1. */
    private static final int[] MAP_COLORS = {0xFF0000, 0x00FF00, 0x0000FF, 0xFFFF00, 0xFF00FF, 0x00FFFF};
    /** Share of a region that may be lighter than its color, so single light pixels do not darken everything else. */
    private static final float HIGHLIGHTS = 0.02F;

    /** @param bones the ones it covers any part of */
    record Region(int number, ResourceLocation texture, Set<String> bones) {
    }

    /**
     * @param name unique among everything with regions
     * @param uses whether it has this region, from 1
     */
    static RegionTextures load(ResourceManager resources, String name, String texturePath, String regionMapPath, IntPredicate uses, JsonObject geometryFile) {
        try (NativeImage painting = read(resources, texturePath); NativeImage map = read(resources, regionMapPath)) {
            if (map.getWidth() != painting.getWidth() || map.getHeight() != painting.getHeight()) {
                throw new IllegalStateException("The region map of " + name + " has to be as big as its texture");
            }
            byte[] numbers = numbers(map, uses);
            List<Region> regions = new ArrayList<>();
            for (int region = 1; region <= ColorPalette.REGIONS; region++) {
                int number = region;
                Set<String> bones = uses.test(number) ? bones(geometryFile, painting.getWidth(), pixel -> numbers[pixel] == number) : Set.of();
                if (!bones.isEmpty()) {
                    regions.add(new Region(number, register(name + "/region_" + number, shading(painting, numbers, number)), bones));
                }
            }
            return new RegionTextures(register(name + "/base", cutOut(painting, numbers, 0)), regions);
        } catch (IOException e) {
            throw new IllegalStateException("Could not load the textures of " + name, e);
        }
    }

    static NativeImage read(ResourceManager resources, String path) throws IOException {
        try (InputStream stream = resources.open(DinoMod.id(path))) {
            return NativeImage.read(stream);
        }
    }

    static ResourceLocation register(String name, NativeImage image) {
        ResourceLocation id = DinoMod.id("dynamic/entity/" + name);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(image));
        return id;
    }

    static NativeImage pixels(ResourceLocation texture) {
        return ((DynamicTexture) Minecraft.getInstance().getTextureManager().getTexture(texture)).getPixels();
    }

    /** Paints the whole look of this one into a picture, with its colors already in it. */
    void paint(DinosaurEntity dinosaur, NativeImage image, int left, int top) {
        NativeImage plain = pixels(base);
        int width = plain.getWidth();
        int height = plain.getHeight();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setPixelRGBA(left + x, top + y, plain.getPixelRGBA(x, y));
            }
        }
        for (Region region : regions) {
            NativeImage shading = pixels(region.texture());
            int color = dinosaur.color(region.number()).rgb();
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int pixel = shading.getPixelRGBA(x, y);
                    int alpha = FastColor.ABGR32.alpha(pixel);
                    if (alpha != 0) {
                        int light = FastColor.ABGR32.red(pixel);
                        image.setPixelRGBA(left + x, top + y, FastColor.ABGR32.color(alpha, FastColor.ARGB32.blue(color) * light / 255, FastColor.ARGB32.green(color) * light / 255, FastColor.ARGB32.red(color) * light / 255));
                    }
                }
            }
        }
    }

    /** The region of every pixel, or 0. */
    private static byte[] numbers(NativeImage map, IntPredicate uses) {
        byte[] numbers = new byte[map.getWidth() * map.getHeight()];
        for (int i = 0; i < numbers.length; i++) {
            int pixel = map.getPixelRGBA(i % map.getWidth(), i / map.getWidth());
            if (FastColor.ABGR32.alpha(pixel) == 0) {
                continue;
            }
            int rgb = FastColor.ABGR32.red(pixel) << 16 | FastColor.ABGR32.green(pixel) << 8 | FastColor.ABGR32.blue(pixel);
            for (int region = 1; region <= MAP_COLORS.length; region++) {
                if (rgb == MAP_COLORS[region - 1] && uses.test(region)) {
                    numbers[i] = (byte) region;
                }
            }
        }
        return numbers;
    }

    private static NativeImage cutOut(NativeImage painting, byte[] numbers, int number) {
        int width = painting.getWidth();
        NativeImage image = new NativeImage(width, painting.getHeight(), true);
        for (int i = 0; i < numbers.length; i++) {
            if (numbers[i] == number) {
                image.setPixelRGBA(i % width, i / width, painting.getPixelRGBA(i % width, i / width));
            }
        }
        return image;
    }

    /** Turns a region into greys, with its lightest parts white. */
    private static NativeImage shading(NativeImage painting, byte[] numbers, int number) {
        NativeImage image = cutOut(painting, numbers, number);
        int width = image.getWidth();
        int[] counts = new int[256];
        int total = 0;
        for (int i = 0; i < numbers.length; i++) {
            int pixel = image.getPixelRGBA(i % width, i / width);
            if (FastColor.ABGR32.alpha(pixel) != 0) {
                counts[lightness(pixel)]++;
                total++;
            }
        }
        int white = 255;
        for (int lighter = counts[white]; white > 1 && lighter <= total * HIGHLIGHTS; lighter += counts[white]) {
            white--;
        }
        for (int i = 0; i < numbers.length; i++) {
            int pixel = image.getPixelRGBA(i % width, i / width);
            int alpha = FastColor.ABGR32.alpha(pixel);
            if (alpha != 0) {
                int grey = Math.min(lightness(pixel) * 255 / white, 255);
                image.setPixelRGBA(i % width, i / width, FastColor.ABGR32.color(alpha, grey, grey, grey));
            }
        }
        return image;
    }

    static int lightness(int pixel) {
        return (FastColor.ABGR32.red(pixel) * 299 + FastColor.ABGR32.green(pixel) * 587 + FastColor.ABGR32.blue(pixel) * 114) / 1000;
    }

    /**
     * The bones whose part of a texture has any pixel worth drawing. The others can be left out.
     *
     * @param width of the texture
     * @param pixels takes the position of a pixel, counted row by row
     */
    static Set<String> bones(JsonObject geometryFile, int width, IntPredicate pixels) {
        JsonObject geometry = GsonHelper.convertToJsonObject(GsonHelper.getAsJsonArray(geometryFile, "minecraft:geometry").get(0), "geometry");
        int scale = width / GsonHelper.getAsInt(GsonHelper.getAsJsonObject(geometry, "description"), "texture_width");
        Set<String> bones = new HashSet<>();
        for (JsonElement bone : GsonHelper.getAsJsonArray(geometry, "bones")) {
            for (JsonElement cube : GsonHelper.getAsJsonArray(bone.getAsJsonObject(), "cubes", new JsonArray())) {
                JsonArray uv = GsonHelper.getAsJsonArray(cube.getAsJsonObject(), "uv");
                JsonArray size = GsonHelper.getAsJsonArray(cube.getAsJsonObject(), "size");
                int left = uv.get(0).getAsInt() * scale;
                int top = uv.get(1).getAsInt() * scale;
                int right = left + 2 * (size.get(0).getAsInt() + size.get(2).getAsInt()) * scale;
                int bottom = top + (size.get(1).getAsInt() + size.get(2).getAsInt()) * scale;
                if (contains(pixels, width, left, top, right, bottom)) {
                    bones.add(GsonHelper.getAsString(bone.getAsJsonObject(), "name"));
                    break;
                }
            }
        }
        return bones;
    }

    private static boolean contains(IntPredicate pixels, int width, int left, int top, int right, int bottom) {
        for (int y = top; y < bottom; y++) {
            for (int x = left; x < right; x++) {
                if (pixels.test(y * width + x)) {
                    return true;
                }
            }
        }
        return false;
    }
}
