package net.axelwf.dinomod.entity;

import net.minecraft.nbt.CompoundTag;

/**
 * A wild one that came by itself also goes away by itself, once nobody has been there for a while. Otherwise they would pile up in the
 * world, because vanilla keeps animals forever. Whoever got to know a player stays.
 */
public final class Visit {
    /** One day in the game. After that a land that was not loaded has new animals, see {@code SettledLand}. */
    public static final int DAY = 24000;
    /** How long it stays when it is loaded, but far away from everybody. */
    private static final int PATIENCE = 6000;
    private static final double FAR = 192.0;
    private static final int LOOK_INTERVAL = 100;
    private static final String TAG = "Visit";
    private static final String LEFT_TAG = "Left";
    private static final String ALONE_TAG = "Alone";

    private final DinosaurEntity dinosaur;
    private boolean active;
    private boolean over;
    /** For how many ticks, and when it looked the last time. */
    private int alone;
    private long lastLook;

    Visit(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    public void start() {
        active = true;
    }

    /** It stays for good. */
    public void end() {
        active = false;
    }

    public boolean isActive() {
        return active;
    }

    /** Runs on the server. */
    void tick() {
        if (!active || !over && dinosaur.tickCount % LOOK_INTERVAL != 0) {
            return;
        }
        if (dinosaur.isTame() || dinosaur.hasCustomName()) {
            end();
            return;
        }
        // Its own time is slower while nobody sees it.
        long now = dinosaur.level().getGameTime();
        alone = lastLook == 0L || dinosaur.level().hasNearbyAlivePlayer(dinosaur.getX(), dinosaur.getY(), dinosaur.getZ(), FAR) ? 0 : alone + (int) (now - lastLook);
        lastLook = now;
        boolean busy = !dinosaur.isAlive() || dinosaur.isKnockedOut() || dinosaur.isPassenger() || dinosaur.isLeashed();
        if ((over || alone >= PATIENCE) && !busy) {
            dinosaur.discard();
        }
        over = false;
    }

    void save(CompoundTag tag) {
        if (active) {
            CompoundTag visit = new CompoundTag();
            visit.putLong(LEFT_TAG, dinosaur.level().getGameTime());
            visit.putInt(ALONE_TAG, alone);
            tag.put(TAG, visit);
        }
    }

    void load(CompoundTag tag) {
        active = tag.contains(TAG);
        if (active) {
            CompoundTag visit = tag.getCompound(TAG);
            over = dinosaur.level().getGameTime() - visit.getLong(LEFT_TAG) > DAY;
            alone = visit.getInt(ALONE_TAG);
        }
    }
}
