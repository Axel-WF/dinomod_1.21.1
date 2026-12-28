package net.axelwf.dinomod.family;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * Two parents with their own ones and with all their young, as one sees them on the screen. {@link Families} makes them.
 *
 * @param chosen the one it is about
 * @param father with his parents. Nothing if nobody knows him
 * @param children without their parents
 * @param here those that still belong to the player. All others are dead or somebody else's
 * @param parents those that have young ones in another family as well
 * @param number which of his families it is, from 1, or 0 if this is somebody without one
 */
public record Family(EntityType<?> species, UUID chosen, Optional<Relative> father, Optional<Relative> mother, List<Relative> children, List<Unborn> unborn, Set<UUID> here, Set<UUID> parents, int number, int families) {
    public static final StreamCodec<RegistryFriendlyByteBuf, Family> STREAM_CODEC = StreamCodec.of(Family::write, Family::read);

    /** Null if it is nobody in here. */
    public @Nullable Relative relative(UUID id) {
        for (Relative child : children) {
            if (child.id().equals(id)) {
                return child;
            }
        }
        for (Optional<Relative> parent : List.of(father, mother)) {
            if (parent.isPresent()) {
                if (parent.get().id().equals(id)) {
                    return parent.get();
                }
                Optional<Origin> origin = parent.get().origin();
                Optional<Relative> grandparent = origin.flatMap(Origin::father).filter(one -> one.id().equals(id)).or(() -> origin.flatMap(Origin::mother).filter(one -> one.id().equals(id)));
                if (grandparent.isPresent()) {
                    return grandparent.get();
                }
            }
        }
        return null;
    }

    private static void write(RegistryFriendlyByteBuf buffer, Family family) {
        ByteBufCodecs.registry(Registries.ENTITY_TYPE).encode(buffer, family.species);
        buffer.writeUUID(family.chosen);
        buffer.writeOptional(family.father, Relative::write);
        buffer.writeOptional(family.mother, Relative::write);
        buffer.writeCollection(family.children, Relative::write);
        buffer.writeCollection(family.unborn, Unborn::write);
        buffer.writeCollection(family.here, UUIDUtil.STREAM_CODEC);
        buffer.writeCollection(family.parents, UUIDUtil.STREAM_CODEC);
        buffer.writeVarInt(family.number);
        buffer.writeVarInt(family.families);
    }

    private static Family read(RegistryFriendlyByteBuf buffer) {
        return new Family(ByteBufCodecs.registry(Registries.ENTITY_TYPE).decode(buffer), buffer.readUUID(), buffer.readOptional(Relative::read), buffer.readOptional(Relative::read), buffer.readList(Relative::read), buffer.readList(Unborn::read),
            Set.copyOf(buffer.readList(UUIDUtil.STREAM_CODEC)), Set.copyOf(buffer.readList(UUIDUtil.STREAM_CODEC)), buffer.readVarInt(), buffer.readVarInt());
    }
}
