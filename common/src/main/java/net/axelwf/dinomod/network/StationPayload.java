package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * Somebody on a saddle uses what he looks at there.
 *
 * @param index see {@link net.axelwf.dinomod.entity.Stations#aimedAt}
 */
public record StationPayload(int index) implements CustomPacketPayload {
    private static final Type<StationPayload> TYPE = new Type<>(DinoMod.id("station"));
    private static final StreamCodec<RegistryFriendlyByteBuf, StationPayload> CODEC = StreamCodec.composite(ByteBufCodecs.VAR_INT, StationPayload::index, StationPayload::new);

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player && player.getVehicle() instanceof DinosaurEntity dinosaur) {
                dinosaur.stations().use(player, payload.index());
            }
        }));
    }

    @Override
    public Type<StationPayload> type() {
        return TYPE;
    }
}
