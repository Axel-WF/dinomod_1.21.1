package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.spawning.SpawnPlaces;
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
    private static final int SHORT_LOOK_INTERVAL = 20;
    /** A fleeting one leaves after this time already, as soon as nobody is that close. Under rock nobody sees it from much closer, in blocks. */
    private static final int SHORT_PATIENCE = 200;
    private static final double OUT_OF_SIGHT = 80.0;
    private static final double LOST = 40.0;
    private static final String TAG = "Visit";
    private static final String INTERRUPTED_TAG = "VisitInterrupted";
    private static final String FLEETING_TAG = "Fleeting";
    private static final String LEFT_TAG = "Left";
    private static final String ALONE_TAG = "Alone";

    private final DinosaurEntity dinosaur;
    private boolean active;
    /** Whether it only stays for as long as it trusts somebody. */
    private boolean interrupted;
    private boolean fleeting;
    private boolean over;
    /** For how many ticks, and when it looked the last time. */
    private int alone;
    private long lastLook;

    Visit(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    public void start() {
        start(false);
    }

    /** @param fleeting whether nothing of it is saved, unless it is in a tank. There are so many small ones in the sea that others take their place when the land is loaded again */
    public void start(boolean fleeting) {
        active = true;
        this.fleeting = fleeting;
        alone = 0;
        lastLook = 0L;
        over = false;
    }

    boolean isFleeting() {
        return active && fleeting && !dinosaur.residing().isInTank();
    }

    /** It stays for good. */
    public void end() {
        active = false;
        interrupted = false;
    }

    /** It stays for now, because it got to know somebody. */
    void interrupt() {
        interrupted |= active;
        active = false;
    }

    /** It has forgotten him. */
    void resume() {
        if (interrupted) {
            interrupted = false;
            alone = 0;
            lastLook = 0L;
            active = true;
        }
    }

    public boolean isActive() {
        return active;
    }

    /** Runs on the server. */
    void tick() {
        if (!active || !over && dinosaur.tickCount % (fleeting ? SHORT_LOOK_INTERVAL : LOOK_INTERVAL) != 0) {
            return;
        }
        if (dinosaur.isTame() || dinosaur.hasCustomName()) {
            end();
            return;
        }
        if (dinosaur.residing().isInTank()) {
            alone = 0;
            lastLook = 0L;
            over = false;
            return;
        }
        // Its own time is slower while nobody sees it.
        long now = dinosaur.level().getGameTime();
        double near = !fleeting ? FAR : SpawnPlaces.isUnderRock(dinosaur.level(), dinosaur.blockPosition()) ? LOST : OUT_OF_SIGHT;
        alone = lastLook == 0L || dinosaur.level().hasNearbyAlivePlayer(dinosaur.getX(), dinosaur.getY(), dinosaur.getZ(), near) ? 0 : alone + (int) (now - lastLook);
        lastLook = now;
        boolean busy = !dinosaur.isAlive() || dinosaur.isKnockedOut() || dinosaur.isPassenger() || dinosaur.isLeashed();
        if ((over || alone >= (fleeting ? SHORT_PATIENCE : PATIENCE)) && !busy) {
            dinosaur.discard();
        }
        over = false;
    }

    void save(CompoundTag tag) {
        if (interrupted) {
            tag.putBoolean(INTERRUPTED_TAG, true);
        }
        if (active) {
            CompoundTag visit = new CompoundTag();
            visit.putLong(LEFT_TAG, dinosaur.level().getGameTime());
            visit.putInt(ALONE_TAG, alone);
            visit.putBoolean(FLEETING_TAG, fleeting);
            tag.put(TAG, visit);
        }
    }

    void load(CompoundTag tag) {
        interrupted = tag.getBoolean(INTERRUPTED_TAG);
        active = tag.contains(TAG);
        if (active) {
            CompoundTag visit = tag.getCompound(TAG);
            over = dinosaur.level().getGameTime() - visit.getLong(LEFT_TAG) > DAY;
            alone = visit.getInt(ALONE_TAG);
            fleeting = visit.getBoolean(FLEETING_TAG);
        }
    }
}
