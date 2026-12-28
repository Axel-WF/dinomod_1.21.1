package net.axelwf.dinomod.client.compendium;

import com.mojang.blaze3d.systems.RenderSystem;
import java.util.Arrays;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.entity.Nature;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.client.screen.StatIcons;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** What the screen of the computer is drawn with: lines of light in two colors on dark glass. All of it is for a {@link Canvas}. */
final class Glass {
    /** Where the glass begins, and how big it is. */
    static final int LEFT = 20;
    static final int TOP = 28;
    static final int WIDTH = 600;
    static final int HEIGHT = 306;
    static final int WHITE = 0xFFFFFFFF;
    static final int DARK = 0xFF0A0C0E;
    /** From light to dark: the usual light of the computer, and the one for what only it has. */
    static final int[] AMBER = {0xFFFFF0C4, 0xFFFFBE46, 0xFFD98F28, 0xFF8A5A18, 0xFF4A300E};
    static final int[] BLUE = {0xFFDCF8FF, 0xFF6CD0F6, 0xFF2F8CC0, 0xFF1A5478, 0xFF0E2C40};
    private static final ResourceLocation NATURES = DinoMod.id("textures/gui/natures.png");
    private static final int ICON = 9;
    static final int KEY = 13;
    /** For {@link #portrait}. */
    static final float BRIGHT = 1.35F;
    static final float FADED = 0.65F;

    /** Pixels of circles, one after the other: x and y. */
    private static final Map<Ring, int[]> RINGS = new HashMap<>();

    private record Ring(int width, int height, int dash) {
        private int[] pixels() {
            Set<Long> pixels = new LinkedHashSet<>();
            int steps = 8 * width;
            for (int i = 0; i < steps; i++) {
                if (dash == 0 || i / dash % 2 == 0) {
                    double angle = i * Math.PI * 2.0 / steps;
                    pixels.add(Math.round(width * Math.cos(angle)) << 32 | Math.round(height * Math.sin(angle)) & 0xFFFFFFFFL);
                }
            }
            return pixels.stream().flatMapToInt(pixel -> Arrays.stream(new int[] {(int) (pixel >> 32), pixel.intValue()})).toArray();
        }
    }

    private Glass() {
    }

    static int dim(int color, int alpha) {
        return color & 0xFFFFFF | alpha << 24;
    }

    /** An animal in its own colors. On the dark glass they need more light than on paper. */
    static void portrait(Canvas canvas, Portraits.@Nullable Picture picture, int x, int y, float light) {
        if (picture != null) {
            canvas.graphics().flush();
            RenderSystem.enableBlend();
            canvas.graphics().setColor(light, light, light, 1.0F);
            canvas.fine(x, y, () -> canvas.graphics().blit(picture.texture(), 0, 0, 0.0F, 0.0F, picture.width(), picture.height(), picture.width(), picture.height()));
            canvas.graphics().setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }
    }

    /** A place for an item. Without one it is empty, and a missing one is only a shape. */
    static void pocket(Canvas canvas, int x, int y, @Nullable Item item, boolean found) {
        canvas.frame(x, y, 18, 18, AMBER[3]);
        canvas.fill(x + 1, y + 1, 16, 16, dim(AMBER[4], 90));
        for (int side = 0; side < 4; side++) {
            canvas.fill(x + side % 2 * 16, y + side / 2 * 17, 2, 1, AMBER[1]);
        }
        if (item != null && found) {
            canvas.item(new ItemStack(item), x + 1, y + 1);
            return;
        }
        if (item != null) {
            canvas.art(IconArt.shape(item), x + 1, y + 1, AMBER[4]);
        }
        canvas.above(() -> canvas.text("?", x + 10, y + 5, AMBER[1], Align.MIDDLE));
    }

    /** The frame of a picture, or of the place for one. */
    static void frame(Canvas canvas, int x, int y, int width, int height, boolean there) {
        if (!there) {
            canvas.dashed(x - 1, y - 1, width + 2, height + 2, AMBER[3], 3, 2);
            return;
        }
        canvas.frame(x - 1, y - 1, width + 2, height + 2, AMBER[3]);
        for (int side = 0; side < 4; side++) {
            canvas.fill(side % 2 == 0 ? x - 1 : x + width - 3, side / 2 == 0 ? y - 1 : y + height, 4, 1, AMBER[1]);
        }
    }

    /** The lines of the tube, over everything. */
    static void scan(Canvas canvas) {
        for (int y = 0; y < HEIGHT; y += 2) {
            canvas.fill(LEFT, TOP + y, WIDTH, 1, 0x2E04060A);
        }
    }

    /** A thin line with one flat step of its shine around it. */
    static void glow(Canvas canvas, int x, int y, int width, int height, int color, int shine) {
        canvas.fill(x - 1, y - 1, width + 2, height + 2, dim(shine, 110));
        canvas.fill(x, y, width, height, color);
    }

    /** No box: a breath of light with brackets at its corners, and its name in the upper line. */
    static void panel(Canvas canvas, int x, int y, int width, int height, @Nullable Component title, int[] tones) {
        canvas.fill(x, y, width, height, dim(tones[4], 60));
        canvas.frame(x, y, width, height, tones[4]);
        corners(canvas, x, y, width, height, 6, tones[1]);
        if (title != null) {
            int wide = Math.min(canvas.font.width(title) - 1, width - 24);
            canvas.fill(x + 10, y, wide + 8, 1, DARK);
            canvas.text(title, x + 14, y - 3, tones[0], Align.LEFT, width - 24);
        }
    }

    static void corners(Canvas canvas, int x, int y, int width, int height, int length, int color) {
        for (int side = 0; side < 4; side++) {
            boolean right = (side & 1) == 1;
            boolean low = side >= 2;
            canvas.fill(right ? x + width - length : x, low ? y + height - 1 : y, length, 1, color);
            canvas.fill(right ? x + width - 1 : x, low ? y + height - length : y, 1, length, color);
        }
    }

    /** A button, 13 high. */
    static void key(Canvas canvas, int x, int y, int width, Component text, boolean on, int[] tones, Runnable action) {
        key(canvas, x, y, width, on, tones, action);
        canvas.text(text, x + width / 2 + 1, y + 3, tones[on ? 0 : 1], Align.MIDDLE, width - 4);
    }

    static void key(Canvas canvas, int x, int y, int width, boolean on, int[] tones, Runnable action) {
        boolean lit = on || canvas.isOver(x, y, width, KEY);
        canvas.fill(x, y, width, KEY, dim(tones[2], on ? 120 : lit ? 85 : 50));
        canvas.fill(x, y + KEY - 1, width, 1, tones[lit ? 1 : 3]);
        canvas.fill(x, y, 1, KEY, tones[3]);
        canvas.fill(x + width - 1, y, 1, KEY, tones[3]);
        canvas.button(x, y, width, KEY, action);
    }

    /** How wide a button for this has to be. */
    static int width(Canvas canvas, Component text, int most) {
        return Math.min(canvas.font.width(text) - 1 + 10, most);
    }

    /** A button with an arrow to one side. */
    static void arrow(Canvas canvas, int x, int y, boolean right, int[] tones, Runnable action) {
        key(canvas, x, y, 14, false, tones, action);
        for (int i = 0; i < 4; i++) {
            canvas.fill(right ? x + 5 + i : x + 8 - i, y + 3 + i, 1, 7 - 2 * i, tones[1]);
        }
    }

    /** A flat circle, one pixel thin. */
    static void ring(Canvas canvas, int x, int y, int width, int height, int color, int dash) {
        int[] pixels = RINGS.computeIfAbsent(new Ring(width, height, dash), Ring::pixels);
        for (int i = 0; i < pixels.length; i += 2) {
            canvas.fill(x + pixels[i], y + pixels[i + 1], 1, 1, color);
        }
    }

    /** Down, across, down: from the bottom of one card to the top of another. */
    static void wire(Canvas canvas, int fromX, int fromY, int toX, int toY, int middle, int[] tones) {
        for (int pass = 0; pass < 2; pass++) {
            int color = pass == 0 ? dim(tones[3], 170) : tones[1];
            int out = pass == 0 ? 1 : 0;
            int thick = pass == 0 ? 3 : 1;
            canvas.fill(fromX - out, fromY, thick, middle - fromY, color);
            canvas.fill(Math.min(fromX, toX) - out, middle - out, Math.abs(toX - fromX) + thick, thick, color);
            canvas.fill(toX - out, middle + 1, thick, toY - middle - 1, color);
        }
        canvas.fill(toX - 1, toY - 3, 3, 3, tones[0]);
    }

    static void nature(Canvas canvas, Nature nature, int x, int y, int alpha) {
        canvas.part(NATURES, x, y, nature.ordinal() * ICON, 0, ICON, ICON, Nature.values().length * ICON, ICON, dim(WHITE, alpha));
    }

    static void stat(Canvas canvas, Stat stat, int x, int y) {
        // Icons are drawn right away, and what is behind them has to be there by then.
        canvas.graphics().flush();
        StatIcons.draw(canvas.graphics(), stat, x, y);
    }

    /** @param share from 0 to 1 */
    static void bar(Canvas canvas, int x, int y, int width, float share, int light, int color) {
        canvas.fill(x, y, width, 5, AMBER[4]);
        canvas.fill(x + 1, y + 1, width - 2, 3, DARK);
        int full = Math.round((width - 2) * Mth.clamp(share, 0.0F, 1.0F));
        canvas.fill(x + 1, y + 1, full, 3, color);
        canvas.fill(x + 1, y + 1, full, 1, light);
    }
}
