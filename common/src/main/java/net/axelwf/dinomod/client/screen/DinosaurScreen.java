package net.axelwf.dinomod.client.screen;

import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.inventory.DinosaurMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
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

    private Button forceFeed;

    public DinosaurScreen(DinosaurMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 204;
        inventoryLabelY = 111;
    }

    @Override
    protected void init() {
        super.init();
        forceFeed = addRenderableWidget(Button.builder(Component.translatable("container.dinomod.force_feed"),
                button -> minecraft.gameMode.handleInventoryButtonClick(menu.containerId, DinosaurMenu.FORCE_FEED_BUTTON))
            .bounds(leftPos + BAR_X, topPos + BUTTON_Y, BAR_WIDTH, BUTTON_HEIGHT).build());
        forceFeed.active = menu.canForceFeed();
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        forceFeed.active = menu.canForceFeed();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (isHovering(BAR_X, BAR_Y, BAR_WIDTH, BAR_HEIGHT, mouseX, mouseY)) {
            Component hint = Component.translatable("container.dinomod." + (menu.isTame() ? "health" : "taming") + ".hint");
            graphics.renderTooltip(font, font.split(hint, BAR_WIDTH), mouseX, mouseY);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        graphics.blit(BACKGROUND, leftPos, topPos, 0, 0, imageWidth, imageHeight);
        int filled = Mth.ceil(BAR_WIDTH * menu.share());
        graphics.blit(BACKGROUND, leftPos + BAR_X, topPos + BAR_Y, 0, menu.isTame() ? HEALTH_BAR_V : TAMING_BAR_V, filled, BAR_HEIGHT);
        Component label = Component.translatable("container.dinomod." + (menu.isTame() ? "health" : "taming"), Mth.floor(menu.share() * 100.0F));
        graphics.drawCenteredString(font, label, leftPos + BAR_X + BAR_WIDTH / 2, topPos + BAR_Y + 2, 0xFFFFFF);
    }
}
