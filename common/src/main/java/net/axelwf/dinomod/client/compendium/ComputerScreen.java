package net.axelwf.dinomod.client.compendium;

import com.mojang.blaze3d.platform.Window;
import java.util.List;
import java.util.Locale;
import java.util.UUID;
import net.axelwf.dinomod.client.compendium.Animals.Filter;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.roster.OwnedView;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.StringUtil;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;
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
    private static final int LONGEST_SEARCH = 30;

    /** In the order of the book, and then what only the computer has. */
    enum Tab {
        GOALS("goals"),
        ANIMALS("animals"),
        TROPHIES("trophies"),
        FOSSILS("fossils"),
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
    private static Tab tab = Tab.ANIMALS;
    private static Filter filter = Filter.ALL;
    /** The animal whose page is open, or null for all of them. */
    private static @Nullable EntityType<?> open;

    private final long opened = Util.getMillis();
    private final FamilyPage family = new FamilyPage(this);
    private final MinePage mine = new MinePage(this);
    private final ComputerAnimalPage animal = new ComputerAnimalPage(this);
    /** What he looks for, and whether he types right now. */
    private String search = "";
    private boolean typing;
    private int scroll;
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
        if (open != null) {
            animal.show(open, null);
        }
        begin();
    }

    /** The server knows best. */
    private void begin() {
        switch (tab) {
            case FAMILY -> family.open();
            case MINE, ANIMALS -> mine.open();
            default -> {
            }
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
            drawSearch(canvas);
            switch (tab) {
                case GOALS -> ListPages.goals(canvas, this);
                case ANIMALS -> {
                    if (open == null) {
                        ListPages.animals(canvas, this);
                    } else {
                        animal.draw(canvas);
                    }
                }
                case TROPHIES -> ListPages.trophies(canvas, this);
                case FOSSILS -> ListPages.fossils(canvas, this);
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
            // What only the computer has stands a bit apart.
            x += one == Tab.MINE ? 10 : 0;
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

    private void drawSearch(Canvas canvas) {
        int x = Glass.LEFT + Glass.WIDTH - 112;
        int y = Glass.TOP + 5;
        if (typing || canvas.isOver(x, y, 102, 13)) {
            canvas.fill(x, y, 102, 12, Glass.dim(Glass.AMBER[2], typing ? 70 : 40));
        }
        boolean blink = typing && (int) (seconds() * 2.0F) % 2 == 0;
        if (search.isEmpty() && !typing) {
            canvas.text(Component.translatable("compendium.dinomod.computer.search"), x + 4, y + 3, Glass.AMBER[2], Align.LEFT, 80);
        } else {
            canvas.text(font.plainSubstrByWidth(search, 78, true) + (blink ? "_" : ""), x + 4, y + 3, Glass.AMBER[0], Align.LEFT);
        }
        canvas.button(x, y, 102, 13, () -> typing = true);
    }

    private void go(Tab next) {
        // The open one leads back from an animal to all of them.
        if (next != tab || open != null) {
            tab = next;
            open = null;
            scroll = 0;
            click();
            begin();
        }
    }

    void showFamily(UUID animal) {
        tab = Tab.FAMILY;
        click();
        family.show(animal);
    }

    void showAnimal(OwnedView one) {
        show(one.species());
        animal.show(one.species(), one.id());
    }

    void show(EntityType<?> species) {
        tab = Tab.ANIMALS;
        open = species;
        typing = false;
        animal.show(species, null);
        click();
        mine.open();
    }

    /** To the next animal of those that are shown. */
    void turn(int step) {
        List<EntityType<?>> all = Animals.of(filter);
        show(all.get(Math.floorMod(all.indexOf(open) + step, all.size())));
    }

    Filter filter() {
        return filter;
    }

    void choose(Filter next) {
        filter = next;
        click();
    }

    /** How far this page has been scrolled. */
    int scrolled(int most) {
        scroll = Math.clamp(scroll, 0, most);
        return scroll;
    }

    boolean isSearching() {
        return !search.isBlank();
    }

    /** Whether somebody with this name is looked for. */
    boolean matches(Component name) {
        return name.getString().toLowerCase(Locale.ROOT).contains(search.strip().toLowerCase(Locale.ROOT));
    }

    /** Shows where it can find something. */
    private void look() {
        if (tab == Tab.GOALS || open != null) {
            open = null;
            tab = Tab.ANIMALS;
        } else if (tab == Tab.FAMILY) {
            tab = Tab.MINE;
            mine.open();
        }
    }

    // ---- the mouse

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = glassX(mouseX);
        double y = glassY(mouseY);
        typing = false;
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && open != null) {
            go(Tab.ANIMALS);
            return true;
        }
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
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (open != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && ComputerAnimalPage.isOnStage(glassX(mouseX), glassY(mouseY))) {
            animal.turnBy((float) (dragX * units() / scale));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int step = scrollY < 0.0 ? 1 : -1;
        switch (tab) {
            case MINE -> mine.scroll(step);
            case FAMILY -> family.scroll(step);
            default -> scroll += step;
        }
        return true;
    }

    @Override
    public boolean charTyped(char letter, int modifiers) {
        if (!typing || !StringUtil.isAllowedChatCharacter(letter) || search.length() >= LONGEST_SEARCH) {
            return false;
        }
        search += letter;
        look();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (typing) {
            switch (key) {
                case GLFW.GLFW_KEY_BACKSPACE -> search = search.isEmpty() || hasControlDown() ? "" : search.substring(0, search.length() - 1);
                case GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_KP_ENTER -> typing = false;
                case GLFW.GLFW_KEY_ESCAPE -> {
                    typing = false;
                    search = "";
                }
                default -> {
                    // Letters come in on their own, and none of them closes the screen.
                }
            }
            return true;
        }
        if (key == GLFW.GLFW_KEY_F && hasControlDown()) {
            typing = true;
            return true;
        }
        if (open != null) {
            switch (key) {
                case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_PAGE_UP -> turn(-1);
                case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_PAGE_DOWN -> turn(1);
                case GLFW.GLFW_KEY_BACKSPACE -> go(Tab.ANIMALS);
                default -> {
                    return close(key, scanCode) || super.keyPressed(key, scanCode, modifiers);
                }
            }
            return true;
        }
        return close(key, scanCode) || super.keyPressed(key, scanCode, modifiers);
    }

    private boolean close(int key, int scanCode) {
        if (minecraft.options.keyInventory.matches(key, scanCode)) {
            onClose();
            return true;
        }
        return false;
    }
}
