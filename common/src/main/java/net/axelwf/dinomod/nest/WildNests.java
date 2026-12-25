package net.axelwf.dinomod.nest;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;
import org.jetbrains.annotations.Nullable;

/**
 * Every wild nest of a dimension that somebody has come close to, and who lives there. The nests cannot know that themselves: they could not
 * tell whether a parent is dead or just far away, and would make a second family, or none at all.
 */
public final class WildNests extends SavedData {
    private static final String FILE = "dinomod_wild_nests";
    private static final String NESTS_TAG = "Nests";
    private static final String PLACE_TAG = "Place";

    private final Map<BlockPos, WildNest> nests = new HashMap<>();

    public static WildNests of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(WildNests::new, WildNests::load, null), FILE);
    }

    /** Null if there is none, or not anymore. */
    public @Nullable WildNest at(BlockPos place) {
        return nests.get(place);
    }

    /** Runs as long as the nest is loaded. */
    void tick(ServerLevel level, NestBlockEntity nest) {
        nests.computeIfAbsent(nest.getBlockPos(), WildNest::new).tick(level, nest, this);
    }

    /** Somebody took an egg or breaks the nest. */
    void robbed(ServerLevel level, BlockPos place, Player thief) {
        WildNest nest = at(place);
        if (nest != null) {
            nest.robbed(level, thief);
        }
    }

    /** It is broken. Whoever is left becomes an ordinary wild one as soon as it notices. */
    public void forget(BlockPos place) {
        if (nests.remove(place) != null) {
            setDirty();
        }
    }

    /** It died, belongs to somebody now, or is gone in another way. */
    public void leave(BlockPos place, UUID member) {
        WildNest nest = at(place);
        if (nest != null && nest.remove(member)) {
            setDirty();
        }
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        ListTag list = new ListTag();
        nests.forEach((place, nest) -> {
            CompoundTag saved = nest.save();
            saved.put(PLACE_TAG, NbtUtils.writeBlockPos(place));
            list.add(saved);
        });
        tag.put(NESTS_TAG, list);
        return tag;
    }

    private static WildNests load(CompoundTag tag, HolderLookup.Provider registries) {
        WildNests nests = new WildNests();
        for (Tag saved : tag.getList(NESTS_TAG, Tag.TAG_COMPOUND)) {
            CompoundTag nest = (CompoundTag) saved;
            NbtUtils.readBlockPos(nest, PLACE_TAG).ifPresent(place -> nests.nests.put(place, WildNest.load(place, nest)));
        }
        return nests;
    }
}
