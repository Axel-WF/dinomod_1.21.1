package net.axelwf.dinomod.network;

import java.util.List;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.roster.OwnedView;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** All dinosaurs of the player, because he asked for them. */
public record OwnedPayload(List<OwnedView> dinosaurs) implements CustomPacketPayload {
    public static final Type<OwnedPayload> TYPE = new Type<>(DinoMod.id("owned"));
    public static final StreamCodec<RegistryFriendlyByteBuf, OwnedPayload> CODEC = StreamCodec.composite(OwnedView.STREAM_CODEC.apply(ByteBufCodecs.list()), OwnedPayload::dinosaurs, OwnedPayload::new);

    @Override
    public Type<OwnedPayload> type() {
        return TYPE;
    }
}
