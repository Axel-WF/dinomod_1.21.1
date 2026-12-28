package net.axelwf.dinomod.client.compendium;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.ArrayList;
import java.util.List;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/**
 * What the pages of the book are drawn with. 0, 0 is the upper left corner of its leather, and everything is in pixels of the book, which are as
 * big as those of the texture. Also remembers what can be clicked, and what the mouse points at.
 */
final class Canvas {
    static final int INK = 0xFF3A2414;
    static final int PALE_INK = 0xFF6E4C2C;
    static final int FAINT = 0xFFA98C5E;
    static final int RED = 0xFF9A2F1E;
    static final int CARD = 0xFFF6ECCA;
    /** Black shapes of those nobody has seen, and brown ones of what is still missing. */
    static final int BLACK = 0xFF1C1510;
    static final int BROWN = 0xFFB59C6C;
    static final int DARK = 0xFF3A2C20;
    /** From light to dark. */
    static final int[] PAPER = {0xFFF3E8CA, 0xFFEADCB8, 0xFFDFCEA4, 0xFFCFBA8A, 0xFFB59C6C, 0xFF8F7549};
    static final int SHADOW = 0x6E5A401E;
    /** Of a skull: copper, silver and gold. */
    static final int[] METAL = {0xFFB2593C, 0xFF7D8A94, 0xFFCF942A};
    private static final int PHOTO_SHADOW = 0x5A3C2814;
    private static final int LINE = 10;
    private static final int ICON = 9;
    private static final float SMALLEST = 0.6F;
    /** In front of items, which are not flat. */
    private static final float ABOVE_ITEMS = 200.0F;
    /** In front of everything that a model may reach. */
    private static final float ABOVE_MODELS = 250.0F;

    private final GuiGraphics graphics;
    final Font font;
    /** Pixels of the screen for one of the book. */
    final int scale;
    private final double mouseX;
    private final double mouseY;
    private final List<Spot> spots = new ArrayList<>();
    private List<Component> tooltip = List.of();

    /** Something to click. */
    record Spot(int x, int y, int width, int height, Runnable action) {
        boolean contains(double x, double y) {
            return x >= this.x && y >= this.y && x < this.x + width && y < this.y + height;
        }
    }

    /** The little pictures in {@code icons.png}, in its order. */
    enum Icon {
        ALL, LAND, SEA, AIR, SMALL, EYE, NEST, HEARTS, CAMERA, WARMTH, CLOCK, BRUSH, FOOTPRINT, CHECK, LEFT, RIGHT
    }

    enum Align {
        LEFT, MIDDLE, RIGHT
    }

    enum Hold {
        TAPE, CLIP, CORNERS
    }

    Canvas(GuiGraphics graphics, Font font, int scale, double mouseX, double mouseY) {
        this.graphics = graphics;
        this.font = font;
        this.scale = scale;
        this.mouseX = mouseX;
        this.mouseY = mouseY;
    }

    static ResourceLocation texture(String name) {
        return DinoMod.id("textures/gui/compendium/" + name + ".png");
    }

    GuiGraphics graphics() {
        return graphics;
    }

    // ---- the mouse

    boolean isOver(int x, int y, int width, int height) {
        return mouseX >= x && mouseY >= y && mouseX < x + width && mouseY < y + height;
    }

    void button(int x, int y, int width, int height, Runnable action) {
        spots.add(new Spot(x, y, width, height, action));
    }

    void hint(int x, int y, int width, int height, List<Component> lines) {
        if (isOver(x, y, width, height)) {
            tooltip = lines;
        }
    }

    void hint(int x, int y, int width, int height, Component line) {
        hint(x, y, width, height, List.of(line));
    }

    List<Spot> spots() {
        return spots;
    }

    List<Component> tooltip() {
        return tooltip;
    }

    // ---- shapes

    void fill(int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + height, color);
    }

    void frame(int x, int y, int width, int height, int color) {
        fill(x, y, width, 1, color);
        fill(x, y + height - 1, width, 1, color);
        fill(x, y + 1, 1, height - 2, color);
        fill(x + width - 1, y + 1, 1, height - 2, color);
    }

    void dashed(int x, int y, int width, int height, int color, int on, int off) {
        for (int i = 0; i < width; i += on + off) {
            fill(x + i, y, Math.min(on, width - i), 1, color);
            fill(x + i, y + height - 1, Math.min(on, width - i), 1, color);
        }
        for (int i = 0; i < height; i += on + off) {
            fill(x, y + i, 1, Math.min(on, height - i), color);
            fill(x + width - 1, y + i, 1, Math.min(on, height - i), color);
        }
    }

    /** Something flat with a lit upper edge, a dark lower one and clipped corners. The colors are light, middle, dark and outline. */
    void plate(int x, int y, int width, int height, int... tones) {
        fill(x + 1, y, width - 2, height, tones[3]);
        fill(x, y + 1, width, height - 2, tones[3]);
        fill(x + 1, y + 1, width - 2, height - 2, tones[1]);
        fill(x + 1, y + 1, width - 2, 1, tones[0]);
        fill(x + 1, y + 1, 1, height - 2, tones[0]);
        fill(x + 1, y + height - 2, width - 2, 1, tones[2]);
        fill(x + width - 2, y + 1, 1, height - 2, tones[2]);
    }

    void bar(int x, int y, int width, float share, int light, int color, int height) {
        fill(x, y, width, height + 2, PALE_INK);
        fill(x + 1, y + 1, width - 2, height, PAPER[3]);
        int full = Math.round((width - 2) * Mth.clamp(share, 0.0F, 1.0F));
        fill(x + 1, y + 1, full, height, color);
        fill(x + 1, y + 1, full, 1, light);
    }

    /** A card of paper with a shadow. */
    void card(int x, int y, int width, int height) {
        fill(x + 2, y + 2, width, height, SHADOW);
        fill(x, y, width, height, CARD);
        fill(x, y, width, 1, 0xFFFFFBE8);
        fill(x, y + height - 1, width, 1, PAPER[4]);
    }

    /** A pocket in the paper for an item. */
    void slot(int x, int y) {
        fill(x, y, 18, 18, PAPER[4]);
        fill(x + 1, y + 1, 17, 17, PAPER[0]);
        fill(x + 1, y + 1, 16, 16, PAPER[2]);
    }

    // ---- pictures

    /** Whatever is drawn right away has to wait until everything before it is there. */
    private void blit(ResourceLocation texture, int x, int y, int width, int height, float u, float v, int partWidth, int partHeight, int textureWidth, int textureHeight, int color) {
        graphics.flush();
        RenderSystem.enableBlend();
        graphics.setColor(FastColor.ARGB32.red(color) / 255.0F, FastColor.ARGB32.green(color) / 255.0F, FastColor.ARGB32.blue(color) / 255.0F, FastColor.ARGB32.alpha(color) / 255.0F);
        graphics.blit(texture, x, y, width, height, u, v, partWidth, partHeight, textureWidth, textureHeight);
        graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
    }

    void picture(ResourceLocation texture, int x, int y, int width, int height) {
        blit(texture, x, y, width, height, 0.0F, 0.0F, width, height, width, height, 0xFFFFFFFF);
    }

    void picture(String name, int x, int y, int width, int height) {
        picture(texture(name), x, y, width, height);
    }

    /** Only a part of it, one pixel for one. */
    void part(ResourceLocation texture, int x, int y, int u, int v, int width, int height, int textureWidth, int textureHeight, int color) {
        blit(texture, x, y, width, height, u, v, width, height, textureWidth, textureHeight, color);
    }

    void icon(Icon icon, int x, int y) {
        icon(icon, x, y, 0xFFFFFFFF);
    }

    void icon(Icon icon, int x, int y, int color) {
        part(texture("icons"), x, y, icon.ordinal() * ICON, 0, ICON, ICON, Icon.values().length * ICON, ICON, color);
    }

    /** One of {@link IconArt}. */
    void art(ResourceLocation art, int x, int y, int color) {
        blit(art, x, y, IconArt.SIZE, IconArt.SIZE, 0.0F, 0.0F, IconArt.SIZE, IconArt.SIZE, IconArt.SIZE, IconArt.SIZE, color);
    }

    /** One that was taken in the pixels of the screen. Shapes get this color. */
    void portrait(Portraits.@Nullable Picture portrait, int x, int y, int color) {
        if (portrait != null) {
            fine(x, y, () -> portraitAt(portrait, 0, 0, color));
        }
    }

    /** One of the pictures of things in the world. It has three of its pixels for one of the book. */
    void photograph(String name, int x, int y, int width, int height) {
        blit(texture(name), x, y, width, height, 0.0F, 0.0F, width * 3, height * 3, width * 3, height * 3, 0xFFFFFFFF);
    }

    /** Twice as big. */
    void large(ItemStack stack, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(2.0F, 2.0F, 1.0F);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
    }

    /** Turned to the other side. */
    void mirrored(ResourceLocation texture, int x, int y, int width, int height) {
        blit(texture, x, y, width, height, width, 0.0F, -width, height, width, height, 0xFFFFFFFF);
    }

    /** Everything in there is in pixels of the screen, from this place on. */
    void fine(int x, int y, Runnable draw) {
        graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0.0F);
        graphics.pose().scale(1.0F / scale, 1.0F / scale, 1.0F);
        draw.run();
        graphics.pose().popPose();
    }

    /** For {@link #fine}. */
    void portraitAt(Portraits.Picture portrait, int x, int y, int color) {
        blit(portrait.texture(), x, y, portrait.width(), portrait.height(), 0.0F, 0.0F, portrait.width(), portrait.height(), portrait.width(), portrait.height(), color);
    }

    void item(ItemStack stack, int x, int y) {
        graphics.renderItem(stack, x, y);
    }

    /** Over items. */
    void above(Runnable draw) {
        lifted(ABOVE_ITEMS, draw);
    }

    /** Over a living model. */
    void aboveModel(Runnable draw) {
        lifted(ABOVE_MODELS, draw);
    }

    private void lifted(float height, Runnable draw) {
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, height);
        draw.run();
        graphics.pose().popPose();
    }

    /** White card for a photo of this size, 3 pixels wider on each side, and whatever holds it on the paper. */
    void photo(int x, int y, int width, int height, @Nullable Component caption, Runnable photo, Hold hold) {
        int cardWidth = width + 6;
        int cardHeight = height + 6 + (caption == null ? 0 : 9);
        fill(x + 2, y + 2, cardWidth, cardHeight, PHOTO_SHADOW);
        fill(x, y, cardWidth, cardHeight, 0xFFFBF6E6);
        fill(x, y + cardHeight - 1, cardWidth, 1, 0xFFCBBD9A);
        fill(x + cardWidth - 1, y, 1, cardHeight, 0xFFDED2B2);
        fill(x + 2, y + 2, width + 2, height + 2, 0xFF2A221C);
        photo.run();
        if (caption != null) {
            text(caption, x + cardWidth / 2, y + height + 6, INK, Align.MIDDLE, cardWidth - 2);
        }
        above(() -> {
            switch (hold) {
                case TAPE -> picture("tape", x + cardWidth / 2 - 11, y - 4, 22, 7);
                case CLIP -> picture("clip", x + 5, y - 5, 9, 13);
                case CORNERS -> {
                    for (int row = 0; row < 7; row++) {
                        int color = row == 0 ? 0xFF80521F : 0xFF734527;
                        fill(x - 2, y - 2 + row, 7 - row, 1, color);
                        fill(x + cardWidth + 2 - (7 - row), y - 2 + row, 7 - row, 1, color);
                        fill(x - 2, y + cardHeight + 1 - row, 7 - row, 1, color);
                        fill(x + cardWidth + 2 - (7 - row), y + cardHeight + 1 - row, 7 - row, 1, color);
                    }
                }
            }
        });
    }

    /** The place of a photo that is not there yet, with a shape of what it would show. */
    void place(int x, int y, int width, int height, @Nullable Component caption, Portraits.@Nullable Picture shape, int color, int textColor) {
        int cardWidth = width + 6;
        int cardHeight = height + 6 + (caption == null ? 0 : 9);
        fill(x + 1, y + 1, cardWidth - 2, cardHeight - 2, PAPER[2]);
        dashed(x, y, cardWidth, cardHeight, FAINT, 3, 2);
        if (shape != null) {
            portrait(shape, x + 3 + (width - shape.width() / scale) / 2, y + 3 + (height - shape.height() / scale) / 2, color);
        }
        if (caption != null) {
            text(caption, x + cardWidth / 2, y + height + 6, textColor, Align.MIDDLE, cardWidth - 2);
        }
    }

    // ---- text

    void text(Component text, int x, int y, int color) {
        graphics.drawString(font, text, x, y, color, false);
    }

    void text(String text, int x, int y, int color, Align align) {
        int width = font.width(text) - 1;
        graphics.drawString(font, text, x - (align == Align.LEFT ? 0 : align == Align.MIDDLE ? width / 2 : width), y, color, false);
    }

    /** In one line that is never wider than this: it shrinks first, and is cut when nobody could read it any more. Returns how wide it is. */
    int text(Component text, int x, int y, int color, Align align, int room) {
        int width = font.width(text) - 1;
        float size = width <= room ? 1.0F : Math.max((float) room / width, SMALLEST);
        FormattedCharSequence line = width * size <= room ? text.getVisualOrderText() : FormattedCharSequence.forward(font.substrByWidth(text, (int) (room / size) - 6).getString() + "\u2026", text.getStyle());
        float wide = (font.width(line) - 1) * size;
        float left = align == Align.LEFT ? x : align == Align.MIDDLE ? x - (int) (wide / 2.0F) : x - wide;
        if (size == 1.0F) {
            graphics.drawString(font, line, (int) left, y, color, false);
        } else {
            graphics.pose().pushPose();
            graphics.pose().translate(left, y + (font.lineHeight - 1) * (1.0F - size) / 2.0F, 0.0F);
            graphics.pose().scale(size, size, 1.0F);
            graphics.drawString(font, line, 0, 0, color, false);
            graphics.pose().popPose();
        }
        return Mth.ceil(wide);
    }

    /** Twice as big if there is room for that, or a little less, in steps of a whole pixel of the screen. */
    void title(Component text, int x, int y, int room) {
        title(text, x, y, room, INK);
    }

    void title(Component text, int x, int y, int room, int color) {
        float size = (float) Math.min(room * scale / (font.width(text) - 1), 2 * scale) / scale;
        if (size <= 1.0F) {
            text(text, x, y + 5, color, Align.LEFT, room);
            return;
        }
        graphics.pose().pushPose();
        // All of them stand on the same line.
        graphics.pose().translate(x, y + Math.round((2.0F - size) * font.lineHeight / 2.0F), 0.0F);
        graphics.pose().scale(size, size, 1.0F);
        graphics.drawString(font, text, 0, 0, color, false);
        graphics.pose().popPose();
    }

    int paragraph(Component text, int x, int y, int room, int color, int most) {
        return paragraph(text, x, y, room, color, most, LINE);
    }

    /** Broken into lines, at most this many. When that is not enough all of it shrinks. Returns where the next line would be. */
    int paragraph(Component text, int x, int y, int room, int color, int most, int step) {
        float size = 1.0F;
        List<FormattedCharSequence> lines = font.split(text, room);
        while (lines.size() > most && size > SMALLEST) {
            size -= 0.05F;
            lines = font.split(text, (int) (room / size));
        }
        for (int i = 0; i < Math.min(lines.size(), most); i++) {
            graphics.pose().pushPose();
            graphics.pose().translate(x, y + i * step, 0.0F);
            graphics.pose().scale(size, size, 1.0F);
            graphics.drawString(font, lines.get(i), 0, 0, color, false);
            graphics.pose().popPose();
        }
        return y + Math.min(lines.size(), most) * step;
    }

    /** With a line behind it, up to what stands at its end. */
    void heading(Component text, int x, int y, int width, @Nullable Component right) {
        int end = x + width;
        int taken = 0;
        if (right != null) {
            taken = text(right, end, y, PALE_INK, Align.RIGHT, width * 2 / 3) + 4;
        }
        int stop = end - taken;
        int start = x + text(text, x, y, INK, Align.LEFT, stop - x - 8) + 4;
        if (start < stop) {
            fill(start, y + 4, stop - start, 1, FAINT);
            fill(stop - 1, y + 3, 1, 3, FAINT);
        }
    }
}
