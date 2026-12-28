package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.roster.OwnedDinosaurs;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** The player wants to know where his dinosaurs are, and how. */
public record AskOwnedPayload() implements CustomPacketPayload {
    public static final Type<AskOwnedPayload> TYPE = new Type<>(DinoMod.id("ask_owned"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AskOwnedPayload> CODEC = StreamCodec.unit(new AskOwnedPayload());

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) {
                NetworkManager.sendToPlayer(player, new OwnedPayload(OwnedDinosaurs.view(player)));
            }
        }));
    }

    @Override
    public Type<AskOwnedPayload> type() {
        return TYPE;
    }
}
