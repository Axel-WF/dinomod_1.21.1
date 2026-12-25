package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * What a wild one does between hunts when there is water nearby: wades in, swims and dives, lies in wait with only its back
 * and eyes above the surface, and comes out again after a while.
 */
public final class HauntWaterGoal extends Goal {
    /** How long it stays on land, on average, in ticks. */
    private static final int REST_TICKS = 1000;
    private static final int MIN_VISIT = 1200;
    private static final int MORE_VISIT = 2400;
    private static final int MIN_WAIT = 200;
    private static final int MORE_WAIT = 500;
    /** Gives up getting somewhere after this. */
    private static final int PATIENCE = 400;
    private static final int PATH_INTERVAL = 40;
    private static final double SPEED = 1.2;
    /** Share of its normal speed under water when nothing hurries it. */
    private static final float CALM = 0.7F;
    private static final double ARRIVAL_DISTANCE = 4.0;
    private static final double RANGE = 20.0;
    private static final int TRIES = 6;
    /** How far the middle of its body stays off the bottom and the surface, in blocks. */
    private static final double OFF_BOTTOM = 3.0;
    private static final double OFF_SURFACE = 4.0;
    /** How far past the edge of the water it goes, so its whole body gets out. */
    private static final double INLAND = 8.0;

    private final DinosaurEntity dinosaur;
    private final Haunt haunt;
    private Activity activity = Activity.ENTER;
    private Vec3 place = Vec3.ZERO;
    private int leaveAt;
    private int until;
    private int nextPath;

    public HauntWaterGoal(DinosaurEntity dinosaur, Haunt haunt) {
        this.dinosaur = dinosaur;
        this.haunt = haunt;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.isTame()) {
            return false;
        }
        haunt.lookAround();
        return haunt.water() != null && haunt.shore() != null
            && (dinosaur.diving().isSwimming() || dinosaur.getRandom().nextInt(reducedTickDelay(REST_TICKS)) == 0);
    }

    @Override
    public boolean canContinueToUse() {
        return !dinosaur.isTame() && activity != Activity.DONE;
    }

    @Override
    public void start() {
        leaveAt = dinosaur.tickCount + MIN_VISIT + dinosaur.getRandom().nextInt(MORE_VISIT);
        begin(Activity.ENTER, haunt.water().place(), PATIENCE * 2);
    }

    @Override
    public void stop() {
        dinosaur.hiding().stopResting();
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    private void begin(Activity next, Vec3 where, int ticks) {
        activity = next;
        place = where;
        until = dinosaur.tickCount + ticks;
        nextPath = 0;
        dinosaur.hiding().stopResting();
        dinosaur.getNavigation().stop();
    }

    @Override
    public void tick() {
        if (dinosaur.tickCount >= leaveAt && activity != Activity.LEAVE) {
            Vec3 shore = haunt.shore().place();
            Vec3 inland = shore.subtract(haunt.water().place()).multiply(1.0, 0.0, 1.0).normalize().scale(INLAND);
            begin(Activity.LEAVE, shore.add(inland), PATIENCE * 2);
        }
        boolean late = dinosaur.tickCount >= until;
        switch (activity) {
            case ENTER -> {
                if (dinosaur.diving().isSwimming()) {
                    pickNext();
                } else if (late || isThere(place.subtract(dinosaur.position()).horizontalDistance())) {
                    // Not deep enough to swim, but good enough to stand in and wait for something to come by.
                    activity = dinosaur.isInDeepWater() ? Activity.WAIT : Activity.DONE;
                    until = leaveAt;
                    dinosaur.getNavigation().stop();
                } else {
                    walk();
                }
            }
            case DIVE -> {
                if (late || !dinosaur.diving().isSwimming() || isThere(place.distanceTo(dinosaur.diving().center()))) {
                    pickNext();
                } else {
                    dinosaur.diving().swimTowards(place, dinosaur.diving().motion().speed() * CALM);
                }
            }
            case SWIM -> {
                if (late || isThere(place.subtract(dinosaur.position()).horizontalDistance())) {
                    pickNext();
                } else {
                    dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, SPEED);
                }
            }
            case WAIT -> {
                if (late) {
                    pickNext();
                } else {
                    dinosaur.hiding().rest();
                }
            }
            case LEAVE -> {
                if (late || !dinosaur.isInWater() && isThere(place.subtract(dinosaur.position()).horizontalDistance())) {
                    activity = Activity.DONE;
                } else {
                    walk();
                }
            }
            case DONE -> { }
        }
    }

    private static boolean isThere(double distance) {
        return distance < ARRIVAL_DISTANCE;
    }

    private void walk() {
        if (dinosaur.getNavigation().isDone() && dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            dinosaur.getNavigation().moveTo(place.x, place.y, place.z, SPEED);
        }
    }

    private void pickNext() {
        float mood = dinosaur.getRandom().nextFloat();
        if (mood < 0.3F || !dinosaur.diving().isSwimming()) {
            begin(Activity.WAIT, dinosaur.position(), MIN_WAIT + dinosaur.getRandom().nextInt(MORE_WAIT));
            return;
        }
        for (int i = 0; i < TRIES; i++) {
            double angle = dinosaur.getRandom().nextDouble() * Math.TAU;
            double distance = RANGE * Math.sqrt(dinosaur.getRandom().nextDouble());
            Haunt.Spot spot = haunt.spotAt(haunt.water().place().x + Math.cos(angle) * distance, haunt.water().place().z + Math.sin(angle) * distance);
            if (spot != null && haunt.isDeep(spot)) {
                double lowest = spot.place().y - spot.depth() + OFF_BOTTOM;
                double highest = Math.max(spot.place().y - OFF_SURFACE, lowest);
                boolean dives = mood > 0.5F;
                begin(dives ? Activity.DIVE : Activity.SWIM,
                    dives ? new Vec3(spot.place().x, lowest + dinosaur.getRandom().nextDouble() * (highest - lowest), spot.place().z) : spot.place(), PATIENCE);
                return;
            }
        }
        begin(Activity.WAIT, dinosaur.position(), MIN_WAIT);
    }

    private enum Activity {
        ENTER,
        DIVE,
        SWIM,
        WAIT,
        LEAVE,
        DONE
    }
}
