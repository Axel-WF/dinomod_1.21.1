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
    /** The same for whoever is {@link Crowd#isFleeting fleeting}, and only lives close to the player. */
    static final int SMALL_SIZE = 32;
    /** From this many on it forgets the squares that are empty again. A player has about 16 around him. */
    private static final int MOST_SHORT_TIMES = 1024;
    private static final String NAME = "dinomod_settled_land";
    private static final String SQUARES_TAG = "Squares";
    private static final String TIMES_TAG = "Times";

    /** Whoever is fleeting is gone after this many ticks without a player close by. */
    private static final int SHORT_WHILE = 200;

    /** When each square was loaded last. */
    private final Long2LongMap times = new Long2LongOpenHashMap();
    /** The same for the squares of the fleeting ones, only as far as those are counted. Never saved, because neither are they. */
    private final Long2LongMap shortTimes = new Long2LongOpenHashMap();

    static SettledLand of(ServerLevel level) {
        return level.getDataStorage().computeIfAbsent(new Factory<>(SettledLand::new, SettledLand::load, null), NAME);
    }

    /**
     * Whether nobody has been there for so long that others live there now.
     *
     * @param fleeting whether it is about those that are never there for long. Their squares are smaller
     */
    boolean isNew(long square, long now, boolean fleeting) {
        Long2LongMap times = fleeting ? shortTimes : this.times;
        return !times.containsKey(square) || now - times.get(square) > (fleeting ? SHORT_WHILE : Visit.DAY);
    }

    void visit(long square, long now, boolean fleeting) {
        if (!fleeting) {
            times.put(square, now);
            setDirty();
            return;
        }
        shortTimes.put(square, now);
        if (shortTimes.size() > MOST_SHORT_TIMES) {
            shortTimes.values().removeIf(time -> now - time > SHORT_WHILE);
        }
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
