package net.axelwf.dinomod.network;

import java.util.List;
import java.util.Optional;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.compendium.Moment;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EntityType;

/**
 * Who is in front of the player's camera, and what it does.
 *
 * @param level its level, or 0 if it has none
 * @param moments all that happens right now and has a place on its page. None if it only stands around
 * @param picture whether this is what is in the picture that he has just taken
 * @param album under which name his computer keeps his pictures of this world
 */
public record SubjectPayload(Optional<EntityType<?>> species, int level, List<Moment> moments, boolean picture, String album) implements CustomPacketPayload {
    public static final Type<SubjectPayload> TYPE = new Type<>(DinoMod.id("camera_subject"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SubjectPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.optional(ByteBufCodecs.registry(Registries.ENTITY_TYPE)), SubjectPayload::species, ByteBufCodecs.VAR_INT, SubjectPayload::level,
        ByteBufCodecs.idMapper(id -> Moment.values()[id], Moment::ordinal).apply(ByteBufCodecs.list()), SubjectPayload::moments,
        ByteBufCodecs.BOOL, SubjectPayload::picture, ByteBufCodecs.STRING_UTF8, SubjectPayload::album, SubjectPayload::new);

    @Override
    public Type<SubjectPayload> type() {
        return TYPE;
    }
}
