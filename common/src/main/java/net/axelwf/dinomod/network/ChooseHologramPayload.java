package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import java.util.Optional;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.zoo.Hologram;
import net.axelwf.dinomod.zoo.HologramProjectorBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/**
 * The player chooses what a projector shows.
 *
 * @param hologram nothing to turn it off
 */
public record ChooseHologramPayload(BlockPos projector, Optional<Hologram> hologram) implements CustomPacketPayload {
    public static final Type<ChooseHologramPayload> TYPE = new Type<>(DinoMod.id("choose_hologram"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ChooseHologramPayload> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, ChooseHologramPayload::projector, ByteBufCodecs.optional(Hologram.STREAM_CODEC), ChooseHologramPayload::hologram, ChooseHologramPayload::new);

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) {
                HologramProjectorBlockEntity.choose(player, payload.projector, payload.hologram.orElse(null));
            }
        }));
    }

    @Override
    public Type<ChooseHologramPayload> type() {
        return TYPE;
    }
}
