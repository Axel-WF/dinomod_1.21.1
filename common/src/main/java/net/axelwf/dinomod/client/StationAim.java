package net.axelwf.dinomod.client;

import dev.architectury.event.events.client.ClientGuiEvent;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Stations;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.network.StationPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

/** What a player on a saddle looks at there: shows its name below the crosshair, and uses it. Also tells those on the ground how to get up. */
public final class StationAim {
    private static final int BELOW_CROSSHAIR = 12;
    /** Not quite solid, because it only helps. */
    private static final int COLOR = 0xD0FFFFFF;

    private static int aimed = -1;
    private static @Nullable Component hint;

    private StationAim() {
    }

    static void register() {
        ClientTickEvent.CLIENT_POST.register(minecraft -> {
            aimed = aim(minecraft);
            hint = hint(minecraft);
        });
        ClientGuiEvent.RENDER_HUD.register((graphics, delta) -> {
            Minecraft minecraft = Minecraft.getInstance();
            if (hint != null && !minecraft.options.hideGui && minecraft.screen == null) {
                graphics.drawCenteredString(minecraft.font, hint, graphics.guiWidth() / 2, graphics.guiHeight() / 2 + BELOW_CROSSHAIR, COLOR);
            }
        });
    }

    private static int aim(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        Stations stations = stations(player);
        // Somebody else may be in the way.
        boolean blocked = minecraft.hitResult != null && minecraft.hitResult.getType() == HitResult.Type.ENTITY;
        return stations == null || blocked ? -1 : stations.aimedAt(player, player.getViewVector(1.0F));
    }

    private static @Nullable Stations stations(@Nullable LocalPlayer player) {
        return player != null && player.getVehicle() instanceof DinosaurEntity dinosaur && dinosaur.stations().areThere() ? dinosaur.stations() : null;
    }

    private static @Nullable Component hint(Minecraft minecraft) {
        Stations stations = stations(minecraft.player);
        if (stations != null) {
            return aimed < 0 ? null : stations.label(aimed);
        }
        boolean belowOne = minecraft.player != null && !minecraft.player.isPassenger() && minecraft.crosshairPickEntity instanceof DinosaurPart part
            && part.dinosaur().stations().areThere() && part.dinosaur().riding().welcomes(minecraft.player);
        return belowOne ? Component.translatable("station.dinomod.ladder") : null;
    }

    /** Uses what the player looks at. Returns whether there was anything. */
    public static boolean use(Minecraft minecraft) {
        if (minecraft.player == null || minecraft.player.isSleeping()) {
            return false;
        }
        aimed = aim(minecraft);
        if (aimed < 0) {
            return false;
        }
        NetworkManager.sendToServer(new StationPayload(aimed));
        minecraft.player.swing(InteractionHand.MAIN_HAND);
        return true;
    }
}
