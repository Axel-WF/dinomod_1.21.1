package net.axelwf.dinomod.client.compendium;

import com.mojang.blaze3d.platform.Window;
import java.util.List;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.compendium.Animals.Filter;
import net.axelwf.dinomod.client.compendium.Canvas.Align;
import net.axelwf.dinomod.client.compendium.Canvas.Icon;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.minecraft.Util;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;

/**
 * The book. It has a scale of its own: the largest whole number of screen pixels at which all of it fits into the window, but never more than that
 * of the other screens. So its pixels always stay squares.
 */
public final class CompendiumScreen extends Screen {
    private static final int WIDTH = 466;
    private static final int HEIGHT = 264;
    /** With its tabs, and with a little room around it. */
    private static final int WHOLE_WIDTH = 478;
    private static final int WHOLE_HEIGHT = 266;
    /** The ribbon hangs out of it, so it sits a little higher if there is room. */
    private static final int RIBBON = 4;
    static final int LEFT = 17;
    static final int RIGHT = 243;
    static final int TOP = 18;
    /** How wide a page is without its edges. */
    static final int PAGE = 206;
    private static final int TAB_X = 453;
    private static final int TAB_Y = 22;
    private static final int TAB_STEP = 29;
    private static final int FOOTER = HEIGHT - 21;

    /** In the order of its tabs. */
    enum Tab {
        GOALS("goals"),
        ANIMALS("animals"),
        TROPHIES("trophies"),
        FOSSILS("fossils");

        private final String key;

        Tab(String key) {
            this.key = key;
        }

        /** The same items as in the pictures of the book. */
        private ItemStack icon() {
            return switch (this) {
                case GOALS -> new ItemStack(Items.COMPASS);
                case ANIMALS -> new ItemStack(BuiltInRegistries.ITEM.get(DinoMod.id("utahraptor_claw")));
                case TROPHIES -> new ItemStack(BuiltInRegistries.ITEM.get(DinoMod.id("triceratops_horn")));
                case FOSSILS -> new ItemStack(BuiltInRegistries.ITEM.get(DinoMod.id("fossil_tyrannosaurus")));
            };
        }
    }

    /** Where he was the last time. It opens there again. */
    private static Tab tab = Tab.ANIMALS;
    private static Filter filter = Filter.ALL;
    private static int spread;
    /** The animal whose page is open, or null for all of them. */
    private static @Nullable EntityType<?> open;

    /** The scale of the pictures that are there. */
    private static int pictureScale;

    private final long opened = Util.getMillis();
    private int scale = 1;
    private double left;
    private double top;
    private List<Canvas.Spot> spots = List.of();
    private final AnimalPage animalPage = new AnimalPage(this);

    public CompendiumScreen() {
        super(Component.translatable("item.dinomod.compendium"));
    }

    @Override
    protected void init() {
        Window window = minecraft.getWindow();
        int most = Math.max(Math.min(window.getWidth() / WHOLE_WIDTH, window.getHeight() / WHOLE_HEIGHT), 1);
        scale = (int) Math.min(window.getGuiScale(), most);
        left = Math.floor((window.getWidth() - WHOLE_WIDTH * scale) / 2.0);
        double spare = (window.getHeight() - HEIGHT * scale) / 2.0;
        top = Math.floor(spare - Mth.clamp(spare, 0.0, RIBBON * scale));
        if (pictureScale != scale) {
            CompendiumClient.forgetPictures();
            pictureScale = scale;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Pixels of the screen for one of the units that everything else on screens is measured in. */
    private double units() {
        return minecraft.getWindow().getGuiScale();
    }

    private double bookX(double x) {
        return (x * units() - left) / scale;
    }

    private double bookY(double y) {
        return (y * units() - top) / scale;
    }

    float seconds() {
        return (Util.getMillis() - opened) / 1000.0F;
    }

    // ---- drawing

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderTransparentBackground(graphics);
        Portraits.beginFrame();
        Pictures.beginFrame();
        Canvas canvas = new Canvas(graphics, font, scale, bookX(mouseX), bookY(mouseY));
        graphics.pose().pushPose();
        graphics.pose().translate(left / units(), top / units(), 0.0);
        graphics.pose().scale((float) (scale / units()), (float) (scale / units()), 1.0F);
        // Collects shapes and letters, instead of drawing each of the hundreds on its own.
        graphics.drawManaged(() -> {
            canvas.picture("book", -2, -2, 478, 302);
            drawTabs(canvas);
            switch (tab) {
                case GOALS -> GoalsPages.draw(canvas, this);
                case ANIMALS -> {
                    if (open == null) {
                        OverviewPages.draw(canvas, this);
                    } else {
                        animalPage.draw(canvas, open);
                    }
                }
                case TROPHIES -> TrophyPages.draw(canvas, this);
                case FOSSILS -> FossilPages.draw(canvas, this);
            }
        });
        graphics.pose().popPose();
        spots = canvas.spots();
        if (!canvas.tooltip().isEmpty()) {
            graphics.renderComponentTooltip(font, canvas.tooltip(), mouseX, mouseY);
        }
    }

    private void drawTabs(Canvas canvas) {
        for (Tab one : Tab.values()) {
            int y = TAB_Y + one.ordinal() * TAB_STEP;
            if (one == tab) {
                canvas.picture("tab_open", TAB_X - 1, y, 25, 25);
            } else {
                canvas.picture("tab_" + one.key, TAB_X, y, 24, 25);
            }
            canvas.item(one.icon(), TAB_X + 4, y + 4);
            canvas.hint(TAB_X, y, 24, 25, Component.translatable("compendium.dinomod." + one.key));
            canvas.button(TAB_X, y, 24, 25, () -> go(one));
        }
    }

    /** Page numbers, and arrows for where one can go. */
    void footer(Canvas canvas, int number, boolean back, boolean on, int inset) {
        canvas.text(Integer.toString(number), LEFT + inset + 14, FOOTER + 1, Canvas.PALE_INK, Align.LEFT);
        canvas.text(Integer.toString(number + 1), RIGHT + PAGE - inset - 14, FOOTER + 1, Canvas.PALE_INK, Align.RIGHT);
        if (back) {
            canvas.icon(Icon.LEFT, LEFT + inset, FOOTER);
            canvas.button(LEFT + inset - 3, FOOTER - 3, 32, 15, () -> turn(-1));
        }
        if (on) {
            canvas.icon(Icon.RIGHT, RIGHT + PAGE - inset - 9, FOOTER);
            canvas.button(RIGHT + PAGE - inset - 29, FOOTER - 3, 32, 15, () -> turn(1));
        }
    }

    // ---- where one is

    int spread() {
        return Math.min(spread, spreads() - 1);
    }

    /** How often one can turn the page, plus one. */
    int spreads() {
        return switch (tab) {
            case GOALS -> GoalsPages.spreads();
            case FOSSILS -> 1;
            case ANIMALS -> OverviewPages.spreads(filter);
            case TROPHIES -> TrophyPages.spreads();
        };
    }

    Filter filter() {
        return filter;
    }

    private void rustle() {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.BOOK_PAGE_TURN, 1.0F));
    }

    private void go(Tab next) {
        // The open one leads back from an animal to all of them.
        if (next != tab || open != null || spread != 0) {
            tab = next;
            open = null;
            spread = 0;
            rustle();
        }
    }

    void choose(Filter next) {
        filter = next;
        spread = 0;
        rustle();
    }

    void show(EntityType<?> animal) {
        tab = Tab.ANIMALS;
        open = animal;
        animalPage.reset();
        rustle();
    }

    /** Back to where all of them are, to the page with this one. */
    private void back() {
        spread = Math.max(Animals.of(filter).indexOf(open), 0) / OverviewPages.CARDS;
        open = null;
        rustle();
    }

    boolean canTurn(int step) {
        if (open == null) {
            return spread() + step >= 0 && spread() + step < spreads();
        }
        int next = Animals.of(filter).indexOf(open) + step;
        return next >= 0 && next < Animals.of(filter).size();
    }

    private void turn(int step) {
        if (!canTurn(step)) {
            return;
        }
        if (open == null) {
            spread = spread() + step;
        } else {
            open = Animals.of(filter).get(Animals.of(filter).indexOf(open) + step);
            animalPage.reset();
        }
        rustle();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double x = bookX(mouseX);
        double y = bookY(mouseY);
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && open != null) {
            back();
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
        if (open != null && button == GLFW.GLFW_MOUSE_BUTTON_LEFT && AnimalPage.isOnModel(bookX(mouseX), bookY(mouseY))) {
            animalPage.turnBy((float) (dragX * units() / scale));
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        turn(scrollY < 0.0 ? 1 : -1);
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        switch (key) {
            case GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_PAGE_UP -> turn(-1);
            case GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_PAGE_DOWN -> turn(1);
            case GLFW.GLFW_KEY_BACKSPACE -> {
                if (open != null) {
                    back();
                }
            }
            default -> {
                if (minecraft.options.keyInventory.matches(key, scanCode)) {
                    onClose();
                    return true;
                }
                return super.keyPressed(key, scanCode, modifiers);
            }
        }
        return true;
    }
}
