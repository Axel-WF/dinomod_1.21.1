package net.axelwf.dinomod.entity;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.animal.Animal;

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

    private final Animal animal;
    private boolean active;
    private boolean over;
    private int alone;

    public Visit(Animal animal) {
        this.animal = animal;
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
    public void tick() {
        if (!active || !over && animal.tickCount % LOOK_INTERVAL != 0) {
            return;
        }
        if (animal instanceof TamableAnimal pet && pet.isTame() || animal.hasCustomName()) {
            end();
            return;
        }
        alone = animal.level().hasNearbyAlivePlayer(animal.getX(), animal.getY(), animal.getZ(), FAR) ? 0 : alone + LOOK_INTERVAL;
        boolean busy = !animal.isAlive() || animal instanceof DinosaurEntity dinosaur && dinosaur.isKnockedOut() || animal.isPassenger() || animal.isLeashed();
        if ((over || alone >= PATIENCE) && !busy) {
            animal.discard();
        }
        over = false;
    }

    public void save(CompoundTag tag) {
        if (active) {
            CompoundTag visit = new CompoundTag();
            visit.putLong(LEFT_TAG, animal.level().getGameTime());
            visit.putInt(ALONE_TAG, alone);
            tag.put(TAG, visit);
        }
    }

    public void load(CompoundTag tag) {
        active = tag.contains(TAG);
        if (active) {
            CompoundTag visit = tag.getCompound(TAG);
            over = animal.level().getGameTime() - visit.getLong(LEFT_TAG) > DAY;
            alone = visit.getInt(ALONE_TAG);
        }
    }
}
