package net.axelwf.dinomod.client;

import dev.architectury.event.events.client.ClientTickEvent;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;

/** Shakes the view for a moment when a giant stamps on the ground nearby. As much as vanilla's setting for tilting it after a hit allows, so 0 turns it off. */
public final class CameraShake {
    private static final int TICKS = 10;
    /** In blocks. */
    private static final double DISTANCE = 32.0;
    /** Degrees, right next to it. */
    private static final float STRONGEST = 1.6F;
    private static final float WAVES = 2.4F;

    private static float strength;
    private static int age = TICKS;

    private CameraShake() {
    }

    static void register() {
        ClientTickEvent.CLIENT_POST.register(minecraft -> {
            if (minecraft.isPaused()) {
                return;
            }
            age++;
            if (minecraft.player == null || minecraft.level == null) {
                age = TICKS;
                return;
            }
            for (DinosaurEntity dinosaur : ((DinosaurTracker) minecraft.level).dinomod$dinosaurs()) {
                if (dinosaur.striking().isShakingGround()) {
                    double near = 1.0 - dinosaur.position().distanceTo(minecraft.player.position()) / DISTANCE;
                    start(STRONGEST * dinosaur.getScale() * (float) Mth.clamp(near, 0.0, 1.0));
                }
            }
        });
    }

    private static void start(float degrees) {
        if (degrees > 0.0F) {
            strength = degrees;
            age = 0;
        }
    }

    /** Degrees by which the view is off right now, up and down. */
    public static float pitch(float partialTick) {
        float time = age + partialTick;
        if (time >= TICKS) {
            return 0.0F;
        }
        float left = 1.0F - time / TICKS;
        return strength * left * left * Mth.sin(time * WAVES) * Minecraft.getInstance().options.damageTiltStrength().get().floatValue();
    }
}
