package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Gets back to the nearest shore after falling or being pushed into deep water. Comes before any hunting. One that follows its owner gets out where they do. */
public final class LeaveWaterGoal extends Goal {
    private static final int SEARCH_DISTANCE = 32;
    private static final int SEARCH_STEP = 2;
    private static final int DIRECTIONS = 16;
    private static final int SEARCH_INTERVAL = 20;
    /** How far past the edge of the water to go, so the whole body gets out. */
    private static final double INLAND = 3.0;

    private final DinosaurEntity dinosaur;
    private final Company company;
    private final double speed;
    private @Nullable Vec3 shore;
    private int nextSearch;

    public LeaveWaterGoal(DinosaurEntity dinosaur, double speed) {
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return dinosaur.isInDeepWater() && !company.isLed();
    }

    /** Keeps going until it stands on the shore, not just until its feet touch the bottom. */
    @Override
    public boolean canContinueToUse() {
        return !company.isLed() && (dinosaur.isInWater() || shore != null && shore.subtract(dinosaur.position()).horizontalDistance() > 1.0);
    }

    @Override
    public void start() {
        shore = null;
        nextSearch = 0;
        dinosaur.getNavigation().stop();
    }

    @Override
    public void stop() {
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (dinosaur.isInDeepWater() && dinosaur.tickCount >= nextSearch) {
            nextSearch = dinosaur.tickCount + SEARCH_INTERVAL;
            shore = findShore();
        }
        if (shore != null) {
            dinosaur.getMoveControl().setWantedPosition(shore.x, shore.y, shore.z, speed);
        }
    }

    /** Looks around in growing circles for dry ground it can swim to in a straight line. */
    private @Nullable Vec3 findShore() {
        DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
        for (int distance = SEARCH_STEP; distance <= SEARCH_DISTANCE; distance += SEARCH_STEP) {
            for (int i = 0; i < DIRECTIONS; i++) {
                Vec3 direction = dinosaur.forward().yRot((float) (Math.TAU * i / DIRECTIONS));
                Vec3 place = dinosaur.position().add(direction.scale(distance + INLAND));
                if (!isWater(dinosaur.position().add(direction.scale(distance))) && !isWater(place) && navigation.canWalkStraightTo(place)) {
                    return place;
                }
            }
        }
        return null;
    }

    private boolean isWater(Vec3 place) {
        Level level = dinosaur.level();
        double surface = dinosaur.getY() + dinosaur.getFluidHeight(FluidTags.WATER);
        return level.getFluidState(BlockPos.containing(place.x, surface - 0.5, place.z)).is(FluidTags.WATER);
    }
}
