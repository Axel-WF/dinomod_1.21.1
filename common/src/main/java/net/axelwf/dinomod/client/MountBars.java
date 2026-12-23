package net.axelwf.dinomod.client;

import dev.architectury.event.events.client.ClientGuiEvent;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** The stamina of a mount, above its rider's food, and over that how full its own stomach is. */
final class MountBars {
    private static final int WIDTH = 81;
    private static final int HEIGHT = 5;
    /** From the middle of the screen to its right end, like the food. */
    private static final int RIGHT = 91;
    private static final int BOTTOM = 41;
    private static final int FRAME = 0xFF101418;
    private static final int EMPTY = 0xFF39424C;
    private static final Color STAMINA = new Color(0xFF58C8E8, 0xFFA8ECFA);
    private static final Color FOOD = new Color(0xFFCE8C34, 0xFFECB254);
    /** For a mount that is too tired to sprint, or weak from hunger. */
    private static final Color LOW = new Color(0xFFD04830, 0xFFF08858);

    private MountBars() {
    }

    static void register() {
        ClientGuiEvent.RENDER_HUD.register((graphics, delta) -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (!minecraft.options.hideGui && RiderKeys.isRiding(minecraft.player)
                && minecraft.player.getVehicle() instanceof DinosaurEntity dinosaur) {
                int bottom = graphics.guiHeight() - BOTTOM;
                draw(graphics, bottom, dinosaur.stamina().share(), dinosaur.stamina().isExhausted() ? LOW : STAMINA);
                // They share the line between them.
                draw(graphics, bottom - HEIGHT + 1, dinosaur.food().share(), dinosaur.food().isWeak() ? LOW : FOOD);
            }
        });
    }

    private static void draw(GuiGraphics graphics, int bottom, float share, Color color) {
        int right = graphics.guiWidth() / 2 + RIGHT;
        int left = right - WIDTH;
        int top = bottom - HEIGHT;
        graphics.fill(left, top, right, bottom, FRAME);
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, EMPTY);
        // Runs out towards the right, like the food below it.
        int filled = right - 1 - Mth.ceil((WIDTH - 2) * share);
        graphics.fill(filled, top + 1, right - 1, bottom - 1, color.base());
        graphics.fill(filled, top + 1, right - 1, top + 2, color.shine());
    }

    private record Color(int base, int shine) {
    }
}
