package net.axelwf.dinomod.network;

import java.util.Optional;
import java.util.Set;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.compendium.Page;
import net.axelwf.dinomod.compendium.Step;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.EntityType;

/**
 * One page of the player has changed.
 *
 * @param reached the step it was, if it is one
 * @param skull whether it earned him a new skull
 */
public record CompendiumPagePayload(EntityType<?> species, Page page, Optional<Step> reached, boolean skull) implements CustomPacketPayload {
    public static final Type<CompendiumPagePayload> TYPE = new Type<>(DinoMod.id("compendium_page"));
    public static final StreamCodec<RegistryFriendlyByteBuf, CompendiumPagePayload> CODEC = StreamCodec.composite(
        ByteBufCodecs.registry(Registries.ENTITY_TYPE), CompendiumPagePayload::species, Page.STREAM_CODEC, CompendiumPagePayload::page,
        ByteBufCodecs.optional(ByteBufCodecs.idMapper(id -> Step.values()[id], Step::ordinal)), CompendiumPagePayload::reached,
        ByteBufCodecs.BOOL, CompendiumPagePayload::skull, CompendiumPagePayload::new);

    public static CompendiumPagePayload of(EntityType<?> species, Page before, Page after) {
        Set<Step> known = before.steps();
        DinosaurSpecies dinosaur = DinosaurSpecies.of(species);
        return new CompendiumPagePayload(species, after, after.steps().stream().filter(step -> !known.contains(step)).findFirst(), after.skulls(dinosaur) > before.skulls(dinosaur));
    }

    @Override
    public Type<CompendiumPagePayload> type() {
        return TYPE;
    }
}
