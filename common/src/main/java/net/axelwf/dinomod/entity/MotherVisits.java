package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.entity.ai.FreeSteering;
import net.axelwf.dinomod.spawning.SpawnPlaces;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * For a wild young one of the sea that lives alone: every few meals from a hand its mother comes back to look after it. First somebody hears her from
 * where she will come from, then she is there, a real animal that nobody saw appearing. What she does then is up to
 * {@link net.axelwf.dinomod.entity.ai.SearchYoungGoal}. On the server only, and nothing of it is saved.
 */
final class MotherVisits {
    /** She comes after so many meals at least, and at most so many more. */
    private static final int MEALS = 3;
    private static final int MORE_MEALS = 2;
    /** How far away she appears, in blocks, and how close to it the water has to be deep enough for her. */
    private static final double NEAREST = 44.0;
    private static final double FURTHEST = 80.0;
    private static final double CLOSE = 14.0;
    /** Ticks between the meal and her first call, and from that one until she is there. */
    private static final int DELAY = 40;
    private static final int COMING = 140;
    private static final int CALL_INTERVAL = 60;
    /** How often she looks for a place without anybody watching. Without one she does not come this time. */
    private static final int TRIES = 200;

    private final DinosaurEntity young;
    private int mealsLeft;
    /** Null while she is away. */
    private @Nullable DinosaurEntity mother;
    /** Whether she is already in the world. */
    private boolean arrived;
    private int triesLeft;
    private int appearsAt;
    private int startsAt;

    MotherVisits(DinosaurEntity young) {
        this.young = young;
        rest();
    }

    private void rest() {
        mealsLeft = MEALS + young.getRandom().nextInt(MORE_MEALS);
        mother = null;
        arrived = false;
        triesLeft = 0;
    }

    /** Whether it has already heard her. */
    boolean isExpected() {
        return mother != null;
    }

    /** It has eaten from a hand. */
    void fed() {
        if (mother == null && triesLeft == 0 && --mealsLeft <= 0) {
            triesLeft = TRIES;
            startsAt = young.tickCount + DELAY;
        }
    }

    void tick() {
        if (!(young.level() instanceof ServerLevel level)) {
            return;
        }
        if (arrived) {
            if (mother != null && !mother.isRemoved() && !level.isPositionEntityTicking(mother.blockPosition())) {
                // She has reached the edge of the world that is running, and would stand still there for everybody to see.
                mother.discard();
            }
            if (mother == null || mother.isRemoved() || !mother.isAlive()) {
                rest();
            }
        } else if (mother != null) {
            come(level, mother);
        } else if (triesLeft > 0 && young.tickCount >= startsAt) {
            look(level);
        }
    }

    /** One try in every tick. */
    private void look(ServerLevel level) {
        if (!(young.getType().create(level) instanceof DinosaurEntity next)) {
            rest();
            return;
        }
        next.setFemale(true);
        // Where nothing moves she would never arrive, and her young one would listen for her all the time.
        if (SpawnPlaces.settleOnTheWay(level, next, young.position(), NEAREST, FURTHEST, CLOSE) && level.isPositionEntityTicking(next.blockPosition())) {
            mother = next;
            appearsAt = young.tickCount + COMING;
            triesLeft = 0;
        } else if (--triesLeft == 0) {
            rest();
        }
    }

    private void come(ServerLevel level, DinosaurEntity next) {
        int left = appearsAt - young.tickCount;
        if (left > 0) {
            if (left % CALL_INTERVAL == COMING % CALL_INTERVAL) {
                next.call(level);
            }
            return;
        }
        float yaw = FreeSteering.yawOf(young.position().subtract(next.position()));
        next.setYRot(yaw);
        if (!SpawnPlaces.isAllHidden(level, next, SpawnPlaces.HIDDEN_NEAREST)) {
            // Somebody looks there now, so she takes another way.
            mother = null;
            triesLeft = TRIES;
            return;
        }
        Vec3 place = next.position();
        next.finalizeSpawn(level, level.getCurrentDifficultyAt(next.blockPosition()), MobSpawnType.EVENT, null);
        next.setFemale(true);
        next.palette().turned(young.colors(), true).forEach(next::setColor);
        next.moveTo(place.x, place.y, place.z, yaw, 0.0F);
        next.yBodyRot = yaw;
        next.setYHeadRot(yaw);
        // Nothing of her is saved, and as soon as nobody is close she is gone.
        next.visit().start(true);
        next.handFeeding().lookAfter(young);
        level.addFreshEntity(next);
        arrived = true;
    }
}
