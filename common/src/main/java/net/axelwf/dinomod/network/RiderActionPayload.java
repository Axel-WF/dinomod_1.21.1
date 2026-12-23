package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A rider's order to roar, or otherwise to bite. */
public record RiderActionPayload(boolean roar) implements CustomPacketPayload {
    private static final Type<RiderActionPayload> TYPE = new Type<>(DinoMod.id("rider_action"));
    private static final StreamCodec<RegistryFriendlyByteBuf, RiderActionPayload> CODEC =
        StreamCodec.composite(ByteBufCodecs.BOOL, RiderActionPayload::roar, RiderActionPayload::new);

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (order, context) -> context.queue(() -> {
            if (context.getPlayer().getVehicle() instanceof DinosaurEntity dinosaur && dinosaur.riding().rider() == context.getPlayer()) {
                if (order.roar()) {
                    dinosaur.riding().roar();
                } else {
                    dinosaur.riding().bite();
                }
            }
        }));
    }

    @Override
    public Type<RiderActionPayload> type() {
        return TYPE;
    }
}
