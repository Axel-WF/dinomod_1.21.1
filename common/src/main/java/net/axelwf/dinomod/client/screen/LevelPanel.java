package net.axelwf.dinomod.client.screen;

import dev.architectury.platform.Platform;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.Levels;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.inventory.DinosaurMenu;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.ImageButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.WidgetSprites;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;

/**
 * Right of the inventory of a dinosaur: its level and nature, how much it has learned, and its points. Those from birth, from mutations and from
 * training are three parts of one bar. Of a wild one it only says the level and the nature.
 * <p>Other mods put their lists there as well, so it folds away into a small tab. With one of those it is folded from the start.
 */
final class LevelPanel {
    static final int WIDTH = 146;
    private static final List<String> LISTS = List.of("jei", "emi", "roughlyenoughitems");
    private static final int GAP = 2;
    private static final int TAB_WIDTH = 15;
    private static final int TAB_HEIGHT = 20;
    private static final int FOLD_SIZE = 9;
    private static final int MARGIN = 6;
    private static final int INSIDE = WIDTH - 2 * MARGIN;
    private static final int TITLE_Y = 6;
    private static final int LEARNED_Y = 20;
    private static final int LEARNED_HEIGHT = 7;
    private static final int NEWS_Y = 29;
    private static final int LIST_Y = 38;
    private static final int LOWEST_HEIGHT = 20;
    private static final int ROW = 20;
    private static final int NAME_Y = 3;
    private static final int NUMBERS_Y = 12;
    private static final int ICON = NatureIcons.SIZE;
    private static final int PLUS_SIZE = 11;
    private static final int PLUS_X = INSIDE - PLUS_SIZE - 2;
    /** Between the bar, its numbers and the button. */
    private static final int COLUMN_GAP = 4;
    /** Where the text of a row starts, and where it ends in front of the button. */
    private static final int TEXT_X = ICON + 5;
    private static final int TEXT_END = PLUS_X - COLUMN_GAP;
    /** Enough for {@code 100+30+50}, the most there can be. So the bars are equally long on every animal. */
    private static final int NUMBERS_WIDTH = 54;
    private static final int BAR_WIDTH = TEXT_END - NUMBERS_WIDTH - COLUMN_GAP - TEXT_X;
    private static final int GIFT_SIZE = 13;
    private static final int GIFT_Y = LEARNED_Y - (GIFT_SIZE - LEARNED_HEIGHT) / 2;
    private static final int BAR_Y = 14;
    private static final int BAR_HEIGHT = 3;
    /** Between a name and what comes after it. */
    private static final int TEXT_GAP = 4;
    /** A full bar is as many points as its best stat has, but at least this many. */
    private static final int LEAST_FULL = 40;
    private static final ResourceLocation STATS = DinoMod.id("textures/gui/stats.png");
    /** Vanilla has these two already. */
    private static final Map<Stat, ResourceLocation> SPRITES = Map.of(Stat.HEALTH, ResourceLocation.withDefaultNamespace("hud/heart/full"),
        Stat.FOOD, ResourceLocation.withDefaultNamespace("hud/food_full"));

    /** The same as behind the bars for health and food. */
    private static final int TROUGH = 0xFF2B2621;
    private static final int EMPTY = 0xFF14110F;
    private static final int BORN = 0xFFFFBE46;
    private static final int MUTATED = 0xFFFFFFFF;
    private static final int TRAINED = 0xFF6CD0F6;
    private static final int NAME = 0xD8CFC4;
    private static final int GOOD_NEWS = 0x1F7A1F;
    /** Pictures of whole buttons. A letter has empty pixels and a shadow at one side, so it is never in the middle. */
    private static final WidgetSprites PLUS = sprites("plus");
    private static final WidgetSprites GIVE = sprites("give");
    /** Half of the arrow on the button that folds it, without its middle. */
    private static final int ARROW = 2;

    /** Stays as it is until the game is closed. */
    private static boolean folded = LISTS.stream().anyMatch(Platform::isModLoaded);

    private final DinosaurMenu menu;
    private final Font font = Minecraft.getInstance().font;
    private final Map<Stat, ImageButton> plus = new EnumMap<>(Stat.class);
    private ImageButton gift;
    private FoldButton fold;
    private int x;
    private int y;

    LevelPanel(DinosaurMenu menu) {
        this.menu = menu;
    }

    void addButtons(Consumer<AbstractWidget> add) {
        gift = new ImageButton(0, 0, GIFT_SIZE, GIFT_SIZE, GIVE, button -> press(DinosaurMenu.LEVEL_BUTTON), Component.translatable("container.dinomod.levels.give"));
        add.accept(gift);
        fold = new FoldButton();
        add.accept(fold);
        for (Stat stat : Stat.values()) {
            ImageButton button = new ImageButton(0, 0, PLUS_SIZE, PLUS_SIZE, PLUS, pressed -> press(DinosaurMenu.buttonFor(stat)), Component.translatable("container.dinomod.levels.train", name(stat)));
            plus.put(stat, button);
            add.accept(button);
        }
    }

    private static WidgetSprites sprites(String name) {
        return new WidgetSprites(DinoMod.id("levels/" + name), DinoMod.id("levels/" + name + "_disabled"), DinoMod.id("levels/" + name + "_highlighted"));
    }

    private void press(int button) {
        Minecraft.getInstance().gameMode.handleInventoryButtonClick(menu.containerId, button);
    }

    private boolean isVisible() {
        return menu.level() > 0;
    }

    private boolean isOpen() {
        return isVisible() && !folded;
    }

    /** How much further to the left the inventory is for it. */
    int room() {
        return isOpen() ? WIDTH + GAP : 0;
    }

    private int height() {
        return menu.isTame() ? LIST_Y + menu.stats().size() * ROW + 1 + MARGIN : LOWEST_HEIGHT;
    }

    boolean contains(double mouseX, double mouseY) {
        return isVisible() && mouseX >= x && mouseX < x + (folded ? TAB_WIDTH : WIDTH) && mouseY >= y && mouseY < y + (folded ? TAB_HEIGHT : height());
    }

    /**
     * Runs before each frame, because what it shows may have changed.
     *
     * @param right where the inventory ends
     * @param top where it begins
     * @param screenWidth how wide everything is. On the smallest screens it covers the edge of the inventory a little
     * @param screenHeight on those it also begins a little higher
     */
    void arrange(int right, int top, int screenWidth, int screenHeight) {
        x = folded ? right + GAP : Math.min(right + GAP, screenWidth - WIDTH);
        y = folded ? top : Math.min(top, screenHeight - height());
        boolean known = isOpen() && menu.isTame();
        fold.visible = isVisible();
        fold.setPosition(folded ? x + (TAB_WIDTH - FOLD_SIZE) / 2 : x + MARGIN - 1, folded ? y + (TAB_HEIGHT - FOLD_SIZE) / 2 : y + TITLE_Y - 1);
        gift.setPosition(x + WIDTH - MARGIN - GIFT_SIZE, y + GIFT_Y);
        gift.visible = known && menu.nextCost() > 0;
        gift.active = menu.learns() && Levels.canGiveLevel(Minecraft.getInstance().player);
        List<Stat> stats = menu.stats();
        plus.forEach((stat, button) -> {
            button.setPosition(x + MARGIN + PLUS_X, y + LIST_Y + stats.indexOf(stat) * ROW + (ROW - PLUS_SIZE) / 2);
            button.visible = known && menu.pointsLeft() > 0 && stats.contains(stat);
            button.active = menu.canTrain(stat);
        });
    }

    void render(GuiGraphics graphics) {
        if (!isVisible()) {
            return;
        }
        if (folded) {
            RosterScreen.panel(graphics, x, y, TAB_WIDTH, TAB_HEIGHT);
            return;
        }
        RosterScreen.panel(graphics, x, y, WIDTH, height());
        Component level = Component.translatable("container.dinomod.level", menu.level());
        int levelX = x + MARGIN + FOLD_SIZE + 1;
        graphics.drawString(font, level, levelX, y + TITLE_Y, RosterScreen.TEXT, false);
        Component nature = menu.nature().title();
        int right = x + WIDTH - MARGIN - 1;
        int natureX = right - Math.min(font.width(nature), right - levelX - font.width(level) - TEXT_GAP - ICON - 2);
        fit(graphics, nature, natureX, y + TITLE_Y, right - natureX, RosterScreen.TEXT, false);
        NatureIcons.draw(graphics, menu.nature(), natureX - ICON - 2, y + TITLE_Y - 1);
        if (menu.isTame()) {
            renderLearned(graphics);
            renderStats(graphics);
        }
    }

    private int learnedWidth() {
        return INSIDE - (gift.visible ? GIFT_SIZE + 3 : 0);
    }

    private void renderLearned(GuiGraphics graphics) {
        int width = learnedWidth();
        RosterScreen.slot(graphics, x + MARGIN, y + LEARNED_Y, width, LEARNED_HEIGHT, TROUGH);
        float share = menu.nextCost() == 0 ? 1.0F : (float) menu.experience() / menu.nextCost();
        graphics.fill(x + MARGIN + 1, y + LEARNED_Y + 1, x + MARGIN + 1 + Mth.floor((width - 2) * share), y + LEARNED_Y + LEARNED_HEIGHT - 1, TRAINED);
        int points = menu.pointsLeft();
        Component news = points > 0 ? Component.translatable("container.dinomod.levels.points" + (points == 1 ? ".one" : ""), points)
            : menu.nextCost() == 0 ? Component.translatable("container.dinomod.levels.finished")
            : Component.translatable("container.dinomod.levels.experience", menu.experience(), menu.nextCost());
        fit(graphics, news, x + MARGIN + 1, y + NEWS_Y, INSIDE - 2, points > 0 ? GOOD_NEWS : RosterScreen.TEXT, false);
    }

    /** Other languages have longer words. Those shrink. */
    private void fit(GuiGraphics graphics, Component text, int left, int top, int room, int color, boolean shadow) {
        if (font.width(text) <= room) {
            graphics.drawString(font, text, left, top, color, shadow);
        } else {
            RosterScreen.small(graphics, font, text, left, top, room, color, shadow);
        }
    }

    private void renderStats(GuiGraphics graphics) {
        List<Stat> stats = menu.stats();
        int left = x + MARGIN;
        int top = y + LIST_Y;
        RosterScreen.slot(graphics, left, top, INSIDE, stats.size() * ROW + 1, TROUGH);
        int full = LEAST_FULL;
        for (Stat stat : stats) {
            full = Math.max(full, menu.born(stat) + menu.mutated(stat) + menu.trained(stat));
        }
        for (int i = 0; i < stats.size(); i++) {
            renderStat(graphics, stats.get(i), left, top + i * ROW, full);
        }
    }

    private void renderStat(GuiGraphics graphics, Stat stat, int left, int top, int full) {
        ResourceLocation sprite = SPRITES.get(stat);
        if (sprite != null) {
            graphics.blitSprite(sprite, left + 3, top + 5, ICON, ICON);
        } else {
            graphics.blit(STATS, left + 3, top + 5, stat.ordinal() * ICON, 0, ICON, ICON, Stat.values().length * ICON, ICON);
        }
        String value = value(stat);
        fit(graphics, name(stat), left + TEXT_X, top + NAME_Y, TEXT_END - TEXT_X - font.width(value) - TEXT_GAP, NAME, true);
        graphics.drawString(font, value, left + TEXT_END - font.width(value), top + NAME_Y, RosterScreen.LIGHT_TEXT);

        int barX = left + TEXT_X;
        int barY = top + BAR_Y;
        graphics.fill(barX, barY, barX + BAR_WIDTH, barY + BAR_HEIGHT, EMPTY);
        int[] sizes = divide(full, menu.born(stat), menu.mutated(stat), menu.trained(stat));
        int[] colors = {BORN, MUTATED, TRAINED};
        for (int i = 0; i < sizes.length; i++) {
            graphics.fill(barX, barY, barX + sizes[i], barY + BAR_HEIGHT, colors[i]);
            barX += sizes[i];
        }

        int textX = left + TEXT_END - numbersWidth(stat);
        for (Part part : parts(stat)) {
            graphics.drawString(font, part.text(), textX, top + NUMBERS_Y, part.color(), false);
            textX += font.width(part.text());
        }
    }

    /** How long each part of a bar is. Even a single point shows, and all of them together are never longer than the bar. */
    private static int[] divide(int full, int... points) {
        int[] sizes = new int[points.length];
        int sum = 0;
        int longest = 0;
        for (int i = 0; i < points.length; i++) {
            sizes[i] = points[i] == 0 ? 0 : Math.max(BAR_WIDTH * points[i] / full, 1);
            sum += sizes[i];
            longest = sizes[i] > sizes[longest] ? i : longest;
        }
        sizes[longest] -= Math.max(sum - BAR_WIDTH, 0);
        return sizes;
    }

    private int numbersWidth(Stat stat) {
        return parts(stat).stream().mapToInt(part -> font.width(part.text())).sum();
    }

    /** Its points as in {@code 46+2+12}, without those it has none of. */
    private List<Part> parts(Stat stat) {
        List<Part> parts = new ArrayList<>();
        addPart(parts, menu.born(stat), BORN);
        addPart(parts, menu.mutated(stat), MUTATED);
        addPart(parts, menu.trained(stat), TRAINED);
        return parts.isEmpty() ? List.of(new Part("0", NAME)) : parts;
    }

    private static void addPart(List<Part> parts, int points, int color) {
        if (points > 0) {
            parts.add(new Part((parts.isEmpty() ? "" : "+") + points, color));
        }
    }

    private String value(Stat stat) {
        int value = menu.value(stat);
        return switch (stat) {
            case ATTACK, SPEED, FOOD -> value % 10 == 0 || value >= 1000 ? Integer.toString(value / 10) : value / 10 + "." + value % 10;
            case RECOVERY, WORK -> value + "%";
            default -> Integer.toString(value);
        };
    }

    private static Component name(Stat stat) {
        return Component.translatable("stat.dinomod." + stat.getSerializedName());
    }

    /** What the mouse points at, or nothing. */
    List<Component> tooltip(double mouseX, double mouseY) {
        if (folded || !contains(mouseX, mouseY) || !menu.isTame()) {
            return List.of();
        }
        double insideX = mouseX - x - MARGIN;
        double insideY = mouseY - y;
        if (gift.visible && insideX >= INSIDE - GIFT_SIZE && insideX < INSIDE && insideY >= GIFT_Y && insideY < GIFT_Y + GIFT_SIZE) {
            return giftHint();
        }
        int row = Mth.floor((insideY - LIST_Y) / ROW);
        if (row < 0 || row >= menu.stats().size() || insideX < 0 || insideX >= INSIDE) {
            return List.of();
        }
        Stat stat = menu.stats().get(row);
        if (plus.get(stat).isHovered() && menu.canTrain(stat)) {
            return List.of(plus.get(stat).getMessage());
        }
        List<Component> hint = new ArrayList<>(List.of(name(stat), Component.translatable("stat.dinomod." + stat.getSerializedName() + ".hint").withStyle(ChatFormatting.GRAY),
            Component.translatable("container.dinomod.levels.born", menu.born(stat)).withColor(BORN),
            Component.translatable("container.dinomod.levels.mutated", menu.mutated(stat)).withColor(MUTATED),
            Component.translatable("container.dinomod.levels.trained", menu.trained(stat)).withColor(TRAINED)));
        if (menu.isFull(stat)) {
            hint.add(Component.translatable("container.dinomod.levels.full").withStyle(ChatFormatting.RED));
        }
        return hint;
    }

    private List<Component> giftHint() {
        Player player = Minecraft.getInstance().player;
        Component cost = !menu.learns() ? Component.translatable("container.dinomod.levels.give.young")
            : !gift.active ? Component.translatable("container.dinomod.levels.give.none")
            : player.hasInfiniteMaterials() ? Component.translatable("container.dinomod.levels.give.free")
            : Component.translatable("container.dinomod.levels.give.hint", player.experienceLevel, player.experienceLevel - 1, Levels.worthOfLevel(player));
        return List.of(Component.translatable("container.dinomod.levels.give"), cost.copy().withStyle(ChatFormatting.GRAY));
    }

    /** Folds the panel away, or opens it again. Green while there are points to give out. */
    private final class FoldButton extends AbstractButton {
        private FoldButton() {
            super(0, 0, FOLD_SIZE, FOLD_SIZE, Component.empty());
            tell();
        }

        private void tell() {
            setMessage(Component.translatable("container.dinomod.levels." + (folded ? "open" : "fold")));
            setTooltip(Tooltip.create(getMessage()));
        }

        @Override
        public void onPress() {
            folded = !folded;
            tell();
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            int color = isHoveredOrFocused() ? RosterScreen.LIGHT_TEXT : folded && menu.pointsLeft() > 0 ? GOOD_NEWS : RosterScreen.TEXT;
            int middleX = getX() + width / 2;
            int middleY = getY() + height / 2;
            for (int row = -ARROW; row <= ARROW; row++) {
                // Two of them, one behind the other, that point to where the panel goes.
                for (int start = -ARROW; start <= 0; start += ARROW) {
                    int column = start + Math.abs(row);
                    int pixel = middleX + (folded ? -column : column);
                    graphics.fill(pixel, middleY + row, pixel + 1, middleY + row + 1, FastColor.ARGB32.opaque(color));
                }
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    /** Some points of a stat, and the color of where they come from. */
    private record Part(String text, int color) {
    }
}
