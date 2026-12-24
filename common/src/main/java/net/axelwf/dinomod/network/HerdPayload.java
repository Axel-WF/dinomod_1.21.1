package net.axelwf.dinomod.network;

import java.util.List;
import java.util.UUID;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.herd.Herd;
import net.axelwf.dinomod.herd.HerdOrder.Mood;
import net.axelwf.dinomod.roster.Member;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.ByIdMap;

/** What a player's own herd is like from now on. */
public record HerdPayload(Mood mood, int points, List<UUID> members) implements CustomPacketPayload {
    public static final HerdPayload EMPTY = new HerdPayload(Mood.DEFENSIVE, 0, List.of());
    public static final Type<HerdPayload> TYPE = new Type<>(DinoMod.id("herd"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HerdPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.idMapper(ByIdMap.continuous(Mood::ordinal, Mood.values(), ByIdMap.OutOfBoundsStrategy.ZERO), Mood::ordinal), HerdPayload::mood,
        ByteBufCodecs.VAR_INT, HerdPayload::points, UUIDUtil.STREAM_CODEC.apply(ByteBufCodecs.list()), HerdPayload::members, HerdPayload::new);

    public static HerdPayload of(Herd herd) {
        return new HerdPayload(herd.mood(), herd.points(), herd.members().stream().map(Member::id).toList());
    }

    @Override
    public Type<HerdPayload> type() {
        return TYPE;
    }
}
