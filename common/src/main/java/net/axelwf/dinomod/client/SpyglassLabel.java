package net.axelwf.dinomod.client;

import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import net.axelwf.dinomod.client.screen.NatureIcons;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What a spyglass tells about the dinosaur in the middle of it: its nature, its species and its level. */
final class SpyglassLabel {
    /** Further away than any of them is drawn, in blocks. */
    private static final double DISTANCE = 256.0;
    /** How far beside its body one may aim, in blocks. */
    private static final double MARGIN = 0.25;
    private static final int BELOW_MIDDLE = 40;
    private static final int PADDING = 4;
    private static final int BACKGROUND = 0xA0100C0A;
    private static final int COLOR = 0xFFFFFFFF;

    private static @Nullable DinosaurEntity seen;

    private SpyglassLabel() {
    }

    static void register() {
        ClientTickEvent.CLIENT_POST.register(minecraft -> seen = minecraft.player != null && minecraft.player.isScoping() ? look(minecraft, minecraft.player) : null);
        ClientGuiEvent.RENDER_HUD.register((graphics, delta) -> {
            if (seen != null && !Minecraft.getInstance().options.hideGui) {
                draw(graphics, seen);
            }
        });
    }

    /** The closest one in the middle of the view, if nothing solid is in the way. */
    private static @Nullable DinosaurEntity look(Minecraft minecraft, LocalPlayer player) {
        Vec3 from = player.getEyePosition();
        Vec3 far = from.add(player.getViewVector(1.0F).scale(DISTANCE));
        Vec3 to = minecraft.level.clip(new ClipContext(from, far, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getLocation();
        DinosaurEntity closest = null;
        double distance = Double.POSITIVE_INFINITY;
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!(entity instanceof DinosaurEntity dinosaur) || dinosaur.levels().level() == 0 || dinosaur.isInvisible() || dinosaur.isCarcass() || dinosaur.hiding().isBuried()
                || !dinosaur.partBounds().inflate(MARGIN).intersects(from, to)) {
                continue;
            }
            for (DinosaurPart part : dinosaur.parts()) {
                Vec3 hit = part.getBoundingBox().inflate(MARGIN).clip(from, to).orElse(null);
                if (hit != null && hit.distanceToSqr(from) < distance) {
                    distance = hit.distanceToSqr(from);
                    closest = dinosaur;
                }
            }
        }
        return closest;
    }

    private static void draw(GuiGraphics graphics, DinosaurEntity dinosaur) {
        Minecraft minecraft = Minecraft.getInstance();
        Component name = Component.translatable("levels.dinomod.seen", dinosaur.levels().nature().title(), dinosaur.getType().getDescription(), dinosaur.levels().level());
        if (dinosaur.hasCustomName()) {
            name = Component.translatable("levels.dinomod.seen.named", dinosaur.getCustomName(), name);
        }
        int width = NatureIcons.SIZE + 3 + minecraft.font.width(name);
        int x = (graphics.guiWidth() - width) / 2;
        int y = graphics.guiHeight() / 2 + BELOW_MIDDLE;
        graphics.fill(x - PADDING, y - PADDING, x + width + PADDING, y + NatureIcons.SIZE + PADDING, BACKGROUND);
        NatureIcons.draw(graphics, dinosaur.levels().nature(), x, y);
        graphics.drawString(minecraft.font, name, x + NatureIcons.SIZE + 3, y + 1, COLOR);
    }
}
