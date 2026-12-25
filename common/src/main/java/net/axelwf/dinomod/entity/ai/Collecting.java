package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.function.Predicate;
import java.util.function.UnaryOperator;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Picking up things that lie around, one trip for each and whatever lies next to it. Two of them never run for the same one. Where they look,
 * and where it all goes, is up to whoever uses this: {@link CollectChore} at a work antenna, and {@link CollectGoal} around its owner.
 */
final class Collecting {
    /** What a player threw away is left alone for this long, in case that was a mistake or meant for somebody. */
    private static final int THROWN_TICKS = 200;
    /** How much higher or lower things may lie, in blocks. */
    private static final double CLIMB = 6.0;
    /** How far around its mouth it takes everything at once, and how much higher or lower that may be, in blocks. */
    private static final double GRASP = 1.0;
    private static final double GRASP_HEIGHT = 1.2;
    private static final int PATH_INTERVAL = 15;
    /** After looking for a way this many times without getting there it gives up, and leaves that thing alone for a while. */
    private static final int TRIES = 6;
    private static final int OUT_OF_REACH_TICKS = 2 * 60 * 20;
    private static final float MAX_ANGLE = 15.0F;
    /** Who runs for what. */
    private static final Map<ItemEntity, DinosaurEntity> CLAIMS = new WeakHashMap<>();

    private final DinosaurEntity dinosaur;
    private final Mouth mouth;
    private final double speed;
    private final Predicate<ItemStack> fits;
    private final UnaryOperator<ItemStack> store;
    /** Until when it leaves those alone that it could not get to. */
    private final Map<ItemEntity, Integer> outOfReach = new WeakHashMap<>();
    private @Nullable ItemEntity item;
    private boolean done;
    private int tries;
    private int nextPath;

    /**
     * @param speed multiple of its movement speed
     * @param fits whether there is room for at least one of these
     * @param store puts them away, and returns what does not fit
     */
    Collecting(DinosaurEntity dinosaur, double reach, double speed, Predicate<ItemStack> fits, UnaryOperator<ItemStack> store) {
        this.dinosaur = dinosaur;
        this.mouth = new Mouth(dinosaur, reach);
        this.speed = speed;
        this.fits = fits;
        this.store = store;
    }

    /** Looks for the closest thing around a place, and claims it. */
    boolean find(Vec3 center, double range) {
        release();
        done = false;
        AABB area = AABB.ofSize(center, range * 2.0, CLIMB * 2.0, range * 2.0);
        item = dinosaur.level().getEntitiesOfClass(ItemEntity.class, area, this::isWanted).stream()
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
        if (item != null) {
            CLAIMS.put(item, dinosaur);
        }
        return item != null;
    }

    private boolean isWanted(ItemEntity item) {
        DinosaurEntity other = CLAIMS.get(item);
        return item.isAlive() && !item.hasPickUpDelay() && !item.isUnderWater() && (other == null || other == dinosaur || other.isRemoved())
            && !(item.getOwner() instanceof Player && item.getAge() < THROWN_TICKS)
            && dinosaur.tickCount >= outOfReach.getOrDefault(item, 0) && fits.test(item.getItem());
    }

    void start() {
        tries = 0;
        nextPath = 0;
    }

    /** Whether there is still something to do about what it found. */
    boolean isActive() {
        return item != null && (dinosaur.isPickingUp() || !done && isWanted(item));
    }

    /** Runs every tick while it is active. */
    void tick() {
        if (dinosaur.isPickingUp()) {
            if (!done && dinosaur.isMouthDown()) {
                done = true;
                pickUp();
            }
            return;
        }
        Vec3 place = item.position();
        dinosaur.getLookControl().setLookAt(place.x, place.y, place.z, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        Vec3 way = place.subtract(dinosaur.position());
        if (way.horizontalDistance() > mouth.reach() + GRASP / 2.0 || Math.abs(way.y) > GRASP_HEIGHT) {
            walk(place);
            return;
        }
        dinosaur.getNavigation().stop();
        // What lies right under it is close enough to its mouth.
        if (way.horizontalDistance() < GRASP / 2.0 || dinosaur.turnTowards(place) <= MAX_ANGLE) {
            dinosaur.pickUp();
        }
    }

    private void walk(Vec3 place) {
        if (((DinosaurNavigation) dinosaur.getNavigation()).closeIn(place, speed) || dinosaur.tickCount < nextPath) {
            return;
        }
        nextPath = dinosaur.tickCount + PATH_INTERVAL;
        if (dinosaur.getNavigation().isDone() && ++tries > TRIES) {
            outOfReach.put(item, dinosaur.tickCount + OUT_OF_REACH_TICKS);
            return;
        }
        dinosaur.getNavigation().moveTo(place.x, place.y, place.z, speed);
    }

    /** Everything around its mouth, but nothing that somebody else is about to get. */
    private void pickUp() {
        AABB area = AABB.ofSize(mouth.ahead(), GRASP * 2.0, GRASP_HEIGHT * 2.0, GRASP * 2.0).minmax(item.getBoundingBox());
        for (ItemEntity found : dinosaur.level().getEntitiesOfClass(ItemEntity.class, area, this::isWanted)) {
            ItemStack before = found.getItem();
            ItemStack left = store.apply(before.copy());
            dinosaur.take(found, before.getCount() - left.getCount());
            found.setItem(left);
            if (left.isEmpty()) {
                found.discard();
            }
        }
        dinosaur.level().playSound(null, dinosaur, SoundEvents.ITEM_PICKUP, SoundSource.NEUTRAL, 0.2F, 1.6F);
    }

    /** Lets go of what it was after. Returns whether it got it. */
    boolean stop() {
        release();
        dinosaur.getNavigation().stop();
        return done;
    }

    private void release() {
        if (item != null) {
            CLAIMS.remove(item, dinosaur);
            item = null;
        }
    }
}
