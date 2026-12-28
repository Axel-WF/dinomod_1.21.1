package net.axelwf.dinomod.client.compendium;

import java.util.List;
import net.axelwf.dinomod.compendium.Page;
import net.axelwf.dinomod.compendium.Step;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Says in the corner that there is something new in the book. */
final class CompendiumToast implements Toast {
    private static final ResourceLocation BACKGROUND = ResourceLocation.withDefaultNamespace("toast/recipe");
    private static final long SHOWN = 4000L;
    private static final int TEXT_X = 30;
    private static final int ROOM = 125;
    private static final int TITLE = 0xFF500050;
    private static final int TEXT = 0xFF000000;

    private final Component title;
    private final Component text;
    private final ItemStack icon = new ItemStack(ModItems.COMPENDIUM.get());

    private CompendiumToast(Component title, Component text) {
        this.title = title;
        this.text = text;
    }

    /** @param reached the step it was, or null if a picture brought a skull */
    static void show(EntityType<?> species, Page page, @Nullable Step reached, boolean skull) {
        Component name = species.getDescription();
        Minecraft.getInstance().getToasts().addToast(new CompendiumToast(Component.translatable(skull ? "compendium.dinomod.toast.skull." + page.skulls(DinosaurSpecies.of(species)) : "compendium.dinomod.toast.step"),
            skull ? name : Component.translatable("compendium.dinomod.toast.line", name, Component.translatable("compendium.dinomod.step." + reached.getSerializedName()))));
    }

    @Override
    public Visibility render(GuiGraphics graphics, ToastComponent toasts, long shownFor) {
        graphics.blitSprite(BACKGROUND, 0, 0, width(), height());
        graphics.renderFakeItem(icon, 8, 8);
        line(graphics, toasts, title, 7, TITLE);
        line(graphics, toasts, text, 18, TEXT);
        return shownFor >= SHOWN * toasts.getNotificationDisplayTimeMultiplier() ? Visibility.HIDE : Visibility.SHOW;
    }

    private static void line(GuiGraphics graphics, ToastComponent toasts, Component text, int y, int color) {
        List<FormattedCharSequence> lines = toasts.getMinecraft().font.split(text, ROOM);
        graphics.drawString(toasts.getMinecraft().font, lines.getFirst(), TEXT_X, y, color, false);
    }
}
