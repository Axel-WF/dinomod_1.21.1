package net.axelwf.dinomod.client.screen;

import java.util.List;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.Diet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.inventory.DinosaurMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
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
    /** The saddle slot's frame lies right of the background in the texture, first plain, then with a picture. */
    private static final int SLOT_U = 176;
    private static final int SLOT_SIZE = 18;
    /** Right of those is what splits the bar in two, with its frame. */
    private static final int DIVIDER_U = SLOT_U + 2 * SLOT_SIZE;
    private static final int DIVIDER_WIDTH = BAR_WIDTH - 2 * HALF_WIDTH;

    private static final int PANEL_COLOR = 0xFFC6C6C6;
    private static final int TEXT_COLOR = 0x404040;
    private static final int WARNING_COLOR = 0xB02020;
    private static final int FEMALE_COLOR = 0xB03A78;
    private static final int MALE_COLOR = 0x2A5DB0;

    private Button order;

    public DinosaurScreen(DinosaurMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 204;
        inventoryLabelY = 111;
    }

    @Override
    protected void init() {
        super.init();
        order = addRenderableWidget(Button.builder(Component.empty(),
                button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, menu.takesOrders() ? DinosaurMenu.STAY_BUTTON : DinosaurMenu.FORCE_FEED_BUTTON))
            .bounds(leftPos + BAR_X, topPos + BUTTON_Y, BUTTON_WIDTH, BUTTON_HEIGHT).build());
        updateOrder();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        updateOrder();
    }

    /** One button: feeds a dinosaur that is out, or tells a tame one what to do. */
    private void updateOrder() {
        order.setMessage(Component.translatable("container.dinomod." + (!menu.takesOrders() ? "force_feed" : menu.isStaying() ? "follow" : "stay")));
        order.active = menu.takesOrders() || menu.canForceFeed();
        order.setWidth(menu.isTame() ? BUTTON_WIDTH : BAR_WIDTH);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(BAR_X, BAR_Y, BAR_WIDTH, BAR_HEIGHT, mouseX, mouseY)) {
            Component hint = menu.isTame() && mouseX < leftPos + FOOD_X ? Component.translatable("container.dinomod.health.hint")
                : Component.translatable("container.dinomod." + (menu.isTame() ? "food" : "taming") + ".hint", ComponentUtils.formatList(favorites(), Component.literal(", ")));
            graphics.renderTooltip(font, font.split(hint, BAR_WIDTH), mouseX, mouseY);
        } else if (menu.isTame() && !menu.hasSaddle() && menu.getCarried().isEmpty() && isHovering(DinosaurMenu.SADDLE_X, DinosaurMenu.SADDLE_Y, 16, 16, mouseX, mouseY)) {
            graphics.renderTooltip(font, menu.isRideable() ? Component.translatable("container.dinomod.saddle.hint")
                : Component.translatable("container.dinomod.basket.hint", DinosaurEntity.INVENTORY_SIZE - menu.openSlots()), mouseX, mouseY);
        } else if (menu.grown() < 1.0F && isHovering(growthX(), titleLabelY, font.width(growth()), font.lineHeight, mouseX, mouseY)) {
            graphics.renderTooltip(font, font.split(growthHint(), BAR_WIDTH), mouseX, mouseY);
        }
    }

    /** After its name comes whether it is male or female, and on the right its age, as long as it is not grown up. */
    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        graphics.drawString(font, menu.isFemale() ? "\u2640" : "\u2642", titleLabelX + font.width(title) + 3, titleLabelY, menu.isFemale() ? FEMALE_COLOR : MALE_COLOR, false);
        if (menu.grown() < 1.0F) {
            graphics.drawString(font, growth(), growthX(), titleLabelY, menu.lacksRoom() ? WARNING_COLOR : TEXT_COLOR, false);
        }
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
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        coverClosedSlots(graphics);
        if (menu.isTame()) {
            graphics.blit(BACKGROUND, leftPos + DinosaurMenu.SADDLE_X - 1, topPos + DinosaurMenu.SADDLE_Y - 1,
                menu.hasSaddle() ? SLOT_U : SLOT_U + SLOT_SIZE, 0, SLOT_SIZE, SLOT_SIZE);
            graphics.blit(BACKGROUND, leftPos + BAR_X + HALF_WIDTH, topPos + BAR_Y - 1, DIVIDER_U, 0, DIVIDER_WIDTH, BAR_HEIGHT + 2);
            drawBar(graphics, BAR_X, HALF_WIDTH, HEALTH_BAR_V, "health", menu.share());
            drawBar(graphics, FOOD_X, HALF_WIDTH, FOOD_BAR_V, "food", menu.food());
        } else {
            drawBar(graphics, BAR_X, BAR_WIDTH, FOOD_BAR_V, "taming", menu.share());
        }
    }

    /** The frames of slots that need the saddle are part of the background. */
    private void coverClosedSlots(GuiGraphics graphics) {
        int rows = menu.openSlots() / DinosaurMenu.COLUMNS;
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
