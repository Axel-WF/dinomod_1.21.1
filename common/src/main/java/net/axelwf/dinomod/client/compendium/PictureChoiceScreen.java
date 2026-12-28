package net.axelwf.dinomod.client.compendium;

import com.mojang.blaze3d.platform.NativeImage;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.client.compendium.Canvas.Hold;
import net.axelwf.dinomod.client.renderer.Portraits.Picture;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/** There is only one picture of each moment. Shows the old and the new one, and the player clicks on the one he wants to keep. */
final class PictureChoiceScreen extends Screen {
    private static final int WIDEST = 192;
    private static final int BETWEEN = 20;
    private static final int RED = 0xFFC0392B;
    private static final int LIGHT = 0xFFF6EEDA;

    private final Pictures.Key key;
    private final NativeImage taken;
    private @Nullable Picture print;
    private boolean kept;
    private int wide;
    private int high;
    private int left;
    private int top;

    PictureChoiceScreen(Pictures.Key key, NativeImage taken) {
        super(Component.translatable("camera.dinomod.choose", key.species().getDescription(), Viewfinder.name(key)));
        this.key = key;
        this.taken = taken;
    }

    @Override
    protected void init() {
        wide = Math.min(WIDEST, (width - 3 * BETWEEN) / 2);
        high = wide * Pictures.HEIGHT / Pictures.WIDTH;
        left = (width - 2 * wide - BETWEEN) / 2 - 3;
        top = (height - high) / 2;
        release();
    }

    private void release() {
        if (print != null) {
            minecraft.getTextureManager().release(print.texture());
            print = null;
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        int scale = (int) minecraft.getWindow().getGuiScale();
        if (print == null) {
            print = Pictures.print(taken, wide * scale, high * scale);
        }
        Pictures.beginFrame();
        Canvas canvas = new Canvas(graphics, font, scale, mouseX, mouseY);
        graphics.drawCenteredString(font, title, width / 2, top - 30, LIGHT);
        card(canvas, left, Component.translatable("camera.dinomod.old"), Pictures.get(key, wide * scale, high * scale), Hold.CORNERS);
        card(canvas, left + wide + BETWEEN, Component.translatable("camera.dinomod.fresh"), print, Hold.TAPE);
        graphics.drawCenteredString(font, Component.translatable("camera.dinomod.choose.hint"), width / 2, top + high + 26, LIGHT);
    }

    private void card(Canvas canvas, int x, Component name, @Nullable Picture picture, Hold hold) {
        canvas.photo(x, top, wide, high, name, () -> canvas.portrait(picture, x + 3, top + 3, 0xFFFFFFFF), hold);
        if (canvas.isOver(x, top, wide + 6, high + 15)) {
            canvas.frame(x - 1, top - 1, wide + 8, high + 17, RED);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT && mouseY >= top && mouseY < top + high + 15) {
            boolean old = mouseX >= left && mouseX < left + wide + 6;
            boolean fresh = mouseX >= left + wide + BETWEEN && mouseX < left + 2 * wide + BETWEEN + 6;
            if (old || fresh) {
                if (fresh) {
                    kept = true;
                    Pictures.keep(key, taken);
                }
                onClose();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    /** Whoever leaves without a choice keeps the old one. */
    @Override
    public void removed() {
        release();
        if (!kept) {
            taken.close();
            kept = true;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
