package net.axelwf.dinomod.network;

import java.util.HashMap;
import java.util.Map;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.compendium.Guide;
import net.axelwf.dinomod.compendium.Page;
import net.axelwf.dinomod.compendium.goal.GoalsView;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EntityType;

/**
 * Opens the book or the computer, with everything that is in it.
 *
 * @param album under which name his computer keeps his pictures of this world
 * @param computer whether it is the block with that name, and not the book
 */
public record CompendiumPayload(Map<EntityType<?>, Page> pages, Guide guide, GoalsView goals, String album, boolean computer) implements CustomPacketPayload {
    public static final Type<CompendiumPayload> TYPE = new Type<>(DinoMod.id("compendium"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CompendiumPayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.map(HashMap::new, ByteBufCodecs.registry(Registries.ENTITY_TYPE), Page.STREAM_CODEC), CompendiumPayload::pages,
        Guide.STREAM_CODEC, CompendiumPayload::guide, GoalsView.STREAM_CODEC, CompendiumPayload::goals, ByteBufCodecs.STRING_UTF8, CompendiumPayload::album,
        ByteBufCodecs.BOOL, CompendiumPayload::computer, CompendiumPayload::new);

    public CompendiumPayload {
        // In singleplayer both sides would share it.
        pages = Map.copyOf(pages);
    }

    @Override
    public Type<CompendiumPayload> type() {
        return TYPE;
    }
}
