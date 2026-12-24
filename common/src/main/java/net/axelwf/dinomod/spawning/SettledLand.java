package net.axelwf.dinomod.spawning;

import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import net.axelwf.dinomod.entity.Visit;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.saveddata.SavedData;

/**
 * Remembers which land was loaded lately, in squares. Everywhere else dinosaurs already live there when a player arrives, instead of
 * coming one group at a time later. It forgets a square after the same time in which a {@link Visit} ends, so that is never many.
 */
final class SettledLand extends SavedData {
    /** Length of one square, in blocks. */
    static final int SIZE = 64;
    private static final String NAME = "dinomod_settled_land";
    private static final String SQUARES_TAG = "Squares";
    private static final String TIMES_TAG = "Times";

    /** When each square was loaded last. */
    private final Long2LongMap times = new Long2LongOpenHashMap();

    static SettledLand of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(SettledLand::new, SettledLand::load, null), NAME);
    }

    /** Whether nobody has been there for so long that others live there now. */
    boolean isNew(long square, long now) {
        return !times.containsKey(square) || now - times.get(square) > Visit.DAY;
    }

    void visit(long square, long now) {
        times.put(square, now);
        setDirty();
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        long latest = times.values().longStream().max().orElse(0L);
        times.values().removeIf(time -> latest - time > Visit.DAY);
        tag.putLongArray(SQUARES_TAG, times.keySet().toLongArray());
        tag.putLongArray(TIMES_TAG, times.values().toLongArray());
        return tag;
    }

    private static SettledLand load(CompoundTag tag, HolderLookup.Provider registries) {
        SettledLand land = new SettledLand();
        long[] squares = tag.getLongArray(SQUARES_TAG);
        long[] times = tag.getLongArray(TIMES_TAG);
        for (int i = 0; i < squares.length; i++) {
            land.times.put(squares[i], times[i]);
        }
        return land;
    }
}
