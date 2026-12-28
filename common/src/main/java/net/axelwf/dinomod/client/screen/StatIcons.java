package net.axelwf.dinomod.client.screen;

import java.util.Map;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.Stat;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** A small picture for each {@link Stat}, and what its value looks like as text. */
public final class StatIcons {
    private static final int SIZE = 9;
    private static final ResourceLocation TEXTURE = DinoMod.id("textures/gui/stats.png");
    /** Vanilla has these two already. */
    private static final Map<Stat, ResourceLocation> SPRITES = Map.of(Stat.HEALTH, ResourceLocation.withDefaultNamespace("hud/heart/full"),
        Stat.FOOD, ResourceLocation.withDefaultNamespace("hud/food_full"));
    private static final Map<Stat, ResourceLocation> OUTLINES = Map.of(Stat.HEALTH, ResourceLocation.withDefaultNamespace("hud/heart/container"),
        Stat.FOOD, ResourceLocation.withDefaultNamespace("hud/food_empty"));

    private StatIcons() {
    }

    /** The same with vanilla's outline around its two, for paper. */
    public static void drawOutlined(GuiGraphics graphics, Stat stat, int x, int y) {
        ResourceLocation outline = OUTLINES.get(stat);
        if (outline != null) {
            graphics.blitSprite(outline, x, y, SIZE, SIZE);
        }
        draw(graphics, stat, x, y);
    }

    public static void draw(GuiGraphics graphics, Stat stat, int x, int y) {
        ResourceLocation sprite = SPRITES.get(stat);
        if (sprite != null) {
            graphics.blitSprite(sprite, x, y, SIZE, SIZE);
        } else {
            graphics.blit(TEXTURE, x, y, stat.ordinal() * SIZE, 0, SIZE, SIZE, Stat.values().length * SIZE, SIZE);
        }
    }

    /** @param value from {@link net.axelwf.dinomod.entity.Levels#value} */
    public static String value(Stat stat, int value) {
        return switch (stat) {
            case ATTACK, SPEED, FOOD -> value % 10 == 0 || value >= 1000 ? Integer.toString(value / 10) : value / 10 + "." + value % 10;
            case RECOVERY, WORK -> value + "%";
            default -> Integer.toString(value);
        };
    }
}
