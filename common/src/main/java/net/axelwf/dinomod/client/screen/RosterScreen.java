package net.axelwf.dinomod.client.screen;

import dev.architectury.networking.NetworkManager;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Likeness;
import net.axelwf.dinomod.network.RosterMovePayload;
import net.axelwf.dinomod.roster.Member;
import net.axelwf.dinomod.roster.RosterMenu;
import net.axelwf.dinomod.roster.RosterView;
import net.axelwf.dinomod.roster.RosterView.Access;
import net.axelwf.dinomod.roster.RosterView.Entry;
import net.minecraft.client.gui.Font;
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
    private static final int MARGIN = 8;
    private static final int INFO_Y = 18;
    private static final int LINE = 11;
    private static final int PLACES_Y = 44;
    private static final int PLACE_HEIGHT = 58;
    /** The same when there are two rows. */
    private static final int LOW_PLACE_HEIGHT = 42;
    /** How many there are next to each other then. */
    private static final int MANY_COLUMNS = 6;
    private static final int GAP = 4;
    private static final int LIST_GAP = 6;
    private static final int ROW_HEIGHT = 24;
    private static final int ROWS = 4;
    private static final int BOTTOM = 10;
    private static final int ROW_PICTURE = 40;
    /** Where the name starts, and how much room it leaves for the sign behind it. */
    private static final int ROW_TEXT = ROW_PICTURE + 5;
    private static final int ROW_SIGN = 13;
    static final int SIGN_GAP = 3;
    /** In front of the pictures, which are not flat. */
    private static final float MARK_DEPTH = 200.0F;
    private static final int SCROLLBAR = 6;
    /** Share of a picture that the dinosaur fills. Its radius goes to the tip of the tail, so the whole body is shorter than twice that. */
    private static final float FILL_WIDTH = 1.35F;
    private static final float FILL_HEIGHT = 0.8F;

    private static final float SMALLEST_TEXT = 0.5F;

    private static final int BODY = 0xFFC6C6C6;
    private static final int BRIGHT = 0xFFFFFFFF;
    private static final int DARK = 0xFF555555;
    private static final int OUTLINE = 0xFF000000;
    static final int SLOT = 0xFF8B8B8B;
    private static final int SLOT_SHADOW = 0xFF373737;
    private static final int HOVERED = 0xFFA5B0C8;
    private static final int UNAVAILABLE = 0xFF757575;
    private static final int SCROLLER = 0xFFDDDDDD;
    static final int TEXT = 0x404040;
    static final int LIGHT_TEXT = 0xFFFFFF;
    private static final int DIM_TEXT = 0xD0D0D0;
    static final int WARNING = 0xFFE070;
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
        imageHeight = height(menu.view());
    }

    /** The server only says how much there is to show once this is open. */
    @Override
    protected void containerTick() {
        super.containerTick();
        if (imageHeight != height(menu.view())) {
            imageHeight = height(menu.view());
            topPos = (height - imageHeight) / 2;
        }
    }

    private static int height(RosterView view) {
        return listY(view) + rows(view) * ROW_HEIGHT + BOTTOM;
    }

    /** Lines of the list. More places leave less room for it. */
    private static int rows(RosterView view) {
        return view.rows() > 1 ? ROWS - 1 : ROWS;
    }

    private static int placeHeight(RosterView view) {
        return view.rows() > 1 ? LOW_PLACE_HEIGHT : PLACE_HEIGHT;
    }

    private static int listY(RosterView view) {
        return PLACES_Y + view.rows() * (placeHeight(view) + GAP) - GAP + LIST_GAP;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        Entry member = memberAt(mouseX, mouseY);
        if (member != null) {
            List<Component> lines = new ArrayList<>(List.of(member.dinosaur().name(), member.note().orElse(Component.empty())));
            if (member.dinosaur().carrying()) {
                lines.add(Component.translatable("container.dinomod.roster.carrying"));
            }
            if (member.access() != Access.NONE) {
                lines.add(Component.translatable("container.dinomod.roster.dismiss"));
            }
            graphics.renderComponentTooltip(font, lines, mouseX, mouseY);
            return;
        }
        Entry other = otherAt(mouseX, mouseY);
        if (other != null && other.dinosaur().carrying()) {
            int markX = leftPos + MARGIN + markX(other.dinosaur());
            if (mouseX >= markX && mouseX < markX + DinosaurScreen.PREGNANT_WIDTH) {
                graphics.renderTooltip(font, Component.translatable("container.dinomod.roster.carrying"), mouseX, mouseY);
            }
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
        panel(graphics, leftPos, topPos, WIDTH, imageHeight);
        renderPlaces(graphics, mouseX, mouseY);
        renderList(graphics, mouseX, mouseY);
    }

    static void panel(GuiGraphics graphics, int x, int y, int width, int height) {
        int right = x + width;
        int bottom = y + height;
        graphics.fill(x + 1, y, right - 1, bottom, OUTLINE);
        graphics.fill(x, y + 1, right, bottom - 1, OUTLINE);
        graphics.fill(x + 1, y + 1, right - 1, bottom - 1, DARK);
        graphics.fill(x + 1, y + 1, right - 3, bottom - 3, BRIGHT);
        graphics.fill(x + 3, y + 3, right - 3, bottom - 3, BODY);
    }

    static void slot(GuiGraphics graphics, int x, int y, int width, int height, int color) {
        graphics.fill(x, y, x + width, y + height, BRIGHT);
        graphics.fill(x, y, x + width - 1, y + height - 1, SLOT_SHADOW);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, color);
    }

    // ---- the registered ones

    private int columns() {
        return menu.view().rows() > 1 ? MANY_COLUMNS : Math.max(menu.view().places(), 1);
    }

    private int placeWidth() {
        return (WIDTH - 2 * MARGIN - (columns() - 1) * GAP) / columns();
    }

    private int placeX(int place) {
        return leftPos + MARGIN + place % columns() * (placeWidth() + GAP);
    }

    private int placeY(int place) {
        return topPos + PLACES_Y + place / columns() * (placeHeight(menu.view()) + GAP);
    }

    private void renderPlaces(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Entry> members = menu.view().members();
        Entry hovered = memberAt(mouseX, mouseY);
        int width = placeWidth();
        int height = placeHeight(menu.view());
        for (int i = 0; i < menu.view().places(); i++) {
            int x = placeX(i);
            int y = placeY(i);
            Entry entry = i < members.size() ? members.get(i) : null;
            slot(graphics, x, y, width, height, entry != null && entry == hovered && entry.access() != Access.NONE ? HOVERED : SLOT);
            if (entry != null) {
                picture(graphics, entry.dinosaur(), x + 1, y + 1, width - 2, height - 24);
                if (entry.dinosaur().carrying()) {
                    // They all look to the right, so this hides no head.
                    mark(graphics, x + 2, y + 2);
                }
                small(graphics, font, entry.dinosaur().name(), x + 3, y + height - 20, width - 6, LIGHT_TEXT, true);
                entry.note().ifPresent(note -> small(graphics, font, note, x + 3, y + height - 10, width - 6, DIM_TEXT, true));
            } else {
                graphics.drawCenteredString(font, "+", x + width / 2, y + height / 2 - 4, DIM_TEXT);
            }
        }
    }

    private @Nullable Entry memberAt(double mouseX, double mouseY) {
        List<Entry> members = menu.view().members();
        for (int i = 0; i < members.size(); i++) {
            if (isHovering(placeX(i) - leftPos, placeY(i) - topPos, placeWidth(), placeHeight(menu.view()), mouseX, mouseY)) {
                return members.get(i);
            }
        }
        return null;
    }

    // ---- everyone else

    private int maxScroll() {
        return Math.max(menu.view().others().size() - rows(menu.view()), 0);
    }

    private int rowWidth() {
        return WIDTH - 2 * MARGIN - (maxScroll() > 0 ? SCROLLBAR + 2 : 0);
    }

    private void renderList(GuiGraphics graphics, int mouseX, int mouseY) {
        List<Entry> others = menu.view().others();
        int x = leftPos + MARGIN;
        int y = topPos + listY(menu.view());
        int rows = rows(menu.view());
        if (others.isEmpty()) {
            slot(graphics, x, y, rowWidth(), rows * ROW_HEIGHT, SLOT);
            graphics.drawCenteredString(font, Component.translatable("container.dinomod.roster.empty"), leftPos + WIDTH / 2, y + rows * ROW_HEIGHT / 2 - 4, DIM_TEXT);
            return;
        }
        Entry hovered = otherAt(mouseX, mouseY);
        for (int row = 0; row < Math.min(rows, others.size()); row++) {
            Entry entry = others.get(scroll + row);
            renderRow(graphics, entry, x, y + row * ROW_HEIGHT, entry == hovered);
        }
        if (maxScroll() > 0) {
            int height = rows * ROW_HEIGHT;
            int barX = x + rowWidth() + 2;
            int size = Math.max(height * rows / others.size(), 8);
            int top = y + (height - size) * scroll / maxScroll();
            graphics.fill(barX, y, barX + SCROLLBAR, y + height, SLOT_SHADOW);
            graphics.fill(barX, top, barX + SCROLLBAR, top + size, SCROLLER);
        }
    }

    /** Long names are cut, so that the signs behind them always have room. */
    private int nameWidth(Member dinosaur) {
        int room = rowWidth() - ROW_TEXT - ROW_SIGN - (dinosaur.carrying() ? DinosaurScreen.PREGNANT_WIDTH + SIGN_GAP : 0);
        return Math.min(font.width(dinosaur.name()), room);
    }

    /** As much of a text as fits. */
    static String cut(Font font, Component text, int width) {
        return font.substrByWidth(text, width).getString();
    }

    private static String sex(Member dinosaur) {
        return dinosaur.female() ? "\u2640" : "\u2642";
    }

    /** Where the mark of a pregnant one is in its row. */
    private int markX(Member dinosaur) {
        return ROW_TEXT + nameWidth(dinosaur) + SIGN_GAP + font.width(sex(dinosaur)) + SIGN_GAP;
    }

    private static void mark(GuiGraphics graphics, int x, int y) {
        graphics.pose().pushPose();
        graphics.pose().translate(0.0F, 0.0F, MARK_DEPTH);
        graphics.blitSprite(DinosaurScreen.PREGNANT, x, y, DinosaurScreen.PREGNANT_WIDTH, DinosaurScreen.PREGNANT_HEIGHT);
        graphics.pose().popPose();
    }

    private void renderRow(GuiGraphics graphics, Entry entry, int x, int y, boolean hovered) {
        boolean available = entry.access() != Access.NONE;
        Member dinosaur = entry.dinosaur();
        slot(graphics, x, y, rowWidth(), ROW_HEIGHT - 1, !available ? UNAVAILABLE : hovered ? HOVERED : SLOT);
        picture(graphics, dinosaur, x + 1, y + 1, ROW_PICTURE, ROW_HEIGHT - 3);
        int textX = x + ROW_TEXT;
        int nameWidth = nameWidth(dinosaur);
        graphics.drawString(font, cut(font, dinosaur.name(), nameWidth), textX, y + 3, available ? LIGHT_TEXT : DIM_TEXT);
        graphics.drawString(font, sex(dinosaur), textX + nameWidth + SIGN_GAP, y + 3, dinosaur.female() ? FEMALE : MALE);
        if (dinosaur.carrying()) {
            mark(graphics, x + markX(dinosaur), y + 2);
        }
        boolean asks = dinosaur.id().equals(unconfirmed);
        Component note = asks ? Component.translatable("container.dinomod.roster.confirm") : entry.note().orElse(null);
        graphics.drawString(font, Component.literal(Math.round(entry.health() * 100.0F) + "%"), textX, y + 13, DIM_TEXT);
        Component right = note != null ? note : Component.translatable("container.dinomod.roster.distance", entry.distance());
        graphics.drawString(font, right, x + rowWidth() - 5 - font.width(right), y + 13, note != null ? WARNING : DIM_TEXT);
    }

    private @Nullable Entry otherAt(double mouseX, double mouseY) {
        if (!isHovering(MARGIN, listY(menu.view()), rowWidth(), rows(menu.view()) * ROW_HEIGHT - 1, mouseX, mouseY)) {
            return null;
        }
        int row = scroll + (int) (mouseY - topPos - listY(menu.view())) / ROW_HEIGHT;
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

    /** Text that shrinks until it fits, but not so much that nobody can read it. */
    static void small(GuiGraphics graphics, Font font, Component text, int x, int y, int width, int color, boolean shadow) {
        float scale = Mth.clamp((float) width / font.width(text), SMALLEST_TEXT, 1.0F);
        String visible = cut(font, text, Mth.floor(width / scale));
        graphics.pose().pushPose();
        graphics.pose().translate(x + (width - font.width(visible) * scale) / 2.0F, y + (font.lineHeight - font.lineHeight * scale) / 2.0F, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, visible, 0, 0, color, shadow);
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
            DinosaurEntity dinosaur = Likeness.of(member.species(), member.female(), member.colors(), member.grown(), level);
            if (dinosaur == null) {
                return new Picture(member, null);
            }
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
