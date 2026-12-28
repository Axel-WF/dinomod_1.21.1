package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.compendium.Compendiums;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

/** The player pressed the key for the book. */
public record OpenCompendiumPayload() implements CustomPacketPayload {
    public static final Type<OpenCompendiumPayload> TYPE = new Type<>(DinoMod.id("open_compendium"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OpenCompendiumPayload> CODEC = StreamCodec.unit(new OpenCompendiumPayload());

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player && Compendiums.hasBook(player)) {
                Compendiums.open(player);
            }
        }));
    }

    @Override
    public Type<OpenCompendiumPayload> type() {
        return TYPE;
    }
}
