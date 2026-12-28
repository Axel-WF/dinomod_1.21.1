package net.axelwf.dinomod.family;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.UnaryOperator;
import net.axelwf.dinomod.egg.DinosaurEgg;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Talents;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * What a family remembers about one of its own. Its species is always that of the others.
 *
 * @param name the one its owner has given it
 * @param level the last one that somebody knows of
 * @param origin nothing if it was not bred
 */
public record Relative(UUID id, Optional<String> name, boolean female, Map<Integer, DinosaurColor> colors, Talents talents, int level, Optional<Origin> origin) {
    public static final StreamCodec<FriendlyByteBuf, Relative> STREAM_CODEC = StreamCodec.of(Relative::write, Relative::read);
    private static final int LONGEST_NAME = 50;

    public Relative {
        colors = Map.copyOf(colors);
    }

    static Codec<Relative> codec(Codec<Origin> origin) {
        return RecordCodecBuilder.create(relative -> relative.group(
            UUIDUtil.CODEC.fieldOf("id").forGetter(Relative::id),
            Codec.STRING.optionalFieldOf("name").forGetter(Relative::name),
            Codec.BOOL.optionalFieldOf("female", false).forGetter(Relative::female),
            DinosaurEgg.COLORS_CODEC.fieldOf("colors").forGetter(Relative::colors),
            Talents.CODEC.fieldOf("talents").forGetter(Relative::talents),
            Codec.INT.fieldOf("level").forGetter(Relative::level),
            origin.optionalFieldOf("origin").forGetter(Relative::origin)
        ).apply(relative, Relative::new));
    }

    /** As a parent, with its own parents. */
    public static Relative of(DinosaurEntity dinosaur) {
        return new Relative(dinosaur.getUUID(), nameOf(dinosaur), dinosaur.isFemale(), dinosaur.colors(), dinosaur.levels().talents(), dinosaur.levels().level(), dinosaur.breeding().origin().map(Origin::shortened));
    }

    public static Optional<String> nameOf(DinosaurEntity dinosaur) {
        return Optional.ofNullable(dinosaur.getCustomName()).map(name -> name.getString(LONGEST_NAME)).filter(name -> !name.isBlank());
    }

    private Relative with(Optional<Origin> origin) {
        return new Relative(id, name, female, colors, talents, level, origin);
    }

    /** Without its parents. */
    public Relative alone() {
        return with(origin.map(Origin::marks));
    }

    /** With what is known of its parents by now. */
    public Relative renewed(UnaryOperator<Relative> now) {
        return with(origin.map(known -> known.renewed(now)));
    }

    // ---- over the network

    static void write(FriendlyByteBuf buffer, Relative relative) {
        buffer.writeUUID(relative.id);
        buffer.writeOptional(relative.name, FriendlyByteBuf::writeUtf);
        buffer.writeBoolean(relative.female);
        buffer.writeMap(relative.colors, FriendlyByteBuf::writeVarInt, FriendlyByteBuf::writeEnum);
        Talents.STREAM_CODEC.encode(buffer, relative.talents);
        buffer.writeVarInt(relative.level);
        buffer.writeOptional(relative.origin, Origin::write);
    }

    static Relative read(FriendlyByteBuf buffer) {
        return new Relative(buffer.readUUID(), buffer.readOptional(FriendlyByteBuf::readUtf), buffer.readBoolean(), buffer.readMap(HashMap::new, FriendlyByteBuf::readVarInt, from -> from.readEnum(DinosaurColor.class)),
            Talents.STREAM_CODEC.decode(buffer), buffer.readVarInt(), buffer.readOptional(Origin::read));
    }
}
