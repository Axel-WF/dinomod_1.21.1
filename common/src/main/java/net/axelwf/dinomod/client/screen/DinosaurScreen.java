package net.axelwf.dinomod.client.screen;

import java.util.List;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.Diet;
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
    /** The filled bars lie under the background in the texture. */
    private static final int TAMING_BAR_V = 208;
    private static final int HEALTH_BAR_V = TAMING_BAR_V + BAR_HEIGHT;
    private static final int BUTTON_Y = 32;
    private static final int BUTTON_HEIGHT = 18;
    private static final int BUTTON_WIDTH = 140;
    /** The saddle slot's frame lies right of the background in the texture, first plain, then with a picture. */
    private static final int SLOT_U = 176;
    private static final int SLOT_SIZE = 18;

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
            Component hint = menu.isTame() ? Component.translatable("container.dinomod.health.hint")
                : Component.translatable("container.dinomod.taming.hint", ComponentUtils.formatList(favorites(), Component.literal(", ")));
            graphics.renderTooltip(font, font.split(hint, BAR_WIDTH), mouseX, mouseY);
        } else if (menu.isTame() && !menu.hasSaddle() && menu.getCarried().isEmpty() && isHovering(DinosaurMenu.SADDLE_X, DinosaurMenu.SADDLE_Y, 16, 16, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable("container.dinomod.saddle.hint"), mouseX, mouseY);
        }
    }

    private List<Component> favorites() {
        return BuiltInRegistries.ITEM.getOrCreateTag(Diet.favorites(menu.species())).stream().map(item -> item.value().getDescription()).toList();
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        if (menu.isTame()) {
            graphics.blit(BACKGROUND, leftPos + DinosaurMenu.SADDLE_X - 1, topPos + DinosaurMenu.SADDLE_Y - 1,
                menu.hasSaddle() ? SLOT_U : SLOT_U + SLOT_SIZE, 0, SLOT_SIZE, SLOT_SIZE);
        }
        int filled = Mth.ceil(BAR_WIDTH * menu.share());
        graphics.blit(BACKGROUND, leftPos + BAR_X, topPos + BAR_Y, 0, menu.isTame() ? HEALTH_BAR_V : TAMING_BAR_V, filled, BAR_HEIGHT);
        Component label = Component.translatable("container.dinomod." + (menu.isTame() ? "health" : "taming"), Mth.floor(menu.share() * 100.0F));
        graphics.drawCenteredString(font, label, leftPos + BAR_X + BAR_WIDTH / 2, topPos + BAR_Y + 2, 0xFFFFFF);
    }
}
