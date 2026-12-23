package net.axelwf.dinomod.client.screen;

import dev.architectury.networking.NetworkManager;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.network.RosterMovePayload;
import net.axelwf.dinomod.roster.Member;
import net.axelwf.dinomod.roster.RosterMenu;
import net.axelwf.dinomod.roster.RosterView.Access;
import net.axelwf.dinomod.roster.RosterView.Entry;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/** Chooses dinosaurs: what this is about at the top, the registered ones in the middle, and everyone else around in a list at the bottom. */
public final class RosterScreen extends AbstractContainerScreen<RosterMenu> {
    private static final int WIDTH = 248;
    private static final int HEIGHT = 214;
    private static final int MARGIN = 8;
    private static final int INFO_Y = 18;
    private static final int LINE = 11;
    private static final int PLACES_Y = 44;
    private static final int PLACE_HEIGHT = 58;
    private static final int GAP = 4;
    private static final int LIST_Y = PLACES_Y + PLACE_HEIGHT + 6;
    private static final int ROW_HEIGHT = 24;
    private static final int ROWS = 4;
    private static final int ROW_PICTURE = 40;
    private static final int SCROLLBAR = 6;
    /** Share of a picture that the dinosaur fills. Its radius goes to the tip of the tail, so the whole body is shorter than twice that. */
    private static final float FILL_WIDTH = 1.35F;
    private static final float FILL_HEIGHT = 0.8F;

    private static final int BODY = 0xFFC6C6C6;
    private static final int BRIGHT = 0xFFFFFFFF;
    private static final int DARK = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    private static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_SHADOW = 0xFF373737;
    private static final int HOVERED = 0xFFA5B0C8;
    private static final int UNAVAILABLE = 0xFF757575;
    private static final int SCROLLER = 0xFFDDDDDD;
    private static final int TEXT = 0x404040;
    private static final int LIGHT_TEXT = 0xFFFFFF;
    private static final int DIM_TEXT = 0xD0D0D0;
    private static final int WARNING = 0xFFE070;
    private static final int FEMALE = 0xFF9CCB;
    private static final int MALE = 0x9CC4FF;

    /** Only to draw them. They are not in the world. */
    private final Map<UUID, Picture> pictures = new HashMap<>();
    private int scroll;
    /** The one that was clicked, but works somewhere else. */
    private @Nullable UUID unconfirmed;

    public RosterScreen(RosterMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageWidth = WIDTH;
        imageHeight = HEIGHT;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Entry member = memberAt(mouseX, mouseY);
        if (member != null) {
            List<Component> lines = member.access() == Access.NONE ? List.of(member.dinosaur().name(), member.note().orElse(Component.empty()))
                : List.of(member.dinosaur().name(), member.note().orElse(Component.empty()), Component.translatable("container.dinomod.roster.dismiss"));
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
        }
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(font, title, titleLabelX, titleLabelY, TEXT, false);
        List<Component> info = menu.view().info();
        for (int i = 0; i < info.size(); i++) {
            graphics.drawString(font, info.get(i), MARGIN, INFO_Y + i * LINE, TEXT, false);
        }
    }

    @Override
    protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY) {
        scroll = Mth.clamp(scroll, 0, maxScroll());
        panel(graphics);
        renderPlaces(graphics, mouseX, mouseY);
        renderList(graphics, mouseX, mouseY);
    }

    private void panel(GuiGraphics graphics) {
        int right = leftPos + WIDTH;
        int bottom = topPos + HEIGHT;
        graphics.fill(leftPos + 1, topPos, right - 1, bottom, OUTLINE);
        graphics.fill(leftPos, topPos + 1, right, bottom - 1, OUTLINE);
        graphics.fill(leftPos + 1, topPos + 1, right - 1, bottom - 1, DARK);
        graphics.fill(leftPos + 1, topPos + 1, right - 3, bottom - 3, BRIGHT);
        graphics.fill(leftPos + 3, topPos + 3, right - 3, bottom - 3, BODY);
    }

    private static void slot(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + height, BRIGHT);
        graphics.fill(x, y, x + width - 1, y + height - 1, SLOT_SHADOW);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, color);
    }

    // ---- the registered ones

    private int placeWidth() {
        return (WIDTH - 2 * MARGIN - (menu.view().places() - 1) * GAP) / Math.max(menu.view().places(), 1);
    }

    private int placeX(int place) {
        return leftPos + MARGIN + place * (placeWidth() + GAP);
    }

    private void renderPlaces(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Entry> members = menu.view().members();
        Entry hovered = memberAt(mouseX, mouseY);
        int width = placeWidth();
        int y = topPos + PLACES_Y;
        for (int i = 0; i < menu.view().places(); i++) {
            int x = placeX(i);
            Entry entry = i < members.size() ? members.get(i) : null;
            slot(graphics, x, y, width, PLACE_HEIGHT, entry != null && entry == hovered && entry.access() != Access.NONE ? HOVERED : SLOT);
            if (entry != null) {
                picture(graphics, entry.dinosaur(), x + 1, y + 1, width - 2, PLACE_HEIGHT - 24);
                small(graphics, entry.dinosaur().name(), x + 3, y + PLACE_HEIGHT - 20, width - 6, LIGHT_TEXT);
                entry.note().ifPresent(note -> small(graphics, note, x + 3, y + PLACE_HEIGHT - 10, width - 6, DIM_TEXT));
            } else {
                graphics.drawCenteredString(font, "+", x + width / 2, y + PLACE_HEIGHT / 2 - 4, DIM_TEXT);
            }
        }
    }

    private @Nullable Entry memberAt(double mouseX, double mouseY) {
        List<Entry> members = menu.view().members();
        for (int i = 0; i < members.size(); i++) {
            if (isHovering(placeX(i) - leftPos, PLACES_Y, placeWidth(), PLACE_HEIGHT, mouseX, mouseY)) {
                return members.get(i);
            }
        }
        return null;
    }

    // ---- everyone else

    private int maxScroll() {
        return Math.max(menu.view().others().size() - ROWS, 0);
    }

    private int rowWidth() {
        return WIDTH - 2 * MARGIN - (maxScroll() > 0 ? SCROLLBAR + 2 : 0);
    }

    private void renderList(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Entry> others = menu.view().others();
        int x = leftPos + MARGIN;
        int y = topPos + LIST_Y;
        if (others.isEmpty()) {
            slot(graphics, x, y, rowWidth(), ROWS * ROW_HEIGHT, SLOT);
            graphics.drawCenteredString(font, Component.translatable("container.dinomod.roster.empty"), leftPos + WIDTH / 2, y + ROWS * ROW_HEIGHT / 2 - 4, DIM_TEXT);
            return;
        }
        Entry hovered = otherAt(mouseX, mouseY);
        for (int row = 0; row < Math.min(ROWS, others.size()); row++) {
            Entry entry = others.get(scroll + row);
            renderRow(graphics, entry, x, y + row * ROW_HEIGHT, entry == hovered);
        }
        if (maxScroll() > 0) {
            int height = ROWS * ROW_HEIGHT;
            int barX = x + rowWidth() + 2;
            int size = Math.max(height * ROWS / others.size(), 8);
            int top = y + (height - size) * scroll / maxScroll();
            graphics.fill(barX, y, barX + SCROLLBAR, y + height, SLOT_SHADOW);
            graphics.fill(barX, top, barX + SCROLLBAR, top + size, SCROLLER);
        }
    }

    private void renderRow(GuiGraphics graphics, Entry entry, int x, int y, boolean hovered) {
        boolean available = entry.access() != Access.NONE;
        Member dinosaur = entry.dinosaur();
        slot(graphics, x, y, rowWidth(), ROW_HEIGHT - 1, !available ? UNAVAILABLE : hovered ? HOVERED : SLOT);
        picture(graphics, dinosaur, x + 1, y + 1, ROW_PICTURE, ROW_HEIGHT - 3);
        int textX = x + ROW_PICTURE + 5;
        int nameWidth = Math.min(font.width(dinosaur.name()), rowWidth() - ROW_PICTURE - 18);
        graphics.drawString(font, font.substrByWidth(dinosaur.name(), nameWidth).getString(), textX, y + 3, available ? LIGHT_TEXT : DIM_TEXT);
        graphics.drawString(font, dinosaur.female() ? "\u2640" : "\u2642", textX + nameWidth + 3, y + 3, dinosaur.female() ? FEMALE : MALE);
        boolean asks = dinosaur.id().equals(unconfirmed);
        Component note = asks ? Component.translatable("container.dinomod.roster.confirm") : entry.note().orElse(null);
        graphics.drawString(font, Component.literal(Math.round(entry.health() * 100.0F) + "%"), textX, y + 13, DIM_TEXT);
        Component right = note != null ? note : Component.translatable("container.dinomod.roster.distance", entry.distance());
        graphics.drawString(font, right, x + rowWidth() - 5 - font.width(right), y + 13, note != null ? WARNING : DIM_TEXT);
    }

    private @Nullable Entry otherAt(double mouseX, double mouseY) {
        if (!isHovering(MARGIN, LIST_Y, rowWidth(), ROWS * ROW_HEIGHT - 1, mouseX, mouseY)) {
            return null;
        }
        int row = scroll + (int) (mouseY - topPos - LIST_Y) / ROW_HEIGHT;
        return row < menu.view().others().size() ? menu.view().others().get(row) : null;
    }

    // ---- clicks

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        Entry member = memberAt(mouseX, mouseY);
        Entry other = otherAt(mouseX, mouseY);
        Entry clicked = member != null ? member : other;
        if (clicked == null || clicked.access() == Access.NONE) {
            unconfirmed = null;
            return super.mouseClicked(mouseX, mouseY, button);
        }
        UUID id = clicked.dinosaur().id();
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
        if (clicked.access() == Access.TAKEN && !id.equals(unconfirmed)) {
            unconfirmed = id;
            return true;
        }
        unconfirmed = null;
        NetworkManager.sendToServer(new RosterMovePayload(menu.containerId, id, member == null));
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        scroll = Mth.clamp(scroll - (int) Math.signum(scrollY), 0, maxScroll());
        return true;
    }

    // ---- drawing dinosaurs

    /** Text that shrinks until it fits. */
    private void small(GuiGraphics graphics, Component text, int x, int y, int width, int color) {
        float scale = Math.min((float) width / font.width(text), 1.0F);
        graphics.pose().pushPose();
        graphics.pose().translate(x + (width - font.width(text) * scale) / 2.0F, y + (font.lineHeight - font.lineHeight * scale) / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, color);
        graphics.pose().popPose();
    }

    /** The dinosaur from the side, as big as it fits. */
    private void picture(GuiGraphics graphics, Member member, int x, int y, int width, int height) {
        Picture picture = pictures.get(member.id());
        if (picture == null || !picture.member().equals(member)) {
            picture = Picture.of(member, minecraft.level);
            pictures.put(member.id(), picture);
        }
        DinosaurEntity dinosaur = picture.dinosaur();
        if (dinosaur == null) {
            return;
        }
        float scale = Math.min(FILL_WIDTH * width / (2.0F * dinosaur.bodyRadius()), FILL_HEIGHT * height / dinosaur.getBbHeight());
        graphics.enableScissor(x, y, x + width, y + height);
        InventoryScreen.renderEntityInInventory(graphics, x + width / 2.0F, y + height - (height - dinosaur.getBbHeight() * scale) / 2.0F, scale, new Vector3f(),
            new Quaternionf().rotateZ(Mth.PI), null, dinosaur);
        graphics.disableScissor();
    }

    private record Picture(Member member, @Nullable DinosaurEntity dinosaur) {
        /** Which side it shows, in degrees. */
        private static final float YAW = 115.0F;

        private static Picture of(Member member, Level level) {
            if (!(member.species().create(level) instanceof DinosaurEntity dinosaur)) {
                return new Picture(member, null);
            }
            member.colors().forEach(dinosaur::setColor);
            dinosaur.growth().set(member.grown());
            dinosaur.setYRot(YAW);
            dinosaur.yRotO = YAW;
            dinosaur.yBodyRot = YAW;
            dinosaur.yBodyRotO = YAW;
            dinosaur.yHeadRot = YAW;
            dinosaur.yHeadRotO = YAW;
            return new Picture(member, dinosaur);
        }
    }
}
