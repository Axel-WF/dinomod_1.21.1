package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.FreeMotion;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Never stops: one long way after another through its waters, mostly deep down, at times with its fin out, and now and then with a leap. */
public final class CruiseGoal extends Goal {
    /** Share of its normal speed when nothing hurries it. */
    private static final float CALM = 0.65F;
    private static final double MIN_DISTANCE = 16.0;
    private static final double MAX_DISTANCE = 48.0;
    private static final double ARRIVAL_DISTANCE = 8.0;
    /** Gives up getting somewhere after this. */
    private static final int PATIENCE = 300;
    /** Tries straight ahead first, then further and further to the sides. */
    private static final int TRIES = 12;
    private static final float SPREAD = 45.0F;
    private static final float MORE_SPREAD = 12.0F;
    /** How far up and down it looks for the surface and the bottom, in blocks. */
    private static final int LOOK_HEIGHT = 40;
    /** Water it needs under and over the middle of its body, in blocks. */
    private static final double OFF_BOTTOM = 5.0;
    private static final double OFF_SURFACE = 5.0;
    /** How often it goes to the surface, and how often it leaps out of it. */
    private static final float SURFACE_CHANCE = 0.3F;
    private static final float LEAP_CHANCE = 0.08F;
    /** Water it needs above it to get fast enough, how steeply it goes up, and for how long at most. */
    private static final double RUN_UP = 14.0;
    private static final float LEAP_PITCH = -55.0F;
    private static final int LEAP_TICKS = 80;

    private final DinosaurEntity dinosaur;
    private @Nullable Vec3 place;
    private int until;
    private int leapUntil;

    public CruiseGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return !dinosaur.isTame() && dinosaur.isDiving();
    }

    @Override
    public void start() {
        place = null;
        leapUntil = 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        FreeMotion motion = dinosaur.diving().motion();
        if (dinosaur.tickCount < leapUntil && dinosaur.isInWater()) {
            dinosaur.diving().swim(new Course(dinosaur.getYRot(), LEAP_PITCH, motion.sprintSpeed(), false), 0.0);
            return;
        }
        leapUntil = 0;
        if (place == null || dinosaur.tickCount >= until || place.distanceTo(dinosaur.diving().center()) < ARRIVAL_DISTANCE) {
            pickNext();
        }
        if (place != null) {
            dinosaur.diving().swimTowards(place, motion.speed() * CALM);
        }
    }

    private void pickNext() {
        Vec3 center = dinosaur.diving().center();
        place = null;
        until = dinosaur.tickCount + PATIENCE;
        if (dinosaur.getRandom().nextFloat() < LEAP_CHANCE && surface(center) - center.y >= RUN_UP) {
            leapUntil = dinosaur.tickCount + LEAP_TICKS;
            return;
        }
        for (int i = 0; i < TRIES && place == null; i++) {
            float turn = (dinosaur.getRandom().nextFloat() - 0.5F) * 2.0F * (SPREAD + i * MORE_SPREAD);
            double distance = Mth.lerp(dinosaur.getRandom().nextDouble(), MIN_DISTANCE, MAX_DISTANCE);
            place = placeAt(center.add(Vec3.directionFromRotation(0.0F, dinosaur.getYRot() + turn).scale(distance)));
        }
    }

    /** A depth it likes above or below there, or null if there is not enough water. */
    private @Nullable Vec3 placeAt(Vec3 near) {
        if (!dinosaur.level().hasChunkAt(BlockPos.containing(near)) || !isWater(BlockPos.containing(near))) {
            return null;
        }
        double lowest = near.y - water(near, Direction.DOWN) + OFF_BOTTOM;
        double surface = surface(near);
        if (lowest > surface - OFF_SURFACE) {
            return null;
        }
        // With its back out, the middle of its body is this far under the surface.
        double back = dinosaur.swimDepth() - (dinosaur.diving().center().y - dinosaur.getY());
        boolean up = dinosaur.getRandom().nextFloat() < SURFACE_CHANCE;
        return new Vec3(near.x, up ? surface - back : Mth.lerp(dinosaur.getRandom().nextDouble(), lowest, surface - OFF_SURFACE), near.z);
    }

    private double surface(Vec3 from) {
        return from.y + water(from, Direction.UP);
    }

    /** Blocks of water from a place in it to the surface or the bottom, as far as it looks. */
    private double water(Vec3 from, Direction direction) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(from).mutable();
        int blocks = 0;
        while (blocks < LOOK_HEIGHT && isWater(pos)) {
            pos.move(direction);
            blocks++;
        }
        return direction == Direction.UP ? pos.getY() - from.y : from.y - pos.getY() - 1.0;
    }

    private boolean isWater(BlockPos pos) {
        return dinosaur.level().getFluidState(pos).is(FluidTags.WATER);
    }
}
