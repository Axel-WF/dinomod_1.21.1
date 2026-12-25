package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** What everything it does in the air has in common: taking off first, circling, and picking a place to come down. */
abstract class FlyGoal extends Goal {
    private static final int LANDING_TRIES = 12;
    /** Blocks from its landing place at which it starts to sink. */
    private static final double LANDING_DISTANCE = 4.0;
    private static final double APPROACH_HEIGHT = 6.0;
    /** How far ahead on its circle it aims, in radians. */
    private static final double LEAD = 0.7;
    /** How long it tries to get off the ground. */
    private static final int PATIENCE = 40;

    protected final DinosaurEntity dinosaur;
    private int grounded;
    private @Nullable Vec3 landing;
    private boolean landed;

    protected FlyGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.JUMP, Flag.LOOK));
    }

    @Override
    public void start() {
        grounded = 0;
        landing = null;
        landed = false;
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public final void tick() {
        if (dinosaur.isAirborne()) {
            grounded = 0;
            fly();
        } else if (landing != null) {
            landed = true;
        } else if (dinosaur.action() != DinosaurAction.TAKE_OFF) {
            grounded++;
            dinosaur.flying().takeOff();
        }
    }

    /** One tick in the air. */
    protected abstract void fly();

    /** Whether it has come down where it wanted to, or cannot get off the ground. */
    protected boolean isDone() {
        return landed || grounded > PATIENCE;
    }

    /** Changes its mind about coming down. */
    protected void stayUp() {
        landing = null;
    }

    protected float normalSpeed() {
        return dinosaur.flying().motion().speed();
    }

    /** Height of whatever is below a place, trees and water included. */
    protected double groundAt(Vec3 place) {
        return dinosaur.level().getHeight(Heightmap.Types.MOTION_BLOCKING, Mth.floor(place.x), Mth.floor(place.z));
    }

    /** @param height above whatever is highest between here and there */
    protected void flyTo(Vec3 place, double height, float speed) {
        Vec3 way = place.subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        Vec3 soon = dinosaur.position().add(way.length() < 24.0 ? way : way.normalize().scale(24.0));
        double ground = Math.max(Math.max(groundAt(place), groundAt(soon)), groundAt(dinosaur.position()));
        dinosaur.flying().flyTowards(new Vec3(place.x, ground + height, place.z), speed);
    }

    /** Flies rounds above a place. */
    protected void circle(Vec3 center, double radius, double height, boolean clockwise, float speed) {
        Vec3 out = dinosaur.position().subtract(center);
        double angle = Mth.atan2(out.z, out.x) + (clockwise ? LEAD : -LEAD);
        flyTo(center.add(Math.cos(angle) * radius, 0.0, Math.sin(angle) * radius), height, speed);
    }

    /** Heads for a good place to stand near the given one, and comes down there. */
    protected void land(Vec3 near, double radius) {
        if (landing == null) {
            landing = findLanding(near, radius);
        }
        double distance = landing.subtract(dinosaur.position()).horizontalDistance();
        if (distance > LANDING_DISTANCE) {
            dinosaur.flying().flyTowards(landing.add(0.0, APPROACH_HEIGHT, 0.0), Math.min(normalSpeed(), dinosaur.flying().approachSpeed(distance)));
        }
    }

    private Vec3 findLanding(Vec3 near, double radius) {
        Vec3 best = near;
        for (int i = 0; i < LANDING_TRIES; i++) {
            double angle = dinosaur.getRandom().nextDouble() * Math.TAU;
            double distance = radius * Math.sqrt(dinosaur.getRandom().nextDouble());
            Vec3 place = near.add(Math.cos(angle) * distance, 0.0, Math.sin(angle) * distance);
            place = new Vec3(place.x, groundAt(place), place.z);
            if (isGoodLanding(place)) {
                return place;
            }
            best = i == 0 ? place : best;
        }
        return best;
    }

    /** Dry, flat, and not on top of a tree. */
    private boolean isGoodLanding(Vec3 place) {
        Level level = dinosaur.level();
        for (int x = -2; x <= 2; x += 2) {
            for (int z = -2; z <= 2; z += 2) {
                BlockPos pos = BlockPos.containing(place.x + x, place.y, place.z + z);
                int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING, pos.getX(), pos.getZ());
                if (Math.abs(top - pos.getY()) > 1 || top != level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos.getX(), pos.getZ())
                    || level.getFluidState(pos.atY(top - 1)).is(FluidTags.WATER)) {
                    return false;
                }
            }
        }
        return true;
    }
}
