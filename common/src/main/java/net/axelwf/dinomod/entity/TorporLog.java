package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.DinoMod;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Player;

/** Tells nearby players about torpor and taming in the chat while the system is being balanced. Switched with {@code /dinomod torpor log}. */
public final class TorporLog {
    private static final double DISTANCE = 64.0;

    private static boolean enabled = true;

    private TorporLog() {
    }

    public static void setEnabled(boolean enabled) {
        TorporLog.enabled = enabled;
    }

    static void report(DinosaurEntity dinosaur, String event, Object... details) {
        if (!enabled) {
            return;
        }
        Component message = Component.translatable("torpor." + DinoMod.MOD_ID + ".format", dinosaur.getName(),
            Math.round(dinosaur.torpor().amount()), Math.round(dinosaur.torpor().max()),
            Component.translatable("torpor." + DinoMod.MOD_ID + "." + event, details)).withStyle(ChatFormatting.GRAY);
        for (Player player : dinosaur.level().players()) {
            if (player.distanceToSqr(dinosaur) <= DISTANCE * DISTANCE) {
                player.sendSystemMessage(message);
            }
        }
    }
}
