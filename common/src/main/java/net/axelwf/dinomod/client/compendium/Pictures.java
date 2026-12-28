package net.axelwf.dinomod.client.compendium;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.logging.LogUtils;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.compendium.Moment;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;

/**
 * The pictures the player has taken, as files on his own computer: a folder for each world or server, and in it one file for each species and
 * moment. Nobody else ever gets them.
 */
final class Pictures {
    /** Of a file. */
    static final int WIDTH = 384;
    static final int HEIGHT = 216;
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final String FOLDER = "dinomod_pictures";
    private static final String ENDING = ".png";
    private static final String PORTRAIT = "portrait";
    private static final int LONGEST_NAME = 40;
    /** Files that are read in one frame. The others have their turn in the next one. */
    private static final int MOST_AT_ONCE = 2;

    /** Which picture it is. Without a moment the animal only looks good. */
    record Key(EntityType<?> species, Optional<Moment> moment) {
        private String file() {
            return BuiltInRegistries.ENTITY_TYPE.getKey(species).getPath() + "-" + moment.map(Moment::getSerializedName).orElse(PORTRAIT) + ENDING;
        }

        private static @Nullable Key of(String file) {
            int middle = file.lastIndexOf('-');
            if (middle < 0 || !file.endsWith(ENDING)) {
                return null;
            }
            String moment = file.substring(middle + 1, file.length() - ENDING.length());
            Optional<Moment> known = List.of(Moment.values()).stream().filter(one -> one.getSerializedName().equals(moment)).findFirst();
            Optional<EntityType<?>> species = BuiltInRegistries.ENTITY_TYPE.getOptional(DinoMod.id(file.substring(0, middle).toLowerCase(Locale.ROOT)));
            return species.isEmpty() || DinosaurSpecies.of(species.get()) == null || known.isEmpty() && !moment.equals(PORTRAIT) ? null : new Key(species.get(), known);
        }
    }

    private record Print(Key key, int width, int height) {
    }

    /** When each of them was taken. */
    private static final Map<Key, Long> TAKEN = new HashMap<>();
    /** In the size in which they are on the screen. Empty if the file cannot be read. */
    private static final Map<Print, Optional<Portraits.Picture>> PRINTS = new HashMap<>();
    private static String album = "";
    private static @Nullable Path folder;
    private static int read;
    private static int count;

    private Pictures() {
    }

    // ---- which there are

    /** Opens the album of this world. */
    static void open(String name) {
        if (name.equals(album)) {
            return;
        }
        close();
        album = name;
        Path all = Minecraft.getInstance().gameDirectory.toPath().resolve(FOLDER);
        folder = all.resolve(worldName() + "_" + album);
        if (Files.isDirectory(all)) {
            // The world may have had another name.
            try (DirectoryStream<Path> known = Files.newDirectoryStream(all, "*_" + album)) {
                for (Path one : known) {
                    folder = one;
                }
            } catch (IOException problem) {
                LOGGER.warn("Could not look for the pictures of this world", problem);
            }
        }
        if (Files.isDirectory(folder)) {
            try (DirectoryStream<Path> files = Files.newDirectoryStream(folder, "*" + ENDING)) {
                for (Path file : files) {
                    Key key = Key.of(file.getFileName().toString());
                    if (key != null) {
                        TAKEN.put(key, Files.getLastModifiedTime(file).toMillis());
                    }
                }
            } catch (IOException problem) {
                LOGGER.warn("Could not read the pictures in {}", folder, problem);
            }
        }
    }

    static void close() {
        forget();
        TAKEN.clear();
        album = "";
        folder = null;
    }

    /** Only for people who look into the folder. */
    private static String worldName() {
        Minecraft minecraft = Minecraft.getInstance();
        String name = minecraft.getSingleplayerServer() != null ? minecraft.getSingleplayerServer().getWorldData().getLevelName() : minecraft.getCurrentServer() != null ? minecraft.getCurrentServer().name : "server";
        String clean = name.replaceAll("[^\\p{L}\\p{N} -]", "").strip();
        return clean.isEmpty() ? "world" : clean.substring(0, Math.min(clean.length(), LONGEST_NAME)).strip();
    }

    static boolean has(Key key) {
        return TAKEN.containsKey(key);
    }

    /** The newest first. */
    static List<Key> all() {
        return TAKEN.entrySet().stream().sorted(Map.Entry.<Key, Long>comparingByValue(Comparator.reverseOrder()).thenComparing(entry -> entry.getKey().file())).map(Map.Entry::getKey).toList();
    }

    /** The newest one of a species, or null if there is none. */
    static @Nullable Key newest(EntityType<?> species) {
        return TAKEN.keySet().stream().filter(key -> key.species.equals(species)).max(Comparator.comparingLong(TAKEN::get)).orElse(null);
    }

    /** Puts it into the album, where it takes the place of the last one of this moment. The image is closed after that. */
    static void keep(Key key, NativeImage image) {
        if (folder == null) {
            image.close();
            return;
        }
        Path place = folder;
        TAKEN.put(key, System.currentTimeMillis());
        Util.ioPool().execute(() -> {
            try (image) {
                Files.createDirectories(place);
                // Half a file never takes the place of a whole one.
                Path half = place.resolve(key.file() + ".new");
                image.writeToFile(half);
                Files.move(half, place.resolve(key.file()), StandardCopyOption.REPLACE_EXISTING);
            } catch (IOException problem) {
                LOGGER.error("Could not save the picture {}", key.file(), problem);
            }
            Minecraft.getInstance().execute(() -> forget(key));
        });
    }

    // ---- on the screen

    /** Has to be called at the start of every frame that draws any. */
    static void beginFrame() {
        read = 0;
    }

    /** Has to be called when another size of them is needed. */
    static void forget() {
        PRINTS.values().forEach(print -> print.ifPresent(picture -> Minecraft.getInstance().getTextureManager().release(picture.texture())));
        PRINTS.clear();
    }

    private static void forget(Key key) {
        PRINTS.entrySet().removeIf(entry -> {
            if (entry.getKey().key.equals(key)) {
                entry.getValue().ifPresent(picture -> Minecraft.getInstance().getTextureManager().release(picture.texture()));
                return true;
            }
            return false;
        });
    }

    /** In exactly this many pixels of the screen. Null while it is not its turn yet, or when somebody has deleted it. */
    static Portraits.@Nullable Picture get(Key key, int width, int height) {
        Print print = new Print(key, width, height);
        Optional<Portraits.Picture> known = PRINTS.get(print);
        if (known == null && folder != null && read < MOST_AT_ONCE) {
            read++;
            Path file = folder.resolve(key.file());
            try (InputStream in = Files.newInputStream(file); NativeImage image = NativeImage.read(in)) {
                known = Optional.of(print(image, width, height));
            } catch (IOException problem) {
                LOGGER.warn("Could not read the picture {}", file, problem);
                known = Optional.empty();
            }
            PRINTS.put(print, known);
        }
        return known == null ? null : known.orElse(null);
    }

    /** One that nobody has kept yet. Whoever asks for it has to release its texture. */
    static Portraits.Picture print(NativeImage image, int width, int height) {
        // As much of it as fits this shape.
        float scale = Math.min((float) image.getWidth() / width, (float) image.getHeight() / height);
        NativeImage small = shrink(image, (image.getWidth() - width * scale) / 2.0F, (image.getHeight() - height * scale) / 2.0F, width * scale, height * scale, width, height);
        DynamicTexture texture = new DynamicTexture(small);
        texture.setFilter(false, false);
        ResourceLocation id = DinoMod.id("dynamic/picture/" + count++);
        Minecraft.getInstance().getTextureManager().register(id, texture);
        return new Portraits.Picture(id, width, height, 1.0F, width, height, 1.0F);
    }

    /** Each pixel gets the average of what was there. This also works for a little bigger ones. */
    static NativeImage shrink(NativeImage from, float left, float top, float wide, float high, int width, int height) {
        NativeImage image = new NativeImage(width, height, false);
        for (int y = 0; y < height; y++) {
            int y0 = Mth.clamp((int) (top + y * high / height), 0, from.getHeight() - 1);
            int y1 = Mth.clamp((int) Math.ceil(top + (y + 1) * high / height), y0 + 1, from.getHeight());
            for (int x = 0; x < width; x++) {
                int x0 = Mth.clamp((int) (left + x * wide / width), 0, from.getWidth() - 1);
                int x1 = Mth.clamp((int) Math.ceil(left + (x + 1) * wide / width), x0 + 1, from.getWidth());
                int red = 0;
                int green = 0;
                int blue = 0;
                for (int v = y0; v < y1; v++) {
                    for (int u = x0; u < x1; u++) {
                        int color = from.getPixelRGBA(u, v);
                        red += FastColor.ABGR32.red(color);
                        green += FastColor.ABGR32.green(color);
                        blue += FastColor.ABGR32.blue(color);
                    }
                }
                int parts = (y1 - y0) * (x1 - x0);
                image.setPixelRGBA(x, y, FastColor.ABGR32.color(255, blue / parts, green / parts, red / parts));
            }
        }
        return image;
    }
}
