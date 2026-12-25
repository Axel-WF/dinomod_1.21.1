package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Spends the day hidden, if it finds a place for that nearby, and comes out at night. Not in caves, where it is always dark. How it hides is up to {@link net.axelwf.dinomod.entity.Hiding}. */
public final class BurrowGoal extends Goal {
    private static final int LOOK_INTERVAL = 40;
    private static final int TRIES = 24;
    private static final int DISTANCE = 28;
    /** How much higher or lower the place may be. */
    private static final int HEIGHT = 8;
    private static final double ARRIVAL_DISTANCE = 0.7;
    private static final int GIVE_UP_TICKS = 500;

    private final DinosaurEntity dinosaur;
    private final double speed;
    private @Nullable Vec3 place;
    private int nextLook;
    private int giveUpAt;

    public BurrowGoal(DinosaurEntity dinosaur, double speed) {
        this.dinosaur = dinosaur;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        // Like when it was saved.
        if (dinosaur.hiding().isHidden()) {
            return true;
        }
        if (dinosaur.tickCount < nextLook || !dinosaur.hiding().isPossible() || !isDay(dinosaur.blockPosition())) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        place = findPlace();
        return place != null;
    }

    private boolean isDay(BlockPos pos) {
        return dinosaur.level().isDay() && dinosaur.level().canSeeSky(pos);
    }

    private @Nullable Vec3 findPlace() {
        if (dinosaur.onGround() && dinosaur.hiding().fits(dinosaur.position())) {
            return dinosaur.position();
        }
        RandomSource random = dinosaur.getRandom();
        for (int i = 0; i < TRIES; i++) {
            int x = dinosaur.getBlockX() + Mth.nextInt(random, -DISTANCE, DISTANCE);
            int z = dinosaur.getBlockZ() + Mth.nextInt(random, -DISTANCE, DISTANCE);
            if (!dinosaur.level().hasChunk(x >> 4, z >> 4)) {
                continue;
            }
            BlockPos pos = new BlockPos(x, dinosaur.level().getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
            Vec3 middle = Vec3.atBottomCenterOf(pos);
            if (Math.abs(pos.getY() - dinosaur.getBlockY()) <= HEIGHT && isDay(pos) && dinosaur.hiding().fits(middle)) {
                return middle;
            }
        }
        return null;
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.hiding().isActive() ? isDay(dinosaur.blockPosition()) : place != null && dinosaur.tickCount < giveUpAt && dinosaur.hiding().isPossible();
    }

    @Override
    public void start() {
        giveUpAt = dinosaur.tickCount + GIVE_UP_TICKS;
        if (place != null) {
            dinosaur.getNavigation().moveTo(place.x, place.y, place.z, speed);
        }
    }

    @Override
    public void tick() {
        if (dinosaur.hiding().isActive() || place == null) {
            return;
        }
        if (place.subtract(dinosaur.position()).horizontalDistance() < ARRIVAL_DISTANCE || dinosaur.getNavigation().isDone()) {
            dinosaur.getNavigation().stop();
            // Close by is good enough, as long as the ground is right there as well.
            if (!dinosaur.isActing() && !dinosaur.hiding().start()) {
                place = null;
            }
        }
    }

    @Override
    public void stop() {
        place = null;
        dinosaur.getNavigation().stop();
        dinosaur.hiding().end();
    }
}
