package net.axelwf.dinomod.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.network.RiderActionPayload;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import org.jetbrains.annotations.Nullable;

/** The rider's controls and camera, apart from steering. */
public final class RiderKeys {
    private static final KeyMapping ROAR = new KeyMapping("key.dinomod.roar", InputConstants.KEY_R, "key.categories.dinomod");

    private static boolean wasRiding;
    private static boolean switchedCamera;

    private RiderKeys() {
    }

    static void register() {
        KeyMappingRegistry.register(ROAR);
        ClientTickEvent.CLIENT_POST.register(minecraft -> {
            while (ROAR.consumeClick()) {
                order(minecraft.player, true);
            }
            updateCamera(minecraft);
        });
    }

    /** Shows the dinosaur when its rider gets on, and goes back to the rider's eyes after. In between, the camera key works as always. */
    private static void updateCamera(Minecraft minecraft) {
        boolean riding = isRiding(minecraft.player);
        if (riding == wasRiding) {
            return;
        }
        wasRiding = riding;
        CameraType camera = minecraft.options.getCameraType();
        if (riding) {
            switchedCamera = camera.isFirstPerson();
            if (switchedCamera) {
                minecraft.options.setCameraType(CameraType.THIRD_PERSON_BACK);
            }
        } else if (switchedCamera && camera == CameraType.THIRD_PERSON_BACK) {
            minecraft.options.setCameraType(CameraType.FIRST_PERSON);
        }
    }

    public static boolean isRiding(@Nullable LocalPlayer player) {
        return player != null && player.getVehicle() instanceof DinosaurEntity dinosaur && dinosaur.riding().rider() == player;
    }

    public static void bite(LocalPlayer player) {
        order(player, false);
    }

    private static void order(@Nullable LocalPlayer player, boolean roar) {
        if (isRiding(player) && player.getVehicle() instanceof DinosaurEntity dinosaur && !dinosaur.isActing()) {
            NetworkManager.sendToServer(new RiderActionPayload(roar));
        }
    }
}
