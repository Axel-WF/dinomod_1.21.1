package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.compendium.Photographer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * How far the player has zoomed in with his camera, and whether he takes a picture now. The picture itself stays on his computer.
 *
 * @param opening half the height of what is in the picture, for each block of distance
 */
public record CameraPayload(float opening, boolean picture) implements CustomPacketPayload {
    public static final Type<CameraPayload> TYPE = new Type<>(DinoMod.id("camera"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CameraPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.FLOAT, CameraPayload::opening, ByteBufCodecs.BOOL, CameraPayload::picture, CameraPayload::new);

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) {
                Photographer.aim(player, payload.opening, payload.picture);
            }
        }));
    }

    @Override
    public Type<CameraPayload> type() {
        return TYPE;
    }
}
