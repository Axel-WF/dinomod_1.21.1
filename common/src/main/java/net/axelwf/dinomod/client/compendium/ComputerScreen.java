package net.axelwf.dinomod.client.compendium;

import com.mojang.blaze3d.platform.Window;
import java.util.List;
import java.util.UUID;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.roster.OwnedView;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import org.lwjgl.glfw.GLFW;

/** The same knowledge as in the book, on the screen of a computer, with everything that only that can do. It has a scale of its own as well, see {@link CompendiumScreen}. */
public final class ComputerScreen extends Screen {
    /** With a little room around the metal. All places are measured in there. */
    private static final int WIDTH = 640;
    private static final int HEIGHT = 360;
    private static final int EDGE = 6;
    private static final int METAL_WIDTH = 632;
    private static final int METAL_HEIGHT = 353;
    private static final int TAB_Y = Glass.TOP + 6;
    private static final int TAB_HEIGHT = 14;

    /** In the order of the book, and then what only the computer has. */
    enum Tab {
        MINE("mine"),
        FAMILY("family");

        private final String key;

        Tab(String key) {
            this.key = key;
        }

        private int[] tones() {
            return this == FAMILY || this == MINE ? Glass.BLUE : Glass.AMBER;
        }
    }

    /** Where he was the last time. It opens there again. */
    private static Tab tab = Tab.FAMILY;

    private final long opened = Util.getMillis();
    private final FamilyPage family = new FamilyPage(this);
    private final MinePage mine = new MinePage(this);
    private int scale = 1;
    private double left;
    private double top;
    private List<Canvas.Spot> spots = List.of();

    public ComputerScreen() {
        super(Component.translatable("item.dinomod.compendium"));
    }

    @Override
    protected void init() {
        Window window = minecraft.getWindow();
        int most = Math.max(Math.min(window.getWidth() / METAL_WIDTH, window.getHeight() / METAL_HEIGHT), 1);
        scale = (int) Math.min(window.getGuiScale(), most);
        left = Math.floor((window.getWidth() - WIDTH * scale) / 2.0);
        top = Math.floor((window.getHeight() - HEIGHT * scale) / 2.0);
        CompendiumClient.fitPictures(scale);
        begin();
    }

    /** The server knows best. */
    private void begin() {
        switch (tab) {
            case MINE -> mine.open();
            case FAMILY -> family.open();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private double units() {
        return minecraft.getWindow().getGuiScale();
    }

    private double glassX(double x) {
        return (x * units() - left) / scale;
    }

    private double glassY(double y) {
        return (y * units() - top) / scale;
    }

    float seconds() {
        return (Util.getMillis() - opened) / 1000.0F;
    }

    void click() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.STONE_BUTTON_CLICK_ON, 1.6F, 0.4F));
    }

    // ---- drawing

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        Portraits.beginFrame();
        Pictures.beginFrame();
        Canvas canvas = new Canvas(graphics, font, scale, glassX(mouseX), glassY(mouseY));
        graphics.pose().pushPose();
        graphics.pose().translate(left / units(), top / units(), 0.0);
        graphics.pose().scale((float) (scale / units()), (float) (scale / units()), 1.0F);
        graphics.drawManaged(() -> {
            canvas.picture("computer", EDGE, EDGE, METAL_WIDTH, METAL_HEIGHT);
            canvas.text(title, 63, 12, 0xFF0E1214);
            canvas.text(title, 62, 11, 0xFFCDD6D8);
            drawTabs(canvas);
            switch (tab) {
                case MINE -> mine.draw(canvas);
                case FAMILY -> family.draw(canvas);
            }
            canvas.aboveModel(() -> Glass.scan(canvas));
        });
        graphics.pose().popPose();
        spots = canvas.spots();
        if (!canvas.tooltip().isEmpty()) {
            graphics.renderComponentTooltip(font, canvas.tooltip(), mouseX, mouseY);
        }
    }

    private void drawTabs(Canvas canvas) {
        int x = Glass.LEFT + 10;
        for (Tab one : Tab.values()) {
            Component name = Component.translatable("compendium.dinomod." + one.key);
            int[] tones = one.tones();
            int width = font.width(name) - 1 + 14;
            boolean on = one == tab;
            if (on) {
                canvas.fill(x, TAB_Y, width, TAB_HEIGHT, Glass.dim(tones[2], 90));
                Glass.glow(canvas, x, TAB_Y + TAB_HEIGHT - 1, width, 2, tones[1], tones[2]);
                canvas.fill(x, TAB_Y, 1, TAB_HEIGHT - 1, tones[2]);
                canvas.fill(x + width - 1, TAB_Y, 1, TAB_HEIGHT - 1, tones[2]);
                canvas.fill(x, TAB_Y, 4, 1, tones[1]);
                canvas.fill(x + width - 4, TAB_Y, 4, 1, tones[1]);
            }
            canvas.text(name, x + 7, TAB_Y + 3, on ? tones[0] : canvas.isOver(x, TAB_Y, width, TAB_HEIGHT) ? tones[1] : tones[2], Align.LEFT, width);
            canvas.button(x, TAB_Y, width, TAB_HEIGHT, () -> go(one));
            x += width + 3;
        }
    }

    private void go(Tab next) {
        if (next != tab) {
            tab = next;
            click();
            begin();
        }
    }

    void showFamily(UUID animal) {
        tab = Tab.FAMILY;
        click();
        family.show(animal);
    }

    void showAnimal(OwnedView animal) {
        click();
    }

    /** Whether somebody with this name is looked for. */
    boolean matches(Component name) {
        return true;
    }

    // ---- the mouse

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = glassX(mouseX);
        double y = glassY(mouseY);
        if (button == GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            for (Canvas.Spot spot : spots.reversed()) {
                if (spot.contains(x, y)) {
                    spot.action().run();
                    return true;
                }
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = scrollY < 0.0 ? 1 : -1;
        switch (tab) {
            case MINE -> mine.scroll(step);
            case FAMILY -> family.scroll(step);
        }
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }
}
