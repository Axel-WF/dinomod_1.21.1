package net.axelwf.dinomod.roster;

import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.RegistryOps;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * All tame dinosaurs of all players, also those that are not loaded. Each says now and then what it is like, and when it dies or belongs to somebody
 * else. Those from before there was this are in it as soon as they are loaded again. Saved with the overworld.
 */
public final class OwnedDinosaurs extends SavedData {
    private static final String FILE = "dinomod_owned";
    private static final String TAG = "Dinosaurs";

    private final Map<UUID, Map<UUID, Owned>> byOwner = new HashMap<>();
    private final Map<UUID, UUID> owners = new HashMap<>();

    public static OwnedDinosaurs of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(new Factory<>(OwnedDinosaurs::new, OwnedDinosaurs::load, null), FILE);
    }

    /** What one of them is like now. Whoever is dead or wild is not in here. */
    public static void update(DinosaurEntity dinosaur) {
        if (!(dinosaur.level() instanceof ServerLevel level)) {
            return;
        }
        if (dinosaur.isTame() && dinosaur.getOwnerUUID() != null && dinosaur.isAlive()) {
            of(level.getServer()).put(Owned.of(dinosaur));
        } else {
            forget(level.getServer(), dinosaur.getUUID());
        }
    }

    public static void forget(MinecraftServer server, UUID dinosaur) {
        OwnedDinosaurs all = of(server);
        UUID owner = all.owners.remove(dinosaur);
        if (owner != null) {
            all.byOwner.get(owner).remove(dinosaur);
            all.setDirty();
        }
    }

    /** Asks everybody of this player who is loaded, instead of waiting until they say it themselves. */
    public void refresh(MinecraftServer server, UUID owner) {
        for (ServerLevel level : server.getAllLevels()) {
            List.copyOf(((DinosaurTracker) level).dinomod$dinosaurs()).stream().filter(dinosaur -> owner.equals(dinosaur.getOwnerUUID())).forEach(OwnedDinosaurs::update);
        }
    }

    private void put(Owned now) {
        UUID owner = now.member().owner();
        UUID before = owners.put(now.id(), owner);
        if (before != null && !before.equals(owner)) {
            byOwner.get(before).remove(now.id());
        }
        if (!now.equals(byOwner.computeIfAbsent(owner, id -> new LinkedHashMap<>()).put(now.id(), now))) {
            setDirty();
        }
    }

    public Collection<Owned> of(UUID owner) {
        return byOwner.getOrDefault(owner, Map.of()).values();
    }

    /** Everybody he has, as they are right now. */
    public static List<OwnedView> view(ServerPlayer player) {
        OwnedDinosaurs all = of(player.server);
        all.refresh(player.server, player.getUUID());
        return all.of(player.getUUID()).stream().map(owned -> {
            ServerLevel level = player.server.getLevel(owned.place().dimension());
            return OwnedView.of(owned, level != null && level.getEntity(owned.id()) instanceof DinosaurEntity dinosaur && dinosaur.isAlive() ? dinosaur : null);
        }).toList();
    }

    /** Null if it does not belong to this player. */
    public @Nullable Owned get(UUID owner, UUID dinosaur) {
        return byOwner.getOrDefault(owner, Map.of()).get(dinosaur);
    }

    // ---- saving

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ListTag list = new ListTag();
        byOwner.values().forEach(owned -> owned.values().forEach(one -> list.add(Owned.CODEC.encodeStart(ops, one).getOrThrow())));
        tag.put(TAG, list);
        return tag;
    }

    private static OwnedDinosaurs load(CompoundTag tag, HolderLookup.Provider registries) {
        OwnedDinosaurs all = new OwnedDinosaurs();
        RegistryOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        // One by one, so that a mistake in one of them does not cost everybody theirs.
        for (Tag saved : tag.getList(TAG, Tag.TAG_COMPOUND)) {
            Owned.CODEC.parse(ops, saved).result().ifPresent(all::put);
        }
        all.setDirty(false);
        return all;
    }
}
