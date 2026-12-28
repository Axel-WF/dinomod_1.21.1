package net.axelwf.dinomod.network;

import java.util.Optional;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.family.Family;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * The family tree that the player asked for.
 *
 * @param family nothing if he has no dinosaurs
 */
public record FamilyPayload(Optional<Family> family) implements CustomPacketPayload {
    public static final Type<FamilyPayload> TYPE = new Type<>(DinoMod.id("family"));
    public static final StreamCodec<RegistryFriendlyByteBuf, FamilyPayload> CODEC = StreamCodec.composite(ByteBufCodecs.optional(Family.STREAM_CODEC), FamilyPayload::family, FamilyPayload::new);

    @Override
    public Type<FamilyPayload> type() {
        return TYPE;
    }
}
