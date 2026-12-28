package net.axelwf.dinomod.client.compendium;

import com.mojang.blaze3d.platform.NativeImage;
import java.io.IOException;
import java.io.InputStream;
import java.util.HashMap;
import java.util.Map;
import java.util.function.UnaryOperator;
import net.axelwf.dinomod.DinoMod;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/** Makes other icons out of those that every species has already, so a new one needs none of its own: skulls out of its fossil, and shapes and sketches out of any item. */
public final class IconArt {
    static final int SIZE = 16;
    /** How lit bone is in the icons of fossils, and what that becomes in each metal: light, middle, shade, dark, teeth, holes. The first set is for bones, the others for what is left of insects. */
    private static final int[][] BONES = {
        {0xFFFAE4, 0xECDEB8, 0xCEB88C, 0xA48862, 0xFFFFF6, 0x2C201C},
        {0x886242, 0x62402A, 0x503222, 0x3C241A, 0xECDEB4, 0x1E1412},
        {0x783E1A, 0x4A2010, 0x30140C, 0x240E0A, 0x783E1A, 0x1E0C08}};
    private static final int[][] METALS = {
        {0xFFC0A0, 0xE58A68, 0xC4674A, 0x93452F, 0xFFC0A0, 0x5A271A},
        {0xEEF3F4, 0xBCC6CC, 0x929DA6, 0x69737D, 0xEEF3F4, 0x3F4751},
        {0xFFF9B0, 0xFCD840, 0xE3A322, 0xB2701A, 0xFFF9B0, 0x70400F}};
    /** The base of a skull, with its sign of brass. */
    private static final String[] BASE = {".lmmmmmmmmmmmmc.", "lmcbbbbbbbbbbcdd", "lmcyoyoooyoyycdd", ".cddddddddddddd."};
    private static final Map<Character, Integer> BASE_COLORS = Map.of('l', 0x70727A, 'm', 0x585A62, 'c', 0x43444C, 'd', 0x303138, 'b', 0xFBE7A0, 'y', 0xD9A848, 'o', 0x6A4418);
    private static final int SKULL_HEIGHT = SIZE - BASE.length;
    private static final int[] PENCIL = {0x8B7A62, 0xB3A07C, 0xCBB88E};
    /** From here on a line inside is worth drawing. */
    private static final int STRONG = 70;
    private static final int WHITE = 0xFFFFFFFF;

    private static final Map<ResourceLocation, ResourceLocation> MADE = new HashMap<>();

    private IconArt() {
    }

    /** Has to be called when resources reload. */
    static void forget() {
        MADE.values().forEach(Minecraft.getInstance().getTextureManager()::release);
        MADE.clear();
    }

    private static ResourceLocation make(String kind, String source, UnaryOperator<NativeImage> art) {
        return MADE.computeIfAbsent(DinoMod.id("dynamic/icon/" + kind + "/" + source), id -> {
            try (InputStream stream = Minecraft.getInstance().getResourceManager().open(DinoMod.id("textures/item/" + source + ".png")); NativeImage icon = NativeImage.read(stream)) {
                DynamicTexture texture = new DynamicTexture(art.apply(icon));
                texture.setFilter(false, false);
                Minecraft.getInstance().getTextureManager().register(id, texture);
                return id;
            } catch (IOException problem) {
                throw new IllegalStateException("Could not read the icon of " + source, problem);
            }
        });
    }

    private static String name(Item item) {
        return BuiltInRegistries.ITEM.getKey(item).getPath();
    }

    private static int opaque(int rgb) {
        return FastColor.ABGR32.color(255, rgb & 0xFF, rgb >> 8 & 0xFF, rgb >> 16);
    }

    private static boolean isSolid(NativeImage image, int x, int y) {
        return x >= 0 && y >= 0 && x < SIZE && y < SIZE && FastColor.ABGR32.alpha(image.getPixelRGBA(x, y)) > 0;
    }

    /** Only the shape of one of our items, in white. */
    static ResourceLocation shape(Item item) {
        return make("shape", name(item), IconArt::shape);
    }

    private static NativeImage shape(NativeImage icon) {
        NativeImage shape = new NativeImage(SIZE, SIZE, true);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (isSolid(icon, x, y)) {
                    shape.setPixelRGBA(x, y, WHITE);
                }
            }
        }
        return shape;
    }

    /** One of our items in pencil: its outline, the strongest lines inside, and a few strokes for the shadow. */
    static ResourceLocation sketch(Item item) {
        return make("sketch", name(item), icon -> sketch(icon, name(item).hashCode()));
    }

    private static NativeImage sketch(NativeImage icon, int seed) {
        NativeImage sketch = new NativeImage(SIZE, SIZE, true);
        RandomSource random = RandomSource.create(seed);
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                if (!isSolid(icon, x, y)) {
                    continue;
                }
                if (!isInside(icon, x, y)) {
                    // Now and then the pencil was pressed less.
                    sketch.setPixelRGBA(x, y, opaque(PENCIL[random.nextInt(7) == 0 ? 1 : 0]));
                } else if (isInside(icon, x - 1, y) && isInside(icon, x, y - 1) && Math.abs(light(icon, x, y) - light(icon, x - 1, y)) + Math.abs(light(icon, x, y) - light(icon, x, y - 1)) > STRONG) {
                    sketch.setPixelRGBA(x, y, opaque(PENCIL[1]));
                } else if ((x + y + 2) % 3 == 0 && x + y > SIZE + 1) {
                    sketch.setPixelRGBA(x, y, opaque(PENCIL[2]));
                }
            }
        }
        return sketch;
    }

    private static boolean isInside(NativeImage icon, int x, int y) {
        return isSolid(icon, x, y) && isSolid(icon, x - 1, y) && isSolid(icon, x + 1, y) && isSolid(icon, x, y - 1) && isSolid(icon, x, y + 1);
    }

    private static int light(NativeImage icon, int x, int y) {
        int pixel = icon.getPixelRGBA(x, y);
        return (FastColor.ABGR32.red(pixel) * 299 + FastColor.ABGR32.green(pixel) * 587 + FastColor.ABGR32.blue(pixel) * 114) / 1000;
    }

    /** @param metal 1 for copper, 2 for silver, 3 for gold */
    public static ResourceLocation skull(EntityType<?> species, int metal) {
        return make("skull_" + metal, fossil(species), icon -> skull(icon, METALS[metal - 1]));
    }

    /** The shape of a skull that nobody has yet, in white. */
    static ResourceLocation skullShape(EntityType<?> species) {
        return make("skull_shape", fossil(species), icon -> {
            try (NativeImage skull = skull(icon, METALS[0])) {
                return shape(skull);
            }
        });
    }

    private static String fossil(EntityType<?> species) {
        return "fossil_" + BuiltInRegistries.ENTITY_TYPE.getKey(species).getPath();
    }

    /** The skull lies in a plate of rock, and only its own colors tell what belongs to it. */
    private static NativeImage skull(NativeImage icon, int[] metal) {
        int[] best = null;
        int left = 0;
        int right = 0;
        int bottom = 0;
        int top = 0;
        int most = 0;
        for (int[] tones : BONES) {
            int found = 0;
            int minX = SIZE;
            int minY = SIZE;
            int maxX = -1;
            int maxY = -1;
            for (int y = 0; y < SIZE; y++) {
                for (int x = 0; x < SIZE; x++) {
                    if (tone(icon, x, y, tones) >= 0) {
                        found++;
                        minX = Math.min(minX, x);
                        maxX = Math.max(maxX, x);
                        minY = Math.min(minY, y);
                        maxY = Math.max(maxY, y);
                    }
                }
            }
            if (found > most) {
                most = found;
                best = tones;
                left = minX;
                right = maxX;
                top = minY;
                bottom = maxY;
            }
        }
        NativeImage skull = new NativeImage(SIZE, SIZE, true);
        if (best != null) {
            int height = Math.min(bottom - top + 1, SKULL_HEIGHT);
            int across = (SIZE - (right - left + 1)) / 2;
            for (int y = 0; y < height; y++) {
                for (int x = left; x <= right; x++) {
                    int tone = tone(icon, x, bottom - y, best);
                    if (tone >= 0) {
                        skull.setPixelRGBA(across + x - left, SKULL_HEIGHT - 1 - y, opaque(metal[tone]));
                    }
                }
            }
        }
        for (int y = 0; y < BASE.length; y++) {
            for (int x = 0; x < SIZE; x++) {
                Integer color = BASE_COLORS.get(BASE[y].charAt(x));
                if (color != null) {
                    skull.setPixelRGBA(x, SKULL_HEIGHT + y, opaque(color));
                }
            }
        }
        return skull;
    }

    private static int tone(NativeImage icon, int x, int y, int[] tones) {
        if (isSolid(icon, x, y)) {
            int pixel = icon.getPixelRGBA(x, y);
            for (int i = 0; i < tones.length; i++) {
                if (pixel == opaque(tones[i])) {
                    return i;
                }
            }
        }
        return -1;
    }
}
