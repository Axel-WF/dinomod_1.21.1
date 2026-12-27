package net.axelwf.dinomod.client.renderer;

import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.vertex.VertexConsumer;
import it.unimi.dsi.fastutil.longs.Long2IntLinkedOpenHashMap;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;

/**
 * All looks of a species side by side in one texture, with their colors already in them. Normally every color region is a picture of its own, and the
 * graphics card has to change it several times for each animal. With this one it draws a whole shoal at once.
 */
final class SkinSheet {
    /** Looks in a row, and rows. There are only a few in the wild, and one that has not come up for the longest time makes room for the next. */
    private static final int SIDE = 8;
    private static final int COLOR_BITS = 8;

    private final RegionTextures textures;
    private final NativeImage base;
    private final DynamicTexture sheet;
    private final ResourceLocation id;
    /** Which cell each look is in. */
    private final Long2IntLinkedOpenHashMap cells = new Long2IntLinkedOpenHashMap();
    private final Cell cell = new Cell();

    /** @param name unique among everything with regions */
    SkinSheet(String name, RegionTextures textures) {
        this.textures = textures;
        this.base = pixels(textures.base());
        NativeImage image = new NativeImage(base.getWidth() * SIDE, base.getHeight() * SIDE, true);
        this.id = RegionTextures.register(name + "/sheet", image);
        this.sheet = (DynamicTexture) Minecraft.getInstance().getTextureManager().getTexture(id);
        cells.defaultReturnValue(-1);
    }

    private static NativeImage pixels(ResourceLocation texture) {
        return ((DynamicTexture) Minecraft.getInstance().getTextureManager().getTexture(texture)).getPixels();
    }

    ResourceLocation texture() {
        return id;
    }

    /** Lets a model that was made for one picture take the look of this one from the sheet. Only until the next call. */
    VertexConsumer look(DinosaurEntity dinosaur, VertexConsumer buffer) {
        long look = 0L;
        for (RegionTextures.Region region : textures.regions()) {
            look = look << COLOR_BITS | dinosaur.color(region.number()).ordinal();
        }
        int number = cells.getAndMoveToLast(look);
        if (number < 0) {
            number = cells.size() < SIDE * SIDE ? cells.size() : cells.removeFirstInt();
            paint(dinosaur, number % SIDE * base.getWidth(), number / SIDE * base.getHeight());
            cells.putAndMoveToLast(look, number);
        }
        cell.buffer = buffer;
        cell.column = number % SIDE;
        cell.row = number / SIDE;
        return cell;
    }

    private void paint(DinosaurEntity dinosaur, int left, int top) {
        int width = base.getWidth();
        int height = base.getHeight();
        NativeImage image = sheet.getPixels();
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                image.setPixelRGBA(left + x, top + y, base.getPixelRGBA(x, y));
            }
        }
        for (RegionTextures.Region region : textures.regions()) {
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
        sheet.bind();
        image.upload(0, left, top, left, top, width, height, false, false);
    }

    /** Moves the places in the picture into one cell of the sheet. */
    private static final class Cell implements VertexConsumer {
        private VertexConsumer buffer;
        private int column;
        private int row;

        @Override
        public VertexConsumer addVertex(float x, float y, float z) {
            buffer.addVertex(x, y, z);
            return this;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            buffer.setColor(red, green, blue, alpha);
            return this;
        }

        @Override
        public VertexConsumer setUv(float u, float v) {
            buffer.setUv((column + u) / SIDE, (row + v) / SIDE);
            return this;
        }

        @Override
        public VertexConsumer setUv1(int u, int v) {
            buffer.setUv1(u, v);
            return this;
        }

        @Override
        public VertexConsumer setUv2(int u, int v) {
            buffer.setUv2(u, v);
            return this;
        }

        @Override
        public VertexConsumer setNormal(float x, float y, float z) {
            buffer.setNormal(x, y, z);
            return this;
        }

        @Override
        public void addVertex(float x, float y, float z, int color, float u, float v, int overlay, int light, float normalX, float normalY, float normalZ) {
            buffer.addVertex(x, y, z, color, (column + u) / SIDE, (row + v) / SIDE, overlay, light, normalX, normalY, normalZ);
        }
    }
}
