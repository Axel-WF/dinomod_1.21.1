package net.axelwf.dinomod.network;

import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.roster.RosterView;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** What an open {@link net.axelwf.dinomod.roster.RosterMenu} shows from now on. */
public record RosterViewPayload(int menu, RosterView view) implements CustomPacketPayload {
    public static final Type<RosterViewPayload> TYPE = new Type<>(DinoMod.id("roster_view"));
    public static final StreamCodec<RegistryFriendlyByteBuf, RosterViewPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, RosterViewPayload::menu, RosterView.STREAM_CODEC, RosterViewPayload::view, RosterViewPayload::new);

    @Override
    public Type<RosterViewPayload> type() {
        return TYPE;
    }
}
