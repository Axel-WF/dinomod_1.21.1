package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;

/** What a wild one does all day: takes off, flies rounds over its nest, the nearest shore or the highest place around, and comes down to rest. */
public final class SoarGoal extends FlyGoal {
    /** On average, in ticks. */
    private static final int REST_TICKS = 1200;
    private static final int MIN_FLIGHT = 500;
    private static final int MORE_FLIGHT = 900;
    private static final double SEARCH_DISTANCE = 48.0;
    private static final int DIRECTIONS = 8;
    private static final double MIN_RADIUS = 14.0;
    private static final double MORE_RADIUS = 12.0;
    private static final double MIN_HEIGHT = 11.0;
    private static final double MORE_HEIGHT = 9.0;
    /** How much wider and higher the rounds above a peak are. */
    private static final double PEAK_SCALE = 1.8;
    private static final double LANDING_RADIUS = 20.0;
    private static final double GUARD_RADIUS = 10.0;

    private final boolean likesPeaks;

    private Vec3 center = Vec3.ZERO;
    private double radius;
    private double height;
    private boolean clockwise;
    private int landAt;

    /** @param likesPeaks whether it prefers mountains to the water */
    public SoarGoal(DinosaurEntity dinosaur, boolean likesPeaks) {
        super(dinosaur);
        this.likesPeaks = likesPeaks;
    }

    /** Also takes over when it is already in the air for another reason, so that it looks for a good place to land. */
    @Override
    public boolean canUse() {
        return !dinosaur.isTame() && (dinosaur.isAirborne()
            || (dinosaur.nesting().isLost() || dinosaur.getRandom().nextInt(reducedTickDelay(REST_TICKS)) == 0) && dinosaur.flying().canTakeOff());
    }

    @Override
    public boolean canContinueToUse() {
        return !dinosaur.isTame() && !isDone();
    }

    @Override
    public void start() {
        super.start();
        double scale = likesPeaks ? PEAK_SCALE : 1.0;
        BlockPos nest = dinosaur.nesting().home();
        center = nest != null ? Vec3.atBottomCenterOf(nest) : likesPeaks ? findPeak() : findShore();
        radius = (MIN_RADIUS + dinosaur.getRandom().nextDouble() * MORE_RADIUS) * scale;
        height = (MIN_HEIGHT + dinosaur.getRandom().nextDouble() * MORE_HEIGHT) * scale;
        clockwise = dinosaur.getRandom().nextBoolean();
        landAt = dinosaur.tickCount + MIN_FLIGHT + dinosaur.getRandom().nextInt(MORE_FLIGHT);
    }

    @Override
    protected void fly() {
        if (dinosaur.tickCount < landAt) {
            circle(center, radius, height, clockwise, normalSpeed());
        } else {
            land(center, dinosaur.nesting().isGuard() ? GUARD_RADIUS : LANDING_RADIUS);
        }
    }

    /** The nearest place where land meets water, or right here if there is none. */
    private Vec3 findShore() {
        Vec3 here = dinosaur.position();
        boolean wet = isWater(here);
        float start = dinosaur.getRandom().nextFloat() * 360.0F;
        for (double distance = 8.0; distance <= SEARCH_DISTANCE; distance += 8.0) {
            for (int i = 0; i < DIRECTIONS; i++) {
                Vec3 place = here.add(Vec3.directionFromRotation(0.0F, start + i * 360.0F / DIRECTIONS).scale(distance));
                if (isWater(place) != wet) {
                    return place;
                }
            }
        }
        return here;
    }

    /** The highest ground around here. */
    private Vec3 findPeak() {
        Vec3 best = dinosaur.position();
        double highest = groundAt(best);
        for (double distance = 16.0; distance <= SEARCH_DISTANCE; distance += 16.0) {
            for (int i = 0; i < DIRECTIONS; i++) {
                Vec3 place = dinosaur.position().add(Vec3.directionFromRotation(0.0F, i * 360.0F / DIRECTIONS).scale(distance));
                if (groundAt(place) > highest) {
                    highest = groundAt(place);
                    best = place;
                }
            }
        }
        return best;
    }

    private boolean isWater(Vec3 place) {
        BlockPos pos = BlockPos.containing(place.x, groundAt(place) - 1.0, place.z);
        return dinosaur.level().getFluidState(pos).is(FluidTags.WATER);
    }
}
