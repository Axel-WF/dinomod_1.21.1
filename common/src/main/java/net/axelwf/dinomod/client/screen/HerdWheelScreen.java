package net.axelwf.dinomod.client.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.EnumMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import net.axelwf.dinomod.client.HerdKeys;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.herd.Audience;
import net.axelwf.dinomod.herd.Herd;
import net.axelwf.dinomod.herd.HerdOrder;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Options;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import org.joml.Matrix4f;
import org.jetbrains.annotations.Nullable;

/** The orders for the herd, or for everyone else, in a ring around the mouse. Letting go of the key, or a click, gives the one the mouse points at. The player keeps walking. */
public final class HerdWheelScreen extends Screen {
    private static final float INNER = 44.0F;
    private static final float OUTER = 92.0F;
    /** How much further out the chosen one reaches, in pixels, and the gap between two of them, in radians. */
    private static final float RAISED = 5.0F;
    private static final float GAP = 0.02F;
    /** Corners of a full circle. */
    private static final int CIRCLE_STEPS = 80;
    /** This close to the middle the mouse points at nothing. */
    private static final float DEAD_ZONE = 18.0F;
    private static final int LINE = 11;
    private static final int TEXT_WIDTH = 78;

    private static final int PLAIN = 0xC4181C22;
    private static final int CHOSEN = 0xE04A6FA5;
    private static final int UNAVAILABLE = 0x80181C22;
    private static final int MIDDLE = 0xA0101318;
    /** The mood it is in. */
    private static final int CURRENT = 0xFF7BC96F;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int DIM = 0xFFB8BEC6;
    private static final int GREY = 0xFF7A8088;
    private static final Map<HerdOrder, ItemStack> ICONS = new EnumMap<>(HerdOrder.class);

    private final Audience audience;
    private final KeyMapping key;
    private final @Nullable LivingEntity target;
    private final List<HerdOrder> orders;
    /** How wide each of them is, in radians. */
    private final float step;

    /**
     * @param key the one that is held down for it
     * @param target what the player looked at when the wheel opened
     */
    public HerdWheelScreen(Audience audience, KeyMapping key, @Nullable LivingEntity target) {
        super(Component.translatable(audience == Audience.HERD ? "herd.dinomod.wheel" : "herd.dinomod.everyone"));
        this.audience = audience;
        this.key = key;
        this.target = target;
        this.orders = audience.orders();
        this.step = Mth.TWO_PI / orders.size();
    }

    /** Where its middle is, in radians. The first one is at the top. */
    private float angle(int order) {
        return order * step - Mth.HALF_PI;
    }

    private static ItemStack icon(HerdOrder order) {
        return ICONS.computeIfAbsent(order, key -> new ItemStack(switch (key) {
            case ATTACK -> Items.IRON_SWORD;
            case AGGRESSIVE -> Items.BLAZE_POWDER;
            case DEFENSIVE -> Items.IRON_CHESTPLATE;
            case PASSIVE -> Items.POPPY;
            case STAY -> Items.HAY_BLOCK;
            case HOME -> Items.OAK_DOOR;
            case MEMBER -> Items.NAME_TAG;
            case FOLLOW -> Items.LEAD;
            case WANDER -> Items.GRASS_BLOCK;
        }));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    /** Opening a screen lets go of all keys. */
    @Override
    public void tick() {
        Options options = minecraft.options;
        List.of(options.keyUp, options.keyDown, options.keyLeft, options.keyRight, options.keyJump).forEach(this::hold);
        if (!options.toggleSprint().get()) {
            hold(options.keySprint);
        }
        if (target != null && target.isRemoved()) {
            onClose();
        }
    }

    private void hold(KeyMapping mapping) {
        InputConstants.Key key = InputConstants.getKey(mapping.saveString());
        if (key.getType() == InputConstants.Type.KEYSYM && !mapping.isUnbound()) {
            mapping.setDown(InputConstants.isKeyDown(minecraft.getWindow().getWindow(), key.getValue()));
        }
    }

    // ---- choosing

    private @Nullable HerdOrder orderAt(double mouseX, double mouseY) {
        double x = mouseX - width / 2.0;
        double y = mouseY - height / 2.0;
        if (Mth.length(x, y) < DEAD_ZONE) {
            return null;
        }
        return orders.get(Math.floorMod((int) Math.round((Math.atan2(y, x) + Mth.HALF_PI) / step), orders.size()));
    }

    private boolean isAvailable(HerdOrder order) {
        if (audience == Audience.EVERYONE) {
            return order != HerdOrder.ATTACK || Herd.isEnemy(minecraft.player, target);
        }
        if (order == HerdOrder.MEMBER) {
            return target instanceof DinosaurEntity dinosaur && dinosaur.isOwnedBy(minecraft.player);
        }
        return !HerdKeys.herd().members().isEmpty() && (order != HerdOrder.ATTACK || target != null && !(target instanceof DinosaurEntity dinosaur && dinosaur.isOwnedBy(minecraft.player)));
    }

    private void choose(double mouseX, double mouseY) {
        HerdOrder order = orderAt(mouseX, mouseY);
        if (order != null && isAvailable(order)) {
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.2F));
            HerdKeys.tell(audience, order, order.needsTarget() ? target : null);
        }
        onClose();
    }

    private void chooseAtMouse() {
        double scale = (double) width / minecraft.getWindow().getScreenWidth();
        choose(minecraft.mouseHandler.xpos() * scale, minecraft.mouseHandler.ypos() * scale);
    }

    @Override
    public boolean keyReleased(int released, int scanCode, int modifiers) {
        if (key.matches(released, scanCode)) {
            chooseAtMouse();
            return true;
        }
        return super.keyReleased(released, scanCode, modifiers);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (key.matchesMouse(button)) {
            choose(mouseX, mouseY);
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        choose(mouseX, mouseY);
        return true;
    }

    // ---- drawing

    /** The world stays visible. */
    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        HerdOrder chosen = orderAt(mouseX, mouseY);
        arc(graphics, 0.0F, Mth.TWO_PI, 0.0F, INNER - 2.0F, MIDDLE);
        for (int i = 0; i < orders.size(); i++) {
            HerdOrder order = orders.get(i);
            boolean available = isAvailable(order);
            float raised = order == chosen && available ? RAISED : 0.0F;
            arc(graphics, angle(i), step - 2.0F * GAP, INNER, OUTER + raised, !available ? UNAVAILABLE : order == chosen ? CHOSEN : PLAIN);
            if (order.mood() != null && order.mood() == HerdKeys.herd().mood() && available) {
                arc(graphics, angle(i), step - 2.0F * GAP, INNER, INNER + 3.0F, CURRENT);
            }
        }
        graphics.flush();
        for (int i = 0; i < orders.size(); i++) {
            HerdOrder order = orders.get(i);
            float middle = angle(i);
            int x = Math.round(width / 2.0F + Mth.cos(middle) * (INNER + OUTER) / 2.0F);
            int y = Math.round(height / 2.0F + Mth.sin(middle) * (INNER + OUTER) / 2.0F);
            graphics.renderItem(icon(order), x - 8, y - 13);
            small(graphics, name(order), x, y + 5, !isAvailable(order) ? GREY : WHITE);
        }
        renderMiddle(graphics, chosen);
    }

    private Component name(HerdOrder order) {
        boolean leaves = order == HerdOrder.MEMBER && target != null && HerdKeys.herd().members().contains(target.getUUID());
        return Component.translatable("herd.dinomod.order." + (leaves ? "remove" : order.name().toLowerCase(Locale.ROOT)));
    }

    /** What the chosen one does, or whom the wheel is for. */
    private void renderMiddle(GuiGraphics graphics, @Nullable HerdOrder chosen) {
        Component text;
        if (audience == Audience.HERD && HerdKeys.herd().members().isEmpty() && chosen != HerdOrder.MEMBER) {
            text = Component.translatable("herd.dinomod.empty");
        } else if (chosen == null && audience == Audience.EVERYONE) {
            text = title;
        } else if (chosen == null) {
            text = Component.translatable("herd.dinomod.size", HerdKeys.herd().members().size(), HerdKeys.herd().points(), Herd.POINTS);
        } else if (audience == Audience.EVERYONE && target != null && !isAvailable(chosen)) {
            text = Component.translatable("herd.dinomod.everyone.no_target");
        } else if (chosen.needsTarget()) {
            text = isAvailable(chosen) ? target.getName() : Component.translatable("herd.dinomod.hint." + chosen.name().toLowerCase(Locale.ROOT));
        } else {
            text = Component.translatable("herd.dinomod.hint." + chosen.name().toLowerCase(Locale.ROOT));
        }
        var lines = font.split(text, TEXT_WIDTH);
        int y = height / 2 - lines.size() * LINE / 2 + 1;
        for (var line : lines) {
            graphics.drawString(font, line, width / 2 - font.width(line) / 2, y, chosen == null ? DIM : WHITE);
            y += LINE;
        }
    }

    private void small(GuiGraphics graphics, Component text, int x, int y, int color) {
        float scale = 0.75F;
        graphics.pose().pushPose();
        graphics.pose().translate(x - font.width(text) * scale / 2.0F, y, 0.0F);
        graphics.pose().scale(scale, scale, 1.0F);
        graphics.drawString(font, text, 0, 0, color);
        graphics.pose().popPose();
    }

    /** One piece of the ring, this wide in radians. */
    private void arc(GuiGraphics graphics, float middle, float size, float inner, float outer, int color) {
        VertexConsumer corners = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = graphics.pose().last().pose();
        int steps = Mth.ceil(size / Mth.TWO_PI * CIRCLE_STEPS);
        float from = middle - size / 2.0F;
        float width = size / steps;
        for (int i = 0; i < steps; i++) {
            float start = from + i * width;
            corner(corners, pose, start, inner, color);
            corner(corners, pose, start + width, inner, color);
            corner(corners, pose, start + width, outer, color);
            corner(corners, pose, start, outer, color);
        }
    }

    private void corner(VertexConsumer corners, Matrix4f pose, float angle, float distance, int color) {
        corners.addVertex(pose, width / 2.0F + Mth.cos(angle) * distance, height / 2.0F + Mth.sin(angle) * distance, 0.0F).setColor(color);
    }
}
