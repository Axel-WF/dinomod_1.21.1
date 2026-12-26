package net.axelwf.dinomod.client.screen;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import java.util.ArrayList;
import java.util.List;
import java.util.function.BooleanSupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.animation.Bounds;
import net.axelwf.dinomod.client.renderer.StandFigure;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.zoo.Exhibit;
import net.axelwf.dinomod.zoo.SkeletonStandBlock;
import net.axelwf.dinomod.zoo.SkeletonStandBlockEntity;
import net.axelwf.dinomod.zoo.SkeletonStandMenu;
import net.axelwf.dinomod.zoo.StandPose;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractButton;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** What is on a stand, how it looks and how it stands, with a picture of it, because nobody sees all of a giant from there. */
public final class SkeletonStandScreen extends AbstractContainerScreen<SkeletonStandMenu> {
    private static final int WIDTH = 196;
    private static final int HEIGHT = 186;
    private static final int MARGIN = 8;
    private static final int PICTURE_Y = 18;
    private static final int PICTURE_WIDTH = 84;
    private static final int PICTURE_HEIGHT = 70;
    private static final int COLUMN = SkeletonStandMenu.SLOT_X - 1;
    private static final int RIGHT = WIDTH - MARGIN;
    private static final int BUTTON = 20;
    private static final int ICON = 16;
    private static final int LOOKS_Y = 18;
    private static final int POSE_Y = 43;
    private static final int TURN_Y = 68;
    private static final int SLOT_SIZE = 18;
    /** Around the look it has right now. */
    private static final int CHOSEN = 0xFFFFE070;
    /** The picture is taken from the side of the sign, a bit from the left and from above. */
    private static final Quaternionf VIEW = Axis.XP.rotationDegrees(12.0F).mul(Axis.YP.rotationDegrees(35.0F));
    /** How much of its frame it fills. */
    private static final float FILL = 0.9F;
    /** So far in front of the frame that nothing of it ends up behind that. */
    private static final float DEPTH = 120.0F;

    private final List<IconButton> buttons = new ArrayList<>();
    private Shown shown = new Shown(ItemStack.EMPTY, false, StandPose.STANDING, 0, false, false);
    private @Nullable StandFigure figure;
    /** The box around it in the picture. Null if there is none. */
    private @Nullable Bounds seen;

    /** Everything the picture depends on. */
    private record Shown(ItemStack item, boolean embalmed, StandPose pose, int turn, boolean behind, boolean hanging) {
        private static Shown of(SkeletonStandMenu menu) {
            return new Shown(menu.item(), menu.isEmbalmed(), menu.pose(), menu.turn(), menu.isBehind(), menu.isHanging());
        }
    }

    public SkeletonStandScreen(SkeletonStandMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
        inventoryLabelX = SkeletonStandMenu.INVENTORY_X;
        inventoryLabelY = SkeletonStandMenu.INVENTORY_Y - 11;
    }

    @Override
    protected void init() {
        super.init();
        buttons.clear();
        buttons.add(addRenderableWidget(new EmbalmedButton(leftPos + RIGHT - BUTTON, topPos + LOOKS_Y)));
        add(RIGHT - 2 * BUTTON - 2, LOOKS_Y, "skeleton", SkeletonStandMenu.SKELETON_BUTTON, () -> exhibit() != null && exhibit().canBe(false), () -> !menu.isEmbalmed());
        buttons.add(addRenderableWidget(new PlaceButton(leftPos + RIGHT - 3 * BUTTON - 4, topPos + LOOKS_Y)));
        add(COLUMN, POSE_Y, "pose_back", SkeletonStandMenu.POSE_BACK_BUTTON, this::hasPoses, () -> false);
        add(RIGHT - BUTTON, POSE_Y, "pose_forward", SkeletonStandMenu.POSE_FORWARD_BUTTON, this::hasPoses, () -> false);
        buttons.add(addRenderableWidget(new TurnButton(leftPos + COLUMN, topPos + TURN_Y, "turn_left", SkeletonStandMenu.TURN_LEFT_BUTTON, SkeletonStandMenu.QUARTER_LEFT_BUTTON)));
        buttons.add(addRenderableWidget(new TurnButton(leftPos + RIGHT - BUTTON, topPos + TURN_Y, "turn_right", SkeletonStandMenu.TURN_RIGHT_BUTTON, SkeletonStandMenu.QUARTER_RIGHT_BUTTON)));
        buttons.forEach(IconButton::update);
    }

    private void add(int x, int y, String name, int id, BooleanSupplier possible, BooleanSupplier chosen) {
        buttons.add(addRenderableWidget(new IconButton(leftPos + x, topPos + y, name, id, possible, chosen)));
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        buttons.forEach(IconButton::update);
    }

    private @Nullable Exhibit exhibit() {
        return Exhibit.from(menu.item());
    }

    private boolean hasPoses() {
        return exhibit() != null && !menu.isHanging();
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
        if (menu.item().isEmpty() && menu.getCarried().isEmpty() && isHovering(SkeletonStandMenu.SLOT_X, SkeletonStandMenu.SLOT_Y, ICON, ICON, mouseX, mouseY)) {
            graphics.renderTooltip(font, Component.translatable("stand.dinomod.slot" + (menu.isHanging() ? ".hanging" : "")), mouseX, mouseY);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        super.renderLabels(graphics, mouseX, mouseY);
        label(graphics, exhibit() == null ? Component.empty() : Component.translatable("stand.dinomod.pose." + menu.pose().getSerializedName()), POSE_Y);
        label(graphics, Component.translatable("stand.dinomod.turn", menu.turn() * 360 / SkeletonStandBlockEntity.TURNS), TURN_Y);
    }

    /** Between two buttons. */
    private void label(GuiGraphics graphics, Component text, int y) {
        RosterScreen.small(graphics, font, text, COLUMN + BUTTON + 1, y + (BUTTON - font.lineHeight) / 2 + 1, RIGHT - COLUMN - 2 * BUTTON - 2, RosterScreen.TEXT, false);
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        RosterScreen.panel(graphics, leftPos, topPos, WIDTH, HEIGHT);
        for (Slot slot : menu.slots) {
            RosterScreen.slot(graphics, leftPos + slot.x - 1, topPos + slot.y - 1, SLOT_SIZE, SLOT_SIZE, RosterScreen.SLOT);
        }
        if (menu.item().isEmpty()) {
            graphics.blitSprite(icon("empty_slot"), leftPos + SkeletonStandMenu.SLOT_X, topPos + SkeletonStandMenu.SLOT_Y, ICON, ICON);
        }
        RosterScreen.slot(graphics, leftPos + MARGIN, topPos + PICTURE_Y, PICTURE_WIDTH, PICTURE_HEIGHT, RosterScreen.SLOT);
        updateFigure();
        if (figure != null) {
            renderPicture(graphics, leftPos + MARGIN + 1, topPos + PICTURE_Y + 1, PICTURE_WIDTH - 2, PICTURE_HEIGHT - 2);
        }
    }

    private static ResourceLocation icon(String name) {
        return DinoMod.id("skeleton_stand/" + name);
    }

    private void updateFigure() {
        Shown now = Shown.of(menu);
        if (now.equals(shown) && (figure == null || !figure.isOutdated())) {
            return;
        }
        shown = now;
        Exhibit exhibit = exhibit();
        // The slot and the settings arrive one after the other, so for a moment they may not fit together.
        figure = exhibit == null || !now.pose().suits(exhibit) || !exhibit.canBe(now.embalmed()) ? null
            : StandFigure.of(exhibit, now.embalmed(), now.pose(), now.turn(), now.behind(), now.hanging(), minecraft.level);
        seen = figure == null ? null : figure.bounds(new Matrix4f().rotation(VIEW));
    }

    /** The whole stand, as big as it fits, from the side of the sign. */
    private void renderPicture(GuiGraphics graphics, int x, int y, int width, int height) {
        Vector3f middle = new Vector3f(seen.max()).add(seen.min()).mul(-0.5F);
        float scale = FILL * Math.min(width / (seen.max().x - seen.min().x), height / (seen.max().y - seen.min().y));
        PoseStack pose = graphics.pose();
        graphics.flush();
        graphics.enableScissor(x, y, x + width, y + height);
        pose.pushPose();
        pose.translate(x + width / 2.0F, y + height / 2.0F, DEPTH);
        // Screens count downwards.
        pose.scale(scale, -scale, scale);
        pose.translate(middle.x, middle.y, middle.z);
        pose.mulPose(VIEW);
        Lighting.setupForEntityInInventory();
        figure.draw(pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT);
        pose.translate(-0.5F, 0.0F, -0.5F);
        BlockState stand = ModBlocks.SKELETON_STAND.get().defaultBlockState().setValue(SkeletonStandBlock.FACING, Direction.SOUTH).setValue(SkeletonStandBlock.HANGING, menu.isHanging());
        minecraft.getBlockRenderer().renderSingleBlock(stand, pose, graphics.bufferSource(), LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY);
        graphics.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
        graphics.disableScissor();
    }

    private class IconButton extends AbstractButton {
        private final int id;
        private final BooleanSupplier possible;
        private final BooleanSupplier chosen;
        private String icon;

        /** @param name of its picture, and of its text */
        private IconButton(int x, int y, String name, int id, BooleanSupplier possible, BooleanSupplier chosen) {
            super(x, y, BUTTON, BUTTON, Component.empty());
            this.id = id;
            this.possible = possible;
            this.chosen = chosen;
            show(name);
        }

        void show(String name) {
            icon = name;
            explain(name);
        }

        void explain(String text) {
            Component message = Component.translatable("stand.dinomod.button." + text);
            if (!message.equals(getMessage())) {
                setMessage(message);
                setTooltip(Tooltip.create(message));
            }
        }

        void update() {
            active = possible.getAsBoolean();
        }

        int id() {
            return id;
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
            if (active && chosen.getAsBoolean()) {
                graphics.renderOutline(getX(), getY(), width, height, CHOSEN);
            }
            graphics.setColor(1.0F, 1.0F, 1.0F, active ? 1.0F : 0.4F);
            graphics.blitSprite(icon(icon), getX() + (BUTTON - ICON) / 2, getY() + (BUTTON - ICON) / 2, ICON, ICON);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }

        /** The picture says it all. */
        @Override
        public void renderString(GuiGraphics graphics, Font font, int color) {
        }

        @Override
        public void onPress() {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id());
        }

        @Override
        protected void updateWidgetNarration(NarrationElementOutput narration) {
            defaultButtonNarrationText(narration);
        }
    }

    /** Says why it does not work for a fossil. */
    private final class EmbalmedButton extends IconButton {
        private EmbalmedButton(int x, int y) {
            super(x, y, "embalmed", SkeletonStandMenu.EMBALMED_BUTTON, () -> exhibit() != null && exhibit().canBe(true), menu::isEmbalmed);
        }

        @Override
        void update() {
            super.update();
            explain(exhibit() != null && exhibit().fossil() ? "embalmed.fossil" : "embalmed");
        }
    }

    /** Shows where it stands now. */
    private final class PlaceButton extends IconButton {
        private PlaceButton(int x, int y) {
            super(x, y, "place_on", SkeletonStandMenu.PLACE_BUTTON, SkeletonStandScreen.this::hasPoses, () -> false);
        }

        @Override
        void update() {
            super.update();
            show(menu.isBehind() ? "place_behind" : "place_on");
        }
    }

    /** Turns by a quarter with shift. */
    private final class TurnButton extends IconButton {
        private final int quarter;

        private TurnButton(int x, int y, String name, int id, int quarter) {
            super(x, y, name, id, () -> exhibit() != null, () -> false);
            this.quarter = quarter;
        }

        @Override
        int id() {
            return hasShiftDown() ? quarter : super.id();
        }
    }
}
