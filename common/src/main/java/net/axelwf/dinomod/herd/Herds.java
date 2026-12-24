package net.axelwf.dinomod.herd;

import dev.architectury.event.events.common.PlayerEvent;
import dev.architectury.networking.NetworkManager;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.axelwf.dinomod.network.HerdPayload;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.saveddata.SavedData;

/** The herds of all players. Saved with the overworld, because a herd goes wherever its owner goes. */
public final class Herds extends SavedData {
    private static final String FILE = "dinomod_herds";
    private static final String TAG = "Herds";

    private final Map<UUID, Herd> herds = new HashMap<>();
    private MinecraftServer server;

    public static void register() {
        PlayerEvent.PLAYER_JOIN.register(player -> of(player.server).tell(player.getUUID()));
    }

    public static Herds of(MinecraftServer server) {
        Herds herds = server.overworld().getDataStorage().computeIfAbsent(new Factory<>(Herds::new, Herds::load, null), FILE);
        herds.server = server;
        return herds;
    }

    /** Everyone has one, but it may be empty. */
    public Herd herd(UUID owner) {
        return herds.computeIfAbsent(owner, id -> new Herd(this, id));
    }

    /** Has to follow every change of a herd. */
    void changed(Herd herd) {
        setDirty();
        tell(herd.owner());
    }

    /** Shows a player on the wheel what their herd is like. */
    private void tell(UUID owner) {
        ServerPlayer player = server.getPlayerList().getPlayer(owner);
        if (player != null) {
            NetworkManager.sendToPlayer(player, HerdPayload.of(herd(owner)));
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        herds.values().stream().filter(herd -> !herd.isUntouched()).forEach(herd -> list.add(herd.save(registries)));
        tag.put(TAG, list);
        return tag;
    }

    private static Herds load(CompoundTag tag, HolderLookup.Provider registries) {
        Herds herds = new Herds();
        for (Tag saved : tag.getList(TAG, Tag.TAG_COMPOUND)) {
            Herd herd = Herd.load(herds, (CompoundTag) saved, registries);
            herds.herds.put(herd.owner(), herd);
        }
        return herds;
    }
}
