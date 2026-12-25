package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.Perching;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * A player wants a small pet on or off the shoulder.
 *
 * @param target the id of the one they look at, or {@link #NOTHING}
 */
public record PerchPayload(int target) implements CustomPacketPayload {
    public static final int NOTHING = -1;
    private static final Type<PerchPayload> TYPE = new Type<>(DinoMod.id("perch"));
    private static final StreamCodec<RegistryFriendlyByteBuf, PerchPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, PerchPayload::target, PerchPayload::new);

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator()) {
                Perching.toggle(player, player.level().getEntity(payload.target()));
            }
        }));
    }

    @Override
    public Type<PerchPayload> type() {
        return TYPE;
    }
}
