package net.axelwf.dinomod.client;

import com.mojang.blaze3d.platform.InputConstants;
import dev.architectury.event.events.client.ClientTickEvent;
import dev.architectury.networking.NetworkManager;
import dev.architectury.registry.client.keymappings.KeyMappingRegistry;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Flying;
import net.axelwf.dinomod.entity.Perching;
import net.axelwf.dinomod.entity.Rolling;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.network.PerchPayload;
import net.axelwf.dinomod.network.RiderActionPayload;
import net.minecraft.client.CameraType;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import org.jetbrains.annotations.Nullable;

/** The rider's controls and camera, apart from steering, and what the same keys do on foot. */
public final class RiderKeys {
    private static final String CATEGORY = "key.categories.dinomod";
    private static final KeyMapping ROAR = new KeyMapping("key.dinomod.roar", InputConstants.KEY_R, CATEGORY);
    private static final KeyMapping POUNCE = new KeyMapping("key.dinomod.pounce", InputConstants.KEY_G, CATEGORY);
    private static final KeyMapping DIVE = new KeyMapping("key.dinomod.dive", InputConstants.KEY_V, CATEGORY);

    /** In somebody's jaws the hint how to get out stays there. In ticks. */
    private static final int HINT_INTERVAL = 40;
    /** Pressing the key to roll for longer than this means holding it, in ticks. */
    private static final int TAP_TICKS = 12;

    private static boolean wasRiding;
    private static boolean wasHeld;
    private static boolean switchedCamera;
    private static boolean wasJumping;
    /** How long that key has been down. */
    private static int rollTicks;

    private RiderKeys() {
    }

    static void register() {
        KeyMappingRegistry.register(ROAR);
        KeyMappingRegistry.register(POUNCE);
        KeyMappingRegistry.register(DIVE);
        ClientTickEvent.CLIENT_POST.register(minecraft -> {
            while (ROAR.consumeClick()) {
                order(minecraft.player, RiderActionPayload.Order.ROAR);
            }
            while (POUNCE.consumeClick()) {
                if (isRiding(minecraft.player)) {
                    order(minecraft.player, RiderActionPayload.Order.POUNCE);
                } else if (minecraft.player != null) {
                    perch(minecraft.player, minecraft.crosshairPickEntity);
                }
            }
            if (isRiding(minecraft.player) && minecraft.player.getVehicle() instanceof DinosaurEntity dinosaur) {
                if (dinosaur.flying().canFly()) {
                    fly(minecraft.player, dinosaur.flying(), dinosaur.isAirborne());
                }
                if (dinosaur.diving().canDive() && dinosaur.diving().isSinking() != DIVE.isDown()) {
                    dinosaur.diving().setSinking(DIVE.isDown());
                    NetworkManager.sendToServer(new RiderActionPayload(DIVE.isDown() ? RiderActionPayload.Order.SINK : RiderActionPayload.Order.STOP_SINKING));
                }
                if (dinosaur.charging().canCharge() && dinosaur.charging().isWanted() != POUNCE.isDown()) {
                    dinosaur.charging().setWanted(POUNCE.isDown());
                    NetworkManager.sendToServer(new RiderActionPayload(POUNCE.isDown() ? RiderActionPayload.Order.CHARGE : RiderActionPayload.Order.STOP_CHARGING));
                }
                if (dinosaur.rolling().canRoll()) {
                    roll(dinosaur.rolling());
                }
            }
            updateCamera(minecraft);
            DinosaurEntity holder = heldBy(minecraft.player);
            boolean held = holder != null;
            if (held && (!wasHeld || holder.grasping().holdsInJaws(minecraft.player) && holder.tickCount % HINT_INTERVAL == 0)) {
                // Vanilla tells whoever sits on something how to get off, but he cannot.
                minecraft.gui.setOverlayMessage(Component.translatable(holder.grasping().holdsInJaws(minecraft.player) ? "grasping.dinomod.held_in_jaws" : "grasping.dinomod.held", minecraft.options.keyAttack.getTranslatedKeyMessage()), false);
            }
            wasHeld = held;
        });
    }

    /** What holds this player in its trunk or its jaws. */
    private static @Nullable DinosaurEntity heldBy(@Nullable LocalPlayer player) {
        return player != null && player.getVehicle() instanceof DinosaurEntity dinosaur && dinosaur.grasping().holds(player) ? dinosaur : null;
    }

    /** On foot, the same key lets a small pet onto the shoulder and down again. */
    private static void perch(LocalPlayer player, @Nullable Entity lookedAt) {
        DinosaurEntity pet = lookedAt instanceof DinosaurPart part ? part.dinosaur() : null;
        if (Perching.on(player) != null || pet != null && pet.perch() != null) {
            NetworkManager.sendToServer(new PerchPayload(pet == null ? PerchPayload.NOTHING : pet.getId()));
        }
    }

    /** A tap starts to roll, and the next one stops it. Whoever holds the key stops when he lets go. */
    private static void roll(Rolling rolling) {
        boolean wanted = rolling.isWanted();
        if (!POUNCE.isDown()) {
            wanted &= rollTicks <= TAP_TICKS;
            rollTicks = 0;
        } else if (rollTicks++ == 0) {
            wanted = !wanted;
        }
        if (wanted != rolling.isWanted()) {
            rolling.setWanted(wanted);
            NetworkManager.sendToServer(new RiderActionPayload(wanted ? RiderActionPayload.Order.ROLL : RiderActionPayload.Order.STOP_ROLLING));
        }
    }

    /** The jump key takes off and lands. */
    private static void fly(LocalPlayer player, Flying flying, boolean airborne) {
        boolean jumping = player.input.jumping;
        if (jumping && !wasJumping && airborne) {
            flying.toggleLanding();
        } else if (jumping && !wasJumping) {
            order(player, RiderActionPayload.Order.TAKE_OFF);
        }
        wasJumping = jumping;
        Flying.Touch touch = flying.takeTouch();
        if (touch != null) {
            NetworkManager.sendToServer(new RiderActionPayload(touch == Flying.Touch.SLAM ? RiderActionPayload.Order.SLAM : RiderActionPayload.Order.TOUCH_DOWN));
        }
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
        order(player, RiderActionPayload.Order.BITE);
    }

    /** Hits what holds this player, because he cannot aim at something he rides on. Returns whether anything does. */
    public static boolean hitTrunk(Minecraft minecraft) {
        LocalPlayer player = minecraft.player;
        DinosaurEntity dinosaur = heldBy(player);
        if (dinosaur == null || minecraft.gameMode == null) {
            return false;
        }
        dinosaur.parts().stream().filter(part -> part.bone() == dinosaur.grasping().bone()).findFirst().ifPresent(part -> {
            minecraft.gameMode.attack(player, part);
            player.swing(InteractionHand.MAIN_HAND);
        });
        return true;
    }

    private static void order(@Nullable LocalPlayer player, RiderActionPayload.Order order) {
        if (isRiding(player) && player.getVehicle() instanceof DinosaurEntity dinosaur && !dinosaur.isActing()) {
            NetworkManager.sendToServer(new RiderActionPayload(order));
        }
    }
}
