package net.axelwf.dinomod.client.screen;

import com.mojang.blaze3d.platform.Lighting;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.architectury.networking.NetworkManager;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.client.renderer.HologramFigure;
import net.axelwf.dinomod.client.renderer.Portraits;
import net.axelwf.dinomod.compendium.Coat;
import net.axelwf.dinomod.network.ChooseHologramPayload;
import net.axelwf.dinomod.network.HologramPayload;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.zoo.Hologram;
import net.minecraft.Util;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;
import org.joml.Matrix4f;
import org.joml.Vector3f;

/** Chooses what a projector shows: the animals on the left, and the chosen one on the right as it looks above the block. */
public final class HologramScreen extends Screen {
    private static final int WIDTH = 256;
    private static final int HEIGHT = 160;
    private static final int MARGIN = 8;
    private static final int TOP = 18;
    private static final int COLUMNS = 3;
    private static final int ROWS = 4;
    private static final int CELL_WIDTH = 32;
    private static final int CELL_HEIGHT = 33;
    private static final int SCROLLBAR = 6;
    private static final int RIGHT = 118;
    private static final int RIGHT_WIDTH = WIDTH - MARGIN - RIGHT;
    private static final int PICTURE_HEIGHT = 84;
    private static final int POSE_Y = TOP + PICTURE_HEIGHT + 4;
    private static final int LOOKS_Y = POSE_Y + 24;
    private static final int BUTTON = 20;
    private static final int ICON = 16;
    private static final int COATS_X = RIGHT + 2 * BUTTON + 6;
    private static final int COAT = 11;
    /** Behind the picture, so that light looks like light. */
    private static final int NIGHT = 0xFF0A101C;
    private static final int HOVERED = 0xFFA5B0C8;
    /** Around what is chosen right now. */
    private static final int CHOSEN = 0xFFFFE070;
    private static final int COAT_EDGE = 0xFF373737;
    private static final int SCROLLER = 0xFFDDDDDD;
    /** How much of its frame its box fills, and that is a bit bigger than itself. */
    private static final float FILL = 1.1F;
    /** So far in front of its frame that nothing of it ends up behind that. */
    private static final float DEPTH = 150.0F;
    private static final float PITCH = 10.0F;
    /** Seconds until it has turned around once. */
    private static final float TURN = 24.0F;

    private final BlockPos projector;
    private final Map<EntityType<?>, List<Coat>> looks;
    private final List<EntityType<?>> animals;
    private final List<IconButton> buttons = new ArrayList<>();
    private @Nullable Hologram shown;
    private @Nullable HologramFigure figure;
    private int left;
    private int top;
    private int scroll;

    public HologramScreen(HologramPayload payload) {
        super(ModBlocks.HOLOGRAM_PROJECTOR.get().getName());
        projector = payload.projector();
        looks = payload.animals();
        animals = looks.keySet().stream().sorted(Comparator.comparing((EntityType<?> type) -> type.getDescription().getString())).toList();
        shown = payload.shown().orElse(null);
    }

    @Override
    protected void init() {
        left = (width - WIDTH) / 2;
        top = (height - HEIGHT) / 2;
        buttons.clear();
        add(RIGHT, POSE_Y, "skeleton_stand/pose_back", "stand.dinomod.button.pose_back", () -> shown != null, () -> turnPose(-1));
        add(RIGHT + RIGHT_WIDTH - BUTTON, POSE_Y, "skeleton_stand/pose_forward", "stand.dinomod.button.pose_forward", () -> shown != null, () -> turnPose(1));
        add(RIGHT, LOOKS_Y, null, null, () -> shown != null, () -> choose(new Hologram(shown.species(), !shown.female(), shown.coat(), shown.pose(), shown.real())));
        add(RIGHT + BUTTON + 2, LOOKS_Y, null, null, () -> shown != null, () -> choose(new Hologram(shown.species(), shown.female(), shown.coat(), shown.pose(), !shown.real())));
        add(RIGHT + RIGHT_WIDTH - BUTTON, LOOKS_Y, "hologram/off", "hologram.dinomod.off", () -> shown != null, () -> choose(null));
        update();
    }

    private void add(int x, int y, @Nullable String icon, @Nullable String text, BooleanSupplier possible, Runnable press) {
        IconButton button = addRenderableWidget(new IconButton(left + x, top + y, possible, press));
        if (icon != null) {
            button.show(icon, text);
        }
        buttons.add(button);
    }

    private void update() {
        boolean female = shown != null && shown.female();
        buttons.get(2).show(female ? "hologram/female" : "hologram/male", female ? "hologram.dinomod.female" : "hologram.dinomod.male");
        boolean real = shown != null && shown.real();
        buttons.get(3).show(real ? "hologram/real" : "hologram/small", real ? "hologram.dinomod.real" : "hologram.dinomod.small");
        buttons.forEach(button -> button.active = button.possible.getAsBoolean());
    }

    private void turnPose(int step) {
        choose(shown.with(shown.pose().next(shown.exhibit(), step)));
    }

    private void choose(@Nullable Hologram hologram) {
        shown = hologram == null ? null : hologram.fitting();
        NetworkManager.sendToServer(new ChooseHologramPayload(projector, Optional.ofNullable(shown)));
        update();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    // ---- drawing

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        RosterScreen.panel(graphics, left, top, WIDTH, HEIGHT);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Portraits.beginFrame();
        graphics.drawString(font, title, left + MARGIN, top + 6, RosterScreen.TEXT, false);
        renderAnimals(graphics, mouseX, mouseY);
        RosterScreen.slot(graphics, left + RIGHT, top + TOP, RIGHT_WIDTH, PICTURE_HEIGHT, NIGHT);
        if (shown == null) {
            write(graphics, Component.translatable(animals.isEmpty() ? "hologram.dinomod.none" : "hologram.dinomod.choose"), left + RIGHT + RIGHT_WIDTH / 2, top + TOP + PICTURE_HEIGHT / 2, RIGHT_WIDTH - 12);
        } else {
            renderFigure(graphics);
            RosterScreen.small(graphics, font, Component.translatable("stand.dinomod.pose." + shown.pose().getSerializedName()), left + RIGHT + BUTTON + 2, top + POSE_Y + 7, RIGHT_WIDTH - 2 * BUTTON - 4, RosterScreen.TEXT, false);
            renderCoats(graphics, mouseX, mouseY);
        }
    }

    /** In the middle of a place, on as many lines as it needs. */
    private void write(GuiGraphics graphics, Component text, int x, int y, int width) {
        var lines = font.split(text, width);
        for (int i = 0; i < lines.size(); i++) {
            graphics.drawCenteredString(font, lines.get(i), x, y - lines.size() * 5 + i * 10, 0xFF9AE8FF);
        }
    }

    private void renderAnimals(GuiGraphics graphics, int mouseX, int mouseY) {
        int hovered = animalAt(mouseX, mouseY);
        int scale = (int) minecraft.getWindow().getGuiScale();
        for (int i = 0; i < ROWS * COLUMNS; i++) {
            int number = scroll * COLUMNS + i;
            int x = left + MARGIN + i % COLUMNS * CELL_WIDTH;
            int y = top + TOP + i / COLUMNS * CELL_HEIGHT;
            RosterScreen.slot(graphics, x, y, CELL_WIDTH - 1, CELL_HEIGHT - 1, number == hovered ? HOVERED : RosterScreen.SLOT);
            if (number >= animals.size()) {
                continue;
            }
            EntityType<?> animal = animals.get(number);
            Portraits.Picture picture = Portraits.get(Portraits.Shot.of(animal, Portraits.YAW, Portraits.PITCH, (CELL_WIDTH - 3) * scale, (CELL_HEIGHT - 3) * scale));
            if (picture != null) {
                RenderSystem.enableBlend();
                graphics.pose().pushPose();
                graphics.pose().translate(x + 1, y + 1, 0.0F);
                graphics.pose().scale(1.0F / scale, 1.0F / scale, 1.0F);
                graphics.blit(picture.texture(), 0, 0, 0.0F, 0.0F, picture.width(), picture.height(), picture.width(), picture.height());
                graphics.pose().popPose();
            }
            if (shown != null && shown.species() == animal) {
                graphics.renderOutline(x, y, CELL_WIDTH - 1, CELL_HEIGHT - 1, CHOSEN);
            }
            if (number == hovered) {
                setTooltipForNextRenderPass(animal.getDescription());
            }
        }
        if (mostScroll() > 0) {
            int x = left + MARGIN + COLUMNS * CELL_WIDTH + 2;
            int length = ROWS * CELL_HEIGHT - 1;
            int size = Math.max(length * ROWS / (mostScroll() + ROWS), 8);
            int from = top + TOP + (length - size) * scroll / mostScroll();
            graphics.fill(x, top + TOP, x + SCROLLBAR, top + TOP + length, COAT_EDGE);
            graphics.fill(x, from, x + SCROLLBAR, from + size, SCROLLER);
        }
    }

    /** As big as it fits, in its real light. */
    private void renderFigure(GuiGraphics graphics) {
        if (figure == null || !figure.hologram().equals(shown) || figure.isOutdated()) {
            figure = new HologramFigure(shown, minecraft.level);
        }
        figure.advance(Util.getMillis() / 50.0, true);
        int x = left + RIGHT + 1;
        int y = top + TOP + 1;
        int wide = RIGHT_WIDTH - 2;
        int high = PICTURE_HEIGHT - 2;
        float tall = figure.box().max().y - figure.lift();
        float scale = FILL * Math.min(wide / (2.0F * figure.box().max().x), high / tall);
        PoseStack pose = graphics.pose();
        graphics.flush();
        graphics.enableScissor(x, y, x + wide, y + high);
        pose.pushPose();
        pose.translate(x + wide / 2.0F, y + high / 2.0F, DEPTH);
        // Screens count downwards.
        pose.scale(scale, -scale, scale);
        pose.mulPose(Axis.XP.rotationDegrees(PITCH));
        pose.mulPose(Axis.YP.rotationDegrees(figure.seconds() * 360.0F / TURN % 360.0F));
        // There is some room above it in its box.
        pose.translate(0.0F, -figure.lift() - tall * 0.42F, 0.0F);
        Lighting.setupForEntityInInventory();
        Vector3f eye = new Matrix4f(pose.last().pose()).invert().transformPosition(new Vector3f(x + wide / 2.0F, y + high / 2.0F, 10000.0F));
        figure.draw(pose.last(), graphics.bufferSource(), eye);
        graphics.flush();
        Lighting.setupFor3DItems();
        pose.popPose();
        graphics.disableScissor();
    }

    /** Its usual colors, and those that the player knows. */
    private void renderCoats(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Coat> coats = looks.getOrDefault(shown.species(), List.of());
        int hovered = coatAt(mouseX, mouseY);
        for (int i = 0; i < coats.size(); i++) {
            Coat coat = coats.get(i);
            int x = left + COATS_X + i * COAT;
            int y = top + LOOKS_Y + 5;
            boolean chosen = shown.coat().filter(coat::equals).isPresent();
            graphics.fill(x, y, x + COAT - 1, y + COAT - 1, chosen ? CHOSEN : i == hovered ? 0xFFFFFFFF : COAT_EDGE);
            // Two corners, like in the compendium.
            graphics.fill(x + 1, y + 1, x + COAT - 2, y + COAT - 2, 0xFF000000 | coat.accent().rgb());
            for (int row = 0; row < COAT - 3; row++) {
                graphics.fill(x + 1, y + 1 + row, x + 2 + row, y + 2 + row, 0xFF000000 | coat.body().rgb());
            }
            if (i == hovered) {
                setTooltipForNextRenderPass(chosen ? Component.translatable("hologram.dinomod.usual") : coat.title());
            }
        }
    }

    // ---- clicks

    private int mostScroll() {
        return Math.max(Mth.positiveCeilDiv(animals.size(), COLUMNS) - ROWS, 0);
    }

    /** -1 if there is nobody. */
    private int animalAt(double mouseX, double mouseY) {
        int column = Mth.floor((mouseX - left - MARGIN) / CELL_WIDTH);
        int row = Mth.floor((mouseY - top - TOP) / CELL_HEIGHT);
        int number = (scroll + row) * COLUMNS + column;
        return column >= 0 && column < COLUMNS && row >= 0 && row < ROWS && number < animals.size() ? number : -1;
    }

    private int coatAt(double mouseX, double mouseY) {
        int number = Mth.floor((mouseX - left - COATS_X) / COAT);
        int down = Mth.floor(mouseY - top - LOOKS_Y - 5);
        return shown != null && number >= 0 && number < looks.getOrDefault(shown.species(), List.of()).size() && down >= 0 && down < COAT - 1 ? number : -1;
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int animal = animalAt(mouseX, mouseY);
        int coat = coatAt(mouseX, mouseY);
        if (animal < 0 && coat < 0) {
            return super.mouseClicked(mouseX, mouseY, button);
        }
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        if (animal >= 0) {
            choose(Hologram.of(animals.get(animal), shown != null && shown.real()));
        } else {
            Optional<Coat> wish = Optional.of(looks.get(shown.species()).get(coat));
            // A second click takes it away again.
            choose(new Hologram(shown.species(), shown.female(), wish.equals(shown.coat()) ? Optional.empty() : wish, shown.pose(), shown.real()));
        }
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, mostScroll());
        return true;
    }

    private static final class IconButton extends Button {
        private final BooleanSupplier possible;
        private ResourceLocation icon;

        private IconButton(int x, int y, BooleanSupplier possible, Runnable press) {
            super(x, y, BUTTON, BUTTON, Component.empty(), button -> press.run(), DEFAULT_NARRATION);
            this.possible = possible;
        }

        private void show(String icon, String text) {
            this.icon = DinoMod.id(icon);
            Component message = Component.translatable(text);
            if (!message.equals(getMessage())) {
                setMessage(message);
                setTooltip(Tooltip.create(message));
            }
        }

        @Override
        protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
            super.renderWidget(graphics, mouseX, mouseY, partialTick);
            graphics.setColor(1.0F, 1.0F, 1.0F, active ? 1.0F : 0.4F);
            graphics.blitSprite(icon, getX() + (BUTTON - ICON) / 2, getY() + (BUTTON - ICON) / 2, ICON, ICON);
            graphics.setColor(1.0F, 1.0F, 1.0F, 1.0F);
        }

        /** The picture says it all. */
        @Override
        public void renderString(GuiGraphics graphics, Font font, int color) {
        }
    }
}
