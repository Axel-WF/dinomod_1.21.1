package net.axelwf.dinomod.roster;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.axelwf.dinomod.entity.DinosaurColor;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Stat;
import net.axelwf.dinomod.entity.Talents;
import net.axelwf.dinomod.zoo.PaddockStationBlockEntity;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentSerialization;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * One of the {@link OwnedDinosaurs}, as its owner sees it on his computer.
 *
 * @param health from 0 to 1, or less than 0 while it is not loaded
 * @param doing what it does right now, or when it was seen the last time
 */
public record OwnedView(UUID id, Optional<String> name, EntityType<?> species, boolean female, float grown, Map<Integer, DinosaurColor> colors, Talents talents, Map<Stat, Integer> trained, Map<Stat, Integer> values, int level,
                        float health, Where where, Component doing, GlobalPos place) {
    public static final StreamCodec<RegistryFriendlyByteBuf, OwnedView> STREAM_CODEC = StreamCodec.of(OwnedView::write, OwnedView::read);

    /** To whom or what it belongs right now. */
    public enum Where {
        HERD,
        ANTENNA,
        PADDOCK,
        FREE,
        /** Not loaded. */
        AWAY
    }

    /** @param loaded null if it is not */
    static OwnedView of(Owned owned, @Nullable DinosaurEntity loaded) {
        Member member = owned.member();
        Where where = loaded == null ? Where.AWAY : loaded.herding().isMember() ? Where.HERD : loaded.work().isEmployed() ? Where.ANTENNA : loaded.residing().isResident() ? Where.PADDOCK : Where.FREE;
        return new OwnedView(owned.id(), owned.name(), member.species(), member.female(), member.grown(), member.colors(), owned.talents(), owned.trained(), owned.values(), owned.level(),
            loaded == null ? -1.0F : loaded.getHealth() / loaded.getMaxHealth(), where, doing(owned, loaded, where), owned.place());
    }

    private static Component doing(Owned owned, @Nullable DinosaurEntity loaded, Where where) {
        if (loaded == null) {
            return text("away", owned.day());
        }
        if (owned.expected().isPresent()) {
            return text("carrying", owned.expected().get().minutes());
        }
        if (loaded.isKnockedOut()) {
            return text("asleep");
        }
        if (!loaded.growth().isAdult()) {
            return text("young", Math.round(owned.member().grown() * 100.0F));
        }
        PaddockStationBlockEntity station = loaded.residing().station();
        Component said = switch (where) {
            case HERD -> loaded.herding().status();
            case ANTENNA -> loaded.work().status();
            case PADDOCK -> station == null ? null : station.status(loaded);
            default -> null;
        };
        return said != null ? said : text(loaded.isOrderedToSit() ? "stays" : loaded.residing().isWandering() ? "wanders" : "follows");
    }

    private static Component text(String key, Object... details) {
        return Component.translatable("compendium.dinomod.mine." + key, details);
    }

    public int trainedPoints() {
        return Math.max(level - talents.total(), 0);
    }

    public boolean isLoaded() {
        return where != Where.AWAY;
    }

    private static void write(RegistryFriendlyByteBuf buffer, OwnedView view) {
        buffer.writeUUID(view.id);
        buffer.writeOptional(view.name, FriendlyByteBuf::writeUtf);
        ByteBufCodecs.registry(Registries.ENTITY_TYPE).encode(buffer, view.species);
        buffer.writeBoolean(view.female);
        buffer.writeFloat(view.grown);
        buffer.writeMap(view.colors, FriendlyByteBuf::writeVarInt, FriendlyByteBuf::writeEnum);
        Talents.STREAM_CODEC.encode(buffer, view.talents);
        buffer.writeMap(view.trained, FriendlyByteBuf::writeEnum, FriendlyByteBuf::writeVarInt);
        buffer.writeMap(view.values, FriendlyByteBuf::writeEnum, FriendlyByteBuf::writeVarInt);
        buffer.writeVarInt(view.level);
        buffer.writeFloat(view.health);
        buffer.writeEnum(view.where);
        ComponentSerialization.STREAM_CODEC.encode(buffer, view.doing);
        GlobalPos.STREAM_CODEC.encode(buffer, view.place);
    }

    private static OwnedView read(RegistryFriendlyByteBuf buffer) {
        return new OwnedView(buffer.readUUID(), buffer.readOptional(FriendlyByteBuf::readUtf), ByteBufCodecs.registry(Registries.ENTITY_TYPE).decode(buffer), buffer.readBoolean(), buffer.readFloat(),
            buffer.readMap(HashMap::new, FriendlyByteBuf::readVarInt, from -> from.readEnum(DinosaurColor.class)), Talents.STREAM_CODEC.decode(buffer),
            buffer.readMap(HashMap::new, from -> from.readEnum(Stat.class), FriendlyByteBuf::readVarInt), buffer.readMap(HashMap::new, from -> from.readEnum(Stat.class), FriendlyByteBuf::readVarInt),
            buffer.readVarInt(), buffer.readFloat(), buffer.readEnum(Where.class), ComponentSerialization.STREAM_CODEC.decode(buffer), GlobalPos.STREAM_CODEC.decode(buffer));
    }
}
