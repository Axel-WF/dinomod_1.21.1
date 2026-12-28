package net.axelwf.dinomod.compendium.goal;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;

/**
 * What the page with the goals shows.
 *
 * @param stage number of the one the player is in
 * @param stages the pictures of all of them, from the first one on
 */
public record GoalsView(int stage, List<Item> stages, List<Entry> goals) {
    public static final GoalsView EMPTY = new GoalsView(1, List.of(), List.of());
    private static final StreamCodec<RegistryFriendlyByteBuf, Item> ITEM = ByteBufCodecs.registry(Registries.ITEM);
    public static final StreamCodec<RegistryFriendlyByteBuf, GoalsView> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.VAR_INT, GoalsView::stage, ITEM.apply(ByteBufCodecs.list()), GoalsView::stages, Entry.STREAM_CODEC.apply(ByteBufCodecs.list()), GoalsView::goals, GoalsView::new);

    public record Entry(Component title, Component hint, Optional<EntityType<?>> animal, Optional<Item> item) {
        private static final StreamCodec<RegistryFriendlyByteBuf, EntityType<?>> TYPE = ByteBufCodecs.registry(Registries.ENTITY_TYPE);
        private static final StreamCodec<RegistryFriendlyByteBuf, Entry> STREAM_CODEC = StreamCodec.composite(
            ComponentSerialization.TRUSTED_STREAM_CODEC, Entry::title, ComponentSerialization.TRUSTED_STREAM_CODEC, Entry::hint, ByteBufCodecs.optional(TYPE), Entry::animal, ByteBufCodecs.optional(ITEM), Entry::item, Entry::new);
    }
}
