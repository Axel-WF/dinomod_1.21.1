package net.axelwf.dinomod.entity.ai;

import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Leads a dinosaur without a rider to a place, around whatever stands in between, when no ground holds it. */
public final class WayFinder {
    private static final float TICKS_PER_SECOND = 20.0F;
    private static final float MAX_PITCH = 85.0F;
    private static final int LOOK_INTERVAL = 4;
    /** How far ahead it looks for obstacles: a fixed distance in blocks, plus what it covers in this many ticks. */
    private static final double LOOK_DISTANCE = 6.0;
    private static final double LOOK_TICKS = 16.0;
    private static final double SLOW_DOWN_DISTANCE = 12.0;
    /** Blocks from one look to the next along a way. Closer together, a small one only finds the same again. */
    private static final double LEAST_STEP = 0.75;
    /** Degrees to the side and up of ways around an obstacle, the best ones first. */
    private static final List<float[]> DETOURS = List.of(new float[] {0.0F, 0.0F}, new float[] {0.0F, -30.0F}, new float[] {45.0F, -10.0F}, new float[] {-45.0F, -10.0F},
        new float[] {0.0F, -65.0F}, new float[] {90.0F, -20.0F}, new float[] {-90.0F, -20.0F}, new float[] {150.0F, -30.0F});

    /** The same for those that cannot leave the water, where up is no way out for long. */
    private static final List<float[]> DETOURS_IN_WATER = List.of(new float[] {0.0F, 0.0F}, new float[] {45.0F, 0.0F}, new float[] {-45.0F, 0.0F}, new float[] {0.0F, -30.0F},
        new float[] {90.0F, 0.0F}, new float[] {-90.0F, 0.0F}, new float[] {135.0F, 0.0F}, new float[] {-135.0F, 0.0F}, new float[] {0.0F, -65.0F}, new float[] {180.0F, 0.0F});

    private final DinosaurEntity dinosaur;
    private final FreeSteering steering;
    private final List<float[]> detours;
    private final boolean onlyWater;
    /** Blocks at scale 1 that it looks further ahead, because its body reaches that far. */
    private final float reach;
    private float[] detour;
    private int nextLook;

    public WayFinder(DinosaurEntity dinosaur, FreeSteering steering) {
        this(dinosaur, steering, DETOURS, false, 0.0F);
    }

    private WayFinder(DinosaurEntity dinosaur, FreeSteering steering, List<float[]> detours, boolean onlyWater, float reach) {
        this.dinosaur = dinosaur;
        this.steering = steering;
        this.detours = detours;
        this.onlyWater = onlyWater;
        this.reach = reach;
        this.detour = detours.getFirst();
    }

    /** For those that have to stay in the water. */
    public static WayFinder inWater(DinosaurEntity dinosaur, FreeSteering steering, float reach) {
        return new WayFinder(dinosaur, steering, DETOURS_IN_WATER, true, reach);
    }

    /**
     * @param way from here to where it wants to be
     * @param speed blocks per second, less when it is almost there
     * @param maxPitch steepest way up or down it takes by choice, in degrees
     */
    public Course course(Vec3 way, float speed, float maxPitch) {
        return courseThrough(way, speed * Math.min((float) (way.length() / SLOW_DOWN_DISTANCE) + 0.2F, 1.0F), maxPitch);
    }

    /** The same without slowing down. */
    public Course courseThrough(Vec3 way, float speed, float maxPitch) {
        float yaw = FreeSteering.yawOf(way);
        float pitch = Mth.clamp(FreeSteering.pitchOf(way), -maxPitch, maxPitch);
        look(yaw, pitch, way.length());
        return new Course(yaw + detour[0], detour[1] == 0.0F ? pitch : Math.min(pitch, 0.0F) + detour[1], speed, false);
    }

    /** Whether it can go straight there. */
    public boolean isOpen(Vec3 way, float maxPitch) {
        look(FreeSteering.yawOf(way), Mth.clamp(FreeSteering.pitchOf(way), -maxPitch, maxPitch), way.length());
        return detour == detours.getFirst();
    }

    private void look(float yaw, float pitch, double distance) {
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            detour = findDetour(yaw, pitch, distance);
        }
    }

    /** The first way that nothing stands in. In the water, where it is slow to turn, it sticks to a detour until it can go straight. */
    private float[] findDetour(float yaw, float pitch, double distance) {
        double look = Math.min(LOOK_DISTANCE + reach * dinosaur.getScale() + steering.speed() / TICKS_PER_SECOND * LOOK_TICKS, distance);
        if (onlyWater && !isClear(detours.getFirst(), yaw, pitch, look) && isClear(detour, yaw, pitch, look)) {
            return detour;
        }
        for (float[] turn : detours) {
            if (isClear(turn, yaw, pitch, look)) {
                return turn;
            }
        }
        return detours.getLast();
    }

    private boolean isClear(float[] turn, float yaw, float pitch, double look) {
        AABB body = dinosaur.getBoundingBox();
        Vec3 way = Vec3.directionFromRotation(Math.max((turn[1] == 0.0F ? pitch : Math.min(pitch, 0.0F)) + turn[1], -MAX_PITCH), yaw + turn[0]);
        double each = Math.max(body.getXsize(), LEAST_STEP);
        for (double step = each; step <= look; step += each) {
            AABB there = body.move(way.scale(step));
            if (!dinosaur.level().noBlockCollision(dinosaur, there) || onlyWater && !isWater(there.getCenter())) {
                return false;
            }
        }
        return true;
    }

    private boolean isWater(Vec3 place) {
        return dinosaur.level().getFluidState(BlockPos.containing(place)).is(FluidTags.WATER);
    }
}
