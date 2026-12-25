package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Lies on its belly in the sun, by day, and if it lives at the water on the shore. One with a nest lies down next to that. Small ones come out of the water for it, and when one lies there, the others follow. For wild ones with the animation {@code sunbathe}. */
public final class BaskGoal extends Goal {
    /** How long it stays, in ticks. */
    private static final int SHORTEST = 1200;
    private static final int LONGER = 1800;
    /** Room between the middle of its nest and its body, in blocks, and how long it tries to get there. */
    private static final double ROOM = 7.0;
    private static final double ARRIVAL_DISTANCE = 3.0;
    private static final int WALK_TICKS = 300;
    /** How far they swim to the shore for it, and how far they go up on it, in blocks. */
    private static final double WAY = 24.0;
    private static final double INLAND = 2.5;
    private static final double ROOM_ASHORE = 1.0;
    private static final double BELOW_SURFACE = 0.4;
    private static final int SWIM_TICKS = 600;
    /** Those within this distance follow, each after this many ticks on average. */
    private static final double SIGHT = 16.0;
    private static final int FOLLOWING = 200;
    private static final int CHECK = 20;

    private final DinosaurEntity dinosaur;
    private final int rest;
    private final double shore;
    private final @Nullable Haunt haunt;
    private @Nullable Vec3 ashore;
    private int nextCheck;
    private int endAt;
    private int walkUntil;

    /**
     * @param rest how long it takes until it lies down, on average, in ticks
     * @param shore how close the water has to be, in blocks, or 0 if that does not matter
     * @param haunt its water, if it comes out of that to lie down, or null
     */
    public BaskGoal(DinosaurEntity dinosaur, int rest, double shore, @Nullable Haunt haunt) {
        this.dinosaur = dinosaur;
        this.rest = rest;
        this.shore = shore;
        this.haunt = haunt;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private boolean isSunny(Vec3 place) {
        return dinosaur.level().isDay() && !dinosaur.level().isRaining() && dinosaur.level().canSeeSky(BlockPos.containing(place));
    }

    private boolean isCalm() {
        return !dinosaur.isTame() && dinosaur.getTarget() == null && dinosaur.threat() == null;
    }

    private boolean isPossible() {
        return isCalm() && dinosaur.onGround() && !dinosaur.isInDeepWater() && isSunny(dinosaur.getEyePosition());
    }

    private boolean isComingAshore() {
        return ashore != null && dinosaur.tickCount < walkUntil && (dinosaur.isInWater() || !dinosaur.onGround() || distanceTo(ashore) > ROOM_ASHORE);
    }

    private double distanceTo(Vec3 place) {
        return place.subtract(dinosaur.position()).horizontalDistance();
    }

    /** Swims to the bank, and climbs up on it. */
    private void comeAshore(Vec3 place) {
        if (dinosaur.diving().isSwimming() && distanceTo(place) > INLAND + ROOM_ASHORE) {
            dinosaur.diving().swimTowards(place.subtract(0.0, BELOW_SURFACE, 0.0), dinosaur.diving().motion().speed());
        } else {
            dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, 1.0);
        }
    }

    /** A place on the shore that is near enough and in the sun, or null. */
    private @Nullable Vec3 findShore() {
        if (haunt == null || !dinosaur.diving().isSwimming() || !isCalm() || !dinosaur.level().isDay()) {
            return null;
        }
        if (haunt.water() == null || haunt.shore() == null) {
            return null;
        }
        Vec3 edge = haunt.shore().place();
        Vec3 place = edge.add(edge.subtract(haunt.water().place()).multiply(1.0, 0.0, 1.0).normalize().scale(INLAND));
        return edge.subtract(dinosaur.position()).horizontalDistance() < WAY && isSunny(edge) ? place : null;
    }

    private boolean isTime() {
        if (haunt != null && dinosaur.tickCount >= nextCheck) {
            nextCheck = dinosaur.tickCount + CHECK;
            if (dinosaur.getRandom().nextInt(FOLLOWING / CHECK) == 0 && dinosaur.pack().mates(SIGHT).stream().anyMatch(mate -> mate.action() == DinosaurAction.SUNBATHE)) {
                return true;
            }
        }
        return dinosaur.getRandom().nextInt(reducedTickDelay(rest)) == 0;
    }

    @Override
    public boolean canUse() {
        if (haunt != null && dinosaur.diving().isSwimming()) {
            haunt.lookAround();
        }
        if (!isTime()) {
            return false;
        }
        ashore = findShore();
        return ashore != null || isPossible() && (shore == 0.0 || Shore.isNear(dinosaur.level(), dinosaur.position(), shore));
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.tickCount < endAt && (isComingAshore() ? isCalm() : isPossible());
    }

    @Override
    public void start() {
        endAt = dinosaur.tickCount + SHORTEST + dinosaur.getRandom().nextInt(LONGER);
        walkUntil = 0;
        if (ashore != null) {
            walkUntil = dinosaur.tickCount + SWIM_TICKS;
            return;
        }
        if (dinosaur.hasRestriction()) {
            Vec3 nest = Vec3.atBottomCenterOf(dinosaur.getRestrictCenter());
            Vec3 away = dinosaur.position().subtract(nest).multiply(1.0, 0.0, 1.0);
            Vec3 place = nest.add((away.lengthSqr() < 1.0 ? dinosaur.forward() : away.normalize()).scale(ROOM));
            if (place.subtract(dinosaur.position()).horizontalDistance() > ARRIVAL_DISTANCE && dinosaur.getNavigation().moveTo(place.x, place.y, place.z, 1.0)) {
                walkUntil = dinosaur.tickCount + WALK_TICKS;
            }
        }
    }

    @Override
    public void stop() {
        dinosaur.stopIdling();
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return haunt != null;
    }

    @Override
    public void tick() {
        if (isComingAshore()) {
            comeAshore(ashore);
            return;
        }
        if (dinosaur.tickCount < walkUntil && !dinosaur.getNavigation().isDone()) {
            return;
        }
        // Only a hiss gets it up for a moment.
        dinosaur.getNavigation().stop();
        if (!dinosaur.isActing()) {
            dinosaur.perform(DinosaurAction.SUNBATHE);
        }
    }
}
