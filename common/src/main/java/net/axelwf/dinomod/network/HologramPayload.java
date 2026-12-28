package net.axelwf.dinomod.network;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.compendium.Coat;
import net.axelwf.dinomod.zoo.Hologram;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EntityType;

/**
 * Opens the screen of a projector.
 *
 * @param shown nothing while it is off
 * @param animals everybody the player may choose, with the looks he knows of them
 */
public record HologramPayload(BlockPos projector, Optional<Hologram> shown, Map<EntityType<?>, List<Coat>> animals) implements CustomPacketPayload {
    public static final Type<HologramPayload> TYPE = new Type<>(DinoMod.id("hologram"));
    public static final StreamCodec<RegistryFriendlyByteBuf, HologramPayload> CODEC = StreamCodec.composite(
        BlockPos.STREAM_CODEC, HologramPayload::projector, ByteBufCodecs.optional(Hologram.STREAM_CODEC), HologramPayload::shown,
        ByteBufCodecs.map(HashMap::new, ByteBufCodecs.registry(Registries.ENTITY_TYPE), Coat.STREAM_CODEC.apply(ByteBufCodecs.list())), HologramPayload::animals, HologramPayload::new);

    @Override
    public Type<HologramPayload> type() {
        return TYPE;
    }
}
