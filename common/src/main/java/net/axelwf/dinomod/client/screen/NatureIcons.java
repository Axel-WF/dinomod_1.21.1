package net.axelwf.dinomod.client.screen;

import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.Nature;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** One small picture for each {@link Nature}. */
public final class NatureIcons {
    public static final int SIZE = 9;
    private static final ResourceLocation ALL = DinoMod.id("textures/gui/natures.png");

    private NatureIcons() {
    }

    public static void draw(GuiGraphics graphics, Nature nature, int x, int y) {
        graphics.blit(ALL, x, y, nature.ordinal() * SIZE, 0, SIZE, SIZE, Nature.values().length * SIZE, SIZE);
    }
}
