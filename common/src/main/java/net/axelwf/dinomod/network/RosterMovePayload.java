package net.axelwf.dinomod.network;

import dev.architectury.networking.NetworkManager;
import java.util.UUID;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.roster.RosterMenu;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A click on a dinosaur in a {@link RosterMenu}: register it, or send it away. */
public record RosterMovePayload(int menu, UUID dinosaur, boolean in) implements CustomPacketPayload {
    private static final Type<RosterMovePayload> TYPE = new Type<>(DinoMod.id("roster_move"));
    private static final StreamCodec<RegistryFriendlyByteBuf, RosterMovePayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, RosterMovePayload::menu, UUIDUtil.STREAM_CODEC, RosterMovePayload::dinosaur, ByteBufCodecs.BOOL, RosterMovePayload::in, RosterMovePayload::new);

    public static void register() {
        NetworkManager.registerReceiver(NetworkManager.c2s(), TYPE, CODEC, (payload, context) -> context.queue(() -> {
            if (context.getPlayer().containerMenu instanceof RosterMenu menu && menu.containerId == payload.menu()) {
                menu.move(payload.dinosaur(), payload.in());
            }
        }));
    }

    @Override
    public Type<RosterMovePayload> type() {
        return TYPE;
    }
}
