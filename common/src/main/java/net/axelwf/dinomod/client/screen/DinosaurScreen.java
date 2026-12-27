package net.axelwf.dinomod.client.screen;

import java.util.List;
import java.util.Locale;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.Breeding;
import net.axelwf.dinomod.entity.Diet;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.inventory.DinosaurMenu;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;

public final class DinosaurScreen extends AbstractContainerScreen<DinosaurMenu> {
    private static final ResourceLocation BACKGROUND = DinoMod.id("textures/gui/container/dinosaur.png");
    private static final int BAR_X = 8;
    private static final int BAR_Y = 18;
    private static final int BAR_WIDTH = 160;
    private static final int BAR_HEIGHT = 11;
    /** A tame one has two shorter bars next to each other, for its health and its food. */
    private static final int HALF_WIDTH = 78;
    private static final int FOOD_X = BAR_X + BAR_WIDTH - HALF_WIDTH;
    /** The filled bars lie under the background in the texture. Taming is feeding, so both have the same color. */
    private static final int FOOD_BAR_V = 208;
    private static final int HEALTH_BAR_V = FOOD_BAR_V + BAR_HEIGHT;
    private static final int BUTTON_Y = 32;
    private static final int BUTTON_HEIGHT = 18;
    private static final int BUTTON_WIDTH = 140;
    /** The button for the breed mode, at the end of that. */
    private static final int HEART_BUTTON_WIDTH = 19;
    private static final int BUTTON_GAP = 2;
    private static final int HEART_SIZE = 9;
    private static final ResourceLocation EMPTY_HEART = ResourceLocation.withDefaultNamespace("hud/heart/container");
    private static final ResourceLocation FULL_HEART = ResourceLocation.withDefaultNamespace("hud/heart/full");
    /** The mark of a female that carries young ones, also in lists. */
    static final ResourceLocation PREGNANT = DinoMod.id("pregnant");
    static final int PREGNANT_WIDTH = 11;
    static final int PREGNANT_HEIGHT = 10;
    /** Around the mark and the time next to it. */
    private static final int MARK_MARGIN = 5;
    private static final int MARK_GAP = 3;
    /** The saddle slot's frame lies right of the background in the texture, first plain, then with a picture. */
    private static final int SLOT_U = 176;
    private static final int SLOT_SIZE = 18;
    /** Right of those is what splits the bar in two, with its frame. */
    private static final int DIVIDER_U = SLOT_U + 2 * SLOT_SIZE;
    private static final int DIVIDER_WIDTH = BAR_WIDTH - 2 * HALF_WIDTH;
    /** Without any rows more than usual. */
    private static final int HEIGHT = 204;
    private static final int LABEL_Y = 111;
    /** In the texture, its top ends below the last row of the dinosaur. */
    private static final int TOP_HEIGHT = DinosaurMenu.DINOSAUR_TOP - 1 + DinosaurMenu.ROWS * DinosaurMenu.SLOT_SIZE;
    /** Next to the rows, when there is no room for all of them. */
    private static final int SCROLLER_X = 171;
    private static final int SCROLLER_WIDTH = 2;

    private static final int PANEL_COLOR = 0xFFC6C6C6;
    private static final int SCROLLER_TROUGH = 0xFF8B8B8B;
    private static final int SCROLLER = 0xFF373737;
    private static final int TEXT_COLOR = 0x404040;
    private static final int WARNING_COLOR = 0xB02020;
    private static final int FEMALE_COLOR = 0xB03A78;
    private static final int MALE_COLOR = 0x2A5DB0;

    private Button order;
    private HeartButton breed;
    private final LevelPanel levels;
    /** The first of its rows on the screen, and how many of them there are. */
    private int firstRow;
    private int rows = DinosaurMenu.ROWS;

    public DinosaurScreen(DinosaurMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = HEIGHT;
        inventoryLabelY = LABEL_Y;
        levels = new LevelPanel(menu);
    }

    @Override
    protected void init() {
        super.init();
        order = addRenderableWidget(Button.builder(Component.empty(),
                button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, menu.takesOrders() ? DinosaurMenu.STAY_BUTTON : DinosaurMenu.FORCE_FEED_BUTTON))
            .bounds(leftPos + BAR_X, topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        breed = addRenderableWidget(new HeartButton());
        levels.addButtons(this::addRenderableWidget);
        arrange();
        updateButtons();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateButtons();
    }

    private int allRows() {
        return Math.max(menu.openSlots() / DinosaurMenu.COLUMNS, DinosaurMenu.ROWS);
    }

    /** How many rows it has and what else there is to show can change at any time, and the first numbers arrive after this has opened. */
    private void arrange() {
        int room = (height - HEIGHT) / DinosaurMenu.SLOT_SIZE + DinosaurMenu.ROWS;
        rows = Mth.clamp(room, DinosaurMenu.ROWS, allRows());
        firstRow = Mth.clamp(firstRow, 0, allRows() - rows);
        int more = (rows - DinosaurMenu.ROWS) * DinosaurMenu.SLOT_SIZE;
        imageHeight = HEIGHT + more;
        inventoryLabelY = LABEL_Y + more;
        leftPos = Math.max((width - imageWidth - levels.room()) / 2, 0);
        topPos = (height - imageHeight) / 2;
        menu.arrange(firstRow, rows);
        order.setPosition(leftPos + BAR_X, topPos + BUTTON_Y);
        breed.place(leftPos + BAR_X + BUTTON_WIDTH, topPos + BUTTON_Y);
        levels.arrange(leftPos + imageWidth, topPos, width, height);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        firstRow -= (int) Math.signum(scrollY);
        arrange();
        return true;
    }

    @Override
    protected boolean hasClickedOutside(double mouseX, double mouseY, int left, int top, int button) {
        return super.hasClickedOutside(mouseX, mouseY, left, top, button) && !levels.contains(mouseX, mouseY);
    }

    private void updateButtons() {
        breed.update();
        updateOrder();
    }

    /** One button: feeds a dinosaur that is out, or tells a tame one what to do. */
    private void updateOrder() {
        order.setMessage(Component.translatable("container.dinomod." + (!menu.takesOrders() ? "force_feed" : menu.isStaying() ? "follow" : "stay")));
        order.visible = menu.takesOrders() || !menu.isTame();
        order.active = menu.takesOrders() || menu.canForceFeed();
        order.setWidth(!menu.isTame() ? BAR_WIDTH : breed.visible ? BUTTON_WIDTH - breed.getWidth() - BUTTON_GAP : BUTTON_WIDTH);
    }

    /**
     * Turns the breed mode on and off. The heart is full while it is on, and its tooltip says why there are no young ones yet.
     * While she carries some there is nothing to press. Then it is a sign that says how long it still takes.
     */
    private final class HeartButton extends AbstractButton {
        private int right;

        private HeartButton() {
            super(0, 0, HEART_BUTTON_WIDTH, BUTTON_HEIGHT, Component.empty());
        }

        /** Its right side stays where it is when its width changes. */
        private void place(int right, int y) {
            this.right = right;
            setPosition(right - width, y);
        }

        private void update() {
            Breeding.Status status = menu.breeding();
            visible = status != null;
            if (!visible) {
                return;
            }
            active = !menu.isCarrying();
            setWidth(active ? HEART_BUTTON_WIDTH : 2 * MARK_MARGIN + PREGNANT_WIDTH + MARK_GAP + font.width(timeLeft()));
            setX(right - width);
            Component hint = switch (status) {
                case RESTING, CARRYING -> Component.translatable("container.dinomod.breeding." + status.name().toLowerCase(Locale.ROOT), menu.minutesToBreed());
                case ALONE -> Component.translatable("container.dinomod.breeding.alone." + (menu.isFemale() ? "female" : "male"));
                default -> Component.translatable("container.dinomod.breeding." + status.name().toLowerCase(Locale.ROOT));
            };
            if (!hint.equals(getMessage())) {
                setMessage(hint);
                setTooltip(Tooltip.create(hint));
            }
        }

        private Component timeLeft() {
            return menu.breeding() == Breeding.Status.DUE ? Component.translatable("container.dinomod.breeding.due.short")
                : Component.translatable("container.dinomod.breeding.carrying.short", menu.minutesToBreed());
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            if (active) {
                super.renderWidget(graphics, mouseX, mouseY, partialTick);
                return;
            }
            RosterScreen.slot(graphics, getX(), getY(), width, height, RosterScreen.SLOT);
            graphics.blitSprite(PREGNANT, getX() + MARK_MARGIN, getY() + (height - PREGNANT_HEIGHT) / 2, PREGNANT_WIDTH, PREGNANT_HEIGHT);
            graphics.drawString(font, timeLeft(), getX() + MARK_MARGIN + PREGNANT_WIDTH + MARK_GAP, getY() + (height - font.lineHeight) / 2 + 1,
                menu.breeding() == Breeding.Status.CARRYING ? RosterScreen.LIGHT_TEXT : RosterScreen.WARNING);
        }

        @Override
        public void onPress() {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, DinosaurMenu.BREED_BUTTON);
        }

        @Override
        public void renderString(GuiGraphics graphics, Font font, int color) {
            int x = getX() + (width - HEART_SIZE) / 2;
            int y = getY() + (height - HEART_SIZE) / 2;
            graphics.blitSprite(EMPTY_HEART, x, y, HEART_SIZE, HEART_SIZE);
            if (menu.breeding() != Breeding.Status.OFF) {
                graphics.blitSprite(FULL_HEART, x, y, HEART_SIZE, HEART_SIZE);
            }
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput output) {
            defaultButtonNarrationText(output);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        arrange();
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        List<Component> hints = levels.tooltip(mouseX, mouseY);
        if (!hints.isEmpty()) {
            graphics.renderTooltip(font, hints.stream().flatMap(hint -> font.split(hint, BAR_WIDTH).stream()).toList(), mouseX, mouseY);
        }
        if (isHovering(BAR_X, BAR_Y, BAR_WIDTH, BAR_HEIGHT, mouseX, mouseY)) {
            Component hint = menu.isTame() && mouseX < leftPos + FOOD_X ? Component.translatable("container.dinomod.health.hint")
                : Component.translatable("container.dinomod." + (menu.isTame() ? "food" : "taming") + ".hint", ComponentUtils.formatList(favorites(), Component.literal(", ")));
            graphics.renderTooltip(font, font.split(hint, BAR_WIDTH), mouseX, mouseY);
        } else if (menu.takesSaddle() && !menu.hasSaddle() && menu.getCarried().isEmpty() && isHovering(DinosaurMenu.SADDLE_X, DinosaurMenu.SADDLE_Y, 16, 16, mouseX, mouseY)) {
            graphics.renderTooltip(font, menu.isRideable() ? Component.translatable("container.dinomod.saddle.hint")
                : Component.translatable("container.dinomod.basket.hint", menu.slotsInBasket()), mouseX, mouseY);
        } else if (menu.grown() < 1.0F && isHovering(growthX(), titleLabelY, font.width(growth()), font.lineHeight, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(growthHint(), BAR_WIDTH), mouseX, mouseY);
        } else if (titleWidth() < font.width(title) && isHovering(titleLabelX, titleLabelY, titleWidth(), font.lineHeight, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(title, BAR_WIDTH), mouseX, mouseY);
        }
    }

    /** After its name comes whether it is male or female, and on the right its age, as long as it is not grown up. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        int titleWidth = titleWidth();
        if (titleWidth < font.width(title)) {
            graphics.drawString(font, RosterScreen.cut(font, title, titleWidth), titleLabelX, titleLabelY, TEXT_COLOR, false);
        } else {
            graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT_COLOR, false);
        }
        graphics.drawString(font, playerInventoryTitle, inventoryLabelX, inventoryLabelY, TEXT_COLOR, false);
        graphics.drawString(font, sex(), titleLabelX + titleWidth + RosterScreen.SIGN_GAP, titleLabelY, menu.isFemale() ? FEMALE_COLOR : MALE_COLOR, false);
        if (menu.grown() < 1.0F) {
            graphics.drawString(font, growth(), growthX(), titleLabelY, menu.lacksRoom() ? WARNING_COLOR : TEXT_COLOR, false);
        }
    }

    /** Long names are cut, so that the sign behind them and the age always have room. */
    private int titleWidth() {
        int right = menu.grown() < 1.0F ? growthX() - RosterScreen.SIGN_GAP : BAR_X + BAR_WIDTH;
        return Math.min(font.width(title), right - titleLabelX - RosterScreen.SIGN_GAP - font.width(sex()));
    }

    private String sex() {
        return menu.isFemale() ? "\u2640" : "\u2642";
    }

    private Component growth() {
        return Component.translatable("container.dinomod.growth", Mth.floor(menu.grown() * 100.0F));
    }

    private int growthX() {
        return BAR_X + BAR_WIDTH - font.width(growth());
    }

    private Component growthHint() {
        if (menu.lacksRoom()) {
            return Component.translatable("container.dinomod.growth.no_room");
        }
        Component stage = Component.translatable("growth.dinomod.stage." + GrowthStage.of(menu.grown()).getSerializedName());
        return menu.isGrowing() ? Component.translatable("container.dinomod.growth.hint", stage, menu.minutesToGrow())
            : Component.translatable("container.dinomod.growth.paused", stage);
    }

    private List<Component> favorites() {
        return BuiltInRegistries.ITEM.getOrCreateTag(Diet.favorites(menu.species())).stream().map(item -> item.value().getDescription()).toList();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        renderPanel(graphics);
        coverClosedSlots(graphics);
        levels.render(graphics);
        if (menu.takesSaddle()) {
            graphics.blit(BACKGROUND, leftPos + DinosaurMenu.SADDLE_X - 1, topPos + DinosaurMenu.SADDLE_Y - 1,
                menu.hasSaddle() ? SLOT_U : SLOT_U + SLOT_SIZE, 0, SLOT_SIZE, SLOT_SIZE);
        }
        if (menu.isTame()) {
            graphics.blit(BACKGROUND, leftPos + BAR_X + HALF_WIDTH, topPos + BAR_Y - 1, DIVIDER_U, 0, DIVIDER_WIDTH, BAR_HEIGHT + 2);
            drawBar(graphics, BAR_X, HALF_WIDTH, HEALTH_BAR_V, "health", menu.share());
            drawBar(graphics, FOOD_X, HALF_WIDTH, FOOD_BAR_V, "food", menu.food());
        } else {
            drawBar(graphics, BAR_X, BAR_WIDTH, FOOD_BAR_V, "taming", menu.share());
        }
    }

    /** The texture has the usual rows. More of them go in between. */
    private void renderPanel(GuiGraphics graphics) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, TOP_HEIGHT);
        for (int row = DinosaurMenu.ROWS; row < rows; row++) {
            graphics.blit(BACKGROUND, leftPos, topPos + DinosaurMenu.DINOSAUR_TOP - 1 + row * DinosaurMenu.SLOT_SIZE, 0, DinosaurMenu.DINOSAUR_TOP - 1, imageWidth, DinosaurMenu.SLOT_SIZE);
        }
        graphics.blit(BACKGROUND, leftPos, topPos + imageHeight - (HEIGHT - TOP_HEIGHT), 0, TOP_HEIGHT, imageWidth, HEIGHT - TOP_HEIGHT);
        if (rows < allRows()) {
            int top = topPos + DinosaurMenu.DINOSAUR_TOP - 1;
            int size = rows * DinosaurMenu.SLOT_SIZE;
            graphics.fill(leftPos + SCROLLER_X, top, leftPos + SCROLLER_X + SCROLLER_WIDTH, top + size, SCROLLER_TROUGH);
            graphics.fill(leftPos + SCROLLER_X, top + size * firstRow / allRows(), leftPos + SCROLLER_X + SCROLLER_WIDTH, top + size * (firstRow + rows) / allRows(), SCROLLER);
        }
    }

    /** The frames of slots that need the saddle are part of the background. */
    private void coverClosedSlots(GuiGraphics graphics) {
        int rows = Math.min(menu.openSlots() / DinosaurMenu.COLUMNS, DinosaurMenu.ROWS);
        int left = leftPos + DinosaurMenu.LEFT - 1;
        int top = topPos + DinosaurMenu.DINOSAUR_TOP - 1;
        graphics.fill(left, top + rows * DinosaurMenu.SLOT_SIZE, left + DinosaurMenu.COLUMNS * DinosaurMenu.SLOT_SIZE, top + DinosaurMenu.ROWS * DinosaurMenu.SLOT_SIZE, PANEL_COLOR);
    }

    private void drawBar(GuiGraphics graphics, int x, int width, int v, String name, float share) {
        graphics.blit(BACKGROUND, leftPos + x, topPos + BAR_Y, 0, v, Mth.ceil(width * share), BAR_HEIGHT);
        Component label = Component.translatable("container.dinomod." + name, Mth.floor(share * 100.0F));
        graphics.drawCenteredString(font, label, leftPos + x + width / 2, topPos + BAR_Y + 2, 0xFFFFFF);
    }
}
