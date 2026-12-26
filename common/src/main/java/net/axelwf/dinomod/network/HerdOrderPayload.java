package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.herd.Audience;
import net.axelwf.dinomod.herd.Everyone;
import net.axelwf.dinomod.herd.HerdOrder;
import net.axelwf.dinomod.herd.Herds;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.ByIdMap;
import net.minecraft.world.entity.Entity;

/**
 * What a player tells their herd, or everyone else.
 *
 * @param target the id of what the player looks at, or {@link #NOTHING}
 */
public record HerdOrderPayload(Audience audience, HerdOrder order, int target) implements CustomPacketPayload {
    public static final int NOTHING = -1;
    private static final Type<HerdOrderPayload> TYPE = new Type<>(DinoMod.id("herd_order"));
    private static final StreamCodec<RegistryFriendlyByteBuf, HerdOrderPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.idMapper(ByIdMap.continuous(Audience::ordinal, Audience.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Audience::ordinal), HerdOrderPayload::audience,
        ByteBufCodecs.idMapper(ByIdMap.continuous(HerdOrder::ordinal, HerdOrder.values(), ByIdMap.OutOfBoundsStrategy.ZERO), HerdOrder::ordinal), HerdOrderPayload::order,
        ByteBufCodecs.VAR_INT, HerdOrderPayload::target, HerdOrderPayload::new);

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer() instanceof ServerPlayer player && player.isAlive() && !player.isSpectator() && payload.audience().orders().contains(payload.order())) {
                Entity target = player.level().getEntity(payload.target());
                switch (payload.audience()) {
                    case HERD -> Herds.of(player.server).herd(player.getUUID()).order(player, payload.order(), target);
                    case EVERYONE -> Everyone.order(player, payload.order(), target);
                }
            }
        }));
    }

    @Override
    public Type<HerdOrderPayload> type() {
        return TYPE;
    }
}
