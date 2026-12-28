package net.axelwf.dinomod.family;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.axelwf.dinomod.entity.Stat;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * Where a dinosaur that was bred comes from. It carries this with it, so its line is known even when its parents are dead or far away. That is its
 * parents and theirs, and never more: of the oldest ones only the marks are left that say which of their points came from whom.
 *
 * @param father nothing if nobody knows him. The same goes for the mother
 * @param paternal the stats it has from its father. All others are from its mother
 * @param paternalColors the same for the regions of its skin, from 1
 * @param mutated the stat in which it has one more point than the parent that has given it to it
 * @param newColor the region with a color that none of its parents has
 */
public record Origin(Optional<Relative> father, Optional<Relative> mother, Set<Stat> paternal, Set<Integer> paternalColors, Optional<Stat> mutated, Optional<Integer> newColor) {
    public static final Codec<Origin> CODEC = Codec.recursive("Origin", self -> RecordCodecBuilder.create(origin -> origin.group(
        Relative.codec(self).optionalFieldOf("father").forGetter(Origin::father),
        Relative.codec(self).optionalFieldOf("mother").forGetter(Origin::mother),
        Stat.CODEC.listOf().<Set<Stat>>xmap(Set::copyOf, List::copyOf).optionalFieldOf("paternal", Set.of()).forGetter(Origin::paternal),
        Codec.INT.listOf().<Set<Integer>>xmap(Set::copyOf, List::copyOf).optionalFieldOf("paternal_colors", Set.of()).forGetter(Origin::paternalColors),
        Stat.CODEC.optionalFieldOf("mutated").forGetter(Origin::mutated),
        Codec.INT.optionalFieldOf("new_color").forGetter(Origin::newColor)
    ).apply(origin, Origin::new)));
    public static final StreamCodec<FriendlyByteBuf, Origin> STREAM_CODEC = StreamCodec.of(Origin::write, Origin::read);

    public Origin {
        paternal = Set.copyOf(paternal);
        paternalColors = Set.copyOf(paternalColors);
    }

    /** With a mutation at birth. */
    public Origin with(Optional<Stat> mutated, int newColor) {
        return new Origin(father, mother, paternal, paternalColors, mutated, Optional.of(newColor));
    }

    private Origin with(Optional<Relative> father, Optional<Relative> mother) {
        return new Origin(father, mother, paternal, paternalColors, mutated, newColor);
    }

    /** What its young ones have to know of it: its parents, but not theirs. */
    Origin shortened() {
        return with(father.map(Relative::alone), mother.map(Relative::alone));
    }

    /** Only from whom it has what. */
    Origin marks() {
        return with(Optional.empty(), Optional.empty());
    }

    /** The same, but with what is known of its parents by now. */
    Origin renewed(UnaryOperator<Relative> now) {
        return with(father.map(now), mother.map(now));
    }

    public Optional<UUID> fatherId() {
        return father.map(Relative::id);
    }

    public Optional<UUID> motherId() {
        return mother.map(Relative::id);
    }

    public boolean isChildOf(UUID parent) {
        return fatherId().filter(parent::equals).isPresent() || motherId().filter(parent::equals).isPresent();
    }

    /** The other parent of a child of this one. */
    public Optional<UUID> mateOf(UUID parent) {
        return fatherId().filter(parent::equals).isPresent() ? motherId() : fatherId();
    }

    // ---- over the network

    static void write(FriendlyByteBuf buffer, Origin origin) {
        buffer.writeOptional(origin.father, Relative::write);
        buffer.writeOptional(origin.mother, Relative::write);
        buffer.writeCollection(origin.paternal, FriendlyByteBuf::writeEnum);
        buffer.writeCollection(origin.paternalColors, FriendlyByteBuf::writeVarInt);
        buffer.writeOptional(origin.mutated, FriendlyByteBuf::writeEnum);
        buffer.writeOptional(origin.newColor, FriendlyByteBuf::writeVarInt);
    }

    static Origin read(FriendlyByteBuf buffer) {
        return new Origin(buffer.readOptional(Relative::read), buffer.readOptional(Relative::read), Set.copyOf(buffer.readList(from -> from.readEnum(Stat.class))), Set.copyOf(buffer.readList(FriendlyByteBuf::readVarInt)),
            buffer.readOptional(from -> from.readEnum(Stat.class)), buffer.readOptional(FriendlyByteBuf::readVarInt));
    }
}
