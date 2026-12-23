package net.axelwf.dinomod.client;

import dev.architectury.event.events.client.ClientGuiEvent;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Stamina;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.Mth;

/** The stamina of a mount, above its rider's food. */
final class StaminaBar {
    private static final int WIDTH = 81;
    private static final int HEIGHT = 5;
    /** From the middle of the screen to its right end, like the food. */
    private static final int RIGHT = 91;
    private static final int BOTTOM = 41;
    private static final int FRAME = 0xFF101418;
    private static final int EMPTY = 0xFF39424C;
    private static final int FULL = 0xFF58C8E8;
    private static final int FULL_SHINE = 0xFFA8ECFA;
    private static final int TIRED = 0xFFD04830;
    private static final int TIRED_SHINE = 0xFFF08858;

    private StaminaBar() {
    }

    static void register() {
        ClientGuiEvent.RENDER_HUD.register((graphics, delta) -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (!minecraft.options.hideGui && RiderKeys.isRiding(minecraft.player)
                && minecraft.player.getVehicle() instanceof DinosaurEntity dinosaur) {
                draw(graphics, dinosaur.stamina());
            }
        });
    }

    private static void draw(GuiGraphics graphics, Stamina stamina) {
        int right = graphics.guiWidth() / 2 + RIGHT;
        int left = right - WIDTH;
        int bottom = graphics.guiHeight() - BOTTOM;
        int top = bottom - HEIGHT;
        graphics.fill(left, top, right, bottom, FRAME);
        graphics.fill(left + 1, top + 1, right - 1, bottom - 1, EMPTY);
        // Runs out towards the right, like the food below it.
        int filled = right - 1 - Mth.ceil((WIDTH - 2) * stamina.share());
        graphics.fill(filled, top + 1, right - 1, bottom - 1, stamina.isExhausted() ? TIRED : FULL);
        graphics.fill(filled, top + 1, right - 1, top + 2, stamina.isExhausted() ? TIRED_SHINE : FULL_SHINE);
    }
}
