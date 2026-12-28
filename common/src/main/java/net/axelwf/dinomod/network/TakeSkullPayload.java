package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.compendium.Compendiums;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;

/**
 * The player takes a skull that he has earned out of his book.
 *
 * @param metal 1 for copper, 2 for silver, 3 for gold
 */
public record TakeSkullPayload(EntityType<?> species, int metal) implements CustomPacketPayload {
    public static final Type<TakeSkullPayload> TYPE = new Type<>(DinoMod.id("take_skull"));
    public static final StreamCodec<RegistryFriendlyByteBuf, TakeSkullPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.registry(Registries.ENTITY_TYPE), TakeSkullPayload::species, ByteBufCodecs.VAR_INT, TakeSkullPayload::metal, TakeSkullPayload::new);

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) {
                Compendiums.takeSkull(player, payload.species, payload.metal);
            }
        }));
    }

    @Override
    public Type<TakeSkullPayload> type() {
        return TYPE;
    }
}
