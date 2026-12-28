package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import java.util.Optional;
import java.util.UUID;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.family.Families;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;

/** The player wants to see a family tree, see {@link Families#find}. */
public record AskFamilyPayload(Optional<UUID> animal, Families.Way way, int number) implements CustomPacketPayload {
    public static final Type<AskFamilyPayload> TYPE = new Type<>(DinoMod.id("ask_family"));
    public static final StreamCodec<RegistryFriendlyByteBuf, AskFamilyPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.optional(UUIDUtil.STREAM_CODEC), AskFamilyPayload::animal,
        ByteBufCodecs.idMapper(ByIdMap.continuous(Families.Way::ordinal, Families.Way.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Families.Way::ordinal), AskFamilyPayload::way,
        ByteBufCodecs.VAR_INT, AskFamilyPayload::number, AskFamilyPayload::new);

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player) {
                NetworkManager.sendToPlayer(player, new FamilyPayload(Families.find(player, payload.animal, payload.way, payload.number)));
            }
        }));
    }

    @Override
    public Type<AskFamilyPayload> type() {
        return TYPE;
    }
}
