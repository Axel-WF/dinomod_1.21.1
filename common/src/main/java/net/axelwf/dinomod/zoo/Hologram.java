package net.axelwf.dinomod.zoo;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import java.util.Map;
import java.util.Optional;
import net.axelwf.dinomod.compendium.Coat;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.entity.EntityType;

/**
 * What a {@link HologramProjectorBlockEntity} shows.
 *
 * @param coat nothing for the usual colors of its species
 * @param real whether it is as big as the living animal, and not only as big as a room has space for
 */
public record Hologram(EntityType<?> species, boolean female, Optional<Coat> coat, StandPose pose, boolean real) {
    public static final Codec<Hologram> CODEC = RecordCodecBuilder.create(hologram -> hologram.group(
        BuiltInRegistries.ENTITY_TYPE.byNameCodec().fieldOf("species").forGetter(Hologram::species),
        Codec.BOOL.optionalFieldOf("female", false).forGetter(Hologram::female),
        Coat.CODEC.optionalFieldOf("coat").forGetter(Hologram::coat),
        StringRepresentable.fromEnum(StandPose::values).optionalFieldOf("pose", StandPose.STANDING).forGetter(Hologram::pose),
        Codec.BOOL.optionalFieldOf("real", false).forGetter(Hologram::real)
    ).apply(hologram, Hologram::new));
    private static final StreamCodec<ByteBuf, StandPose> POSE = ByteBufCodecs.idMapper(StandPose::byId, StandPose::ordinal);
    public static final StreamCodec<RegistryFriendlyByteBuf, Hologram> STREAM_CODEC = StreamCodec.composite(
        ByteBufCodecs.registry(Registries.ENTITY_TYPE), Hologram::species, ByteBufCodecs.BOOL, Hologram::female, ByteBufCodecs.optional(Coat.STREAM_CODEC), Hologram::coat,
        POSE, Hologram::pose, ByteBufCodecs.BOOL, Hologram::real, Hologram::new);

    /** What it looks like before anybody changes it. Males, because of some species only they have antlers. */
    public static Hologram of(EntityType<?> species, boolean real) {
        return new Hologram(species, false, Optional.empty(), StandPose.STANDING, real).fitting();
    }

    /** The same, but in a pose that its species has. */
    public Hologram fitting() {
        Exhibit exhibit = exhibit();
        return pose.suits(exhibit) ? this : with(StandPose.usual(exhibit, false));
    }

    public Hologram with(StandPose pose) {
        return new Hologram(species, female, coat, pose, real);
    }

    /** An adult of its species. */
    public Exhibit exhibit() {
        DinosaurSpecies known = DinosaurSpecies.of(species);
        Map<Integer, DinosaurColor> colors = coat.map(one -> one.on(known, female)).orElseGet(() -> known.palette().defaultColors(female));
        return new Exhibit(species, known, female, 1.0F, colors, Optional.empty(), false);
    }
}
