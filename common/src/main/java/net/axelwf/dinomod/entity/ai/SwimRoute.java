package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.spawning.SpawnPlaces;
import net.axelwf.dinomod.spawning.SpawnRule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Picks the places to which somebody in the water swims without a reason. All in blocks.
 *
 * @param nearest how far away they are at least
 * @param furthest the same at most
 * @param offBottom water it needs under the middle of its body
 * @param offSurface the same above it
 * @param surfaceChance how often it goes to the surface instead
 * @param above how far above the lowest place it goes at most
 */
record SwimRoute(double nearest, double furthest, double offBottom, double offSurface, float surfaceChance, double above) {
    /** Tries straight ahead first, then further and further to the sides. */
    private static final int TRIES = 12;
    private static final float SPREAD = 45.0F;
    private static final float MORE_SPREAD = 12.0F;
    /** How far up and down it looks for the surface and the bottom, in blocks. */
    private static final int LOOK_HEIGHT = 40;

    SwimRoute(double nearest, double furthest, double offBottom, double offSurface, float surfaceChance) {
        this(nearest, furthest, offBottom, offSurface, surfaceChance, Double.POSITIVE_INFINITY);
    }

    SwimRoute upTo(double above) {
        return new SwimRoute(nearest, furthest, offBottom, offSurface, surfaceChance, above);
    }

    /** Null if there is not enough water in any direction. */
    @Nullable Vec3 next(DinosaurEntity dinosaur) {
        return next(dinosaur, null);
    }

    /** @param depth where it likes to be, or null if it does not care */
    @Nullable Vec3 next(DinosaurEntity dinosaur, SpawnRule.@Nullable Depth depth) {
        Vec3 center = dinosaur.diving().center();
        // In the open it stays there. In caves nobody would ever see it again.
        boolean open = !SpawnPlaces.isUnderRock(dinosaur.level(), BlockPos.containing(center));
        for (int i = 0; i < TRIES; i++) {
            float turn = (dinosaur.getRandom().nextFloat() - 0.5F) * 2.0F * (SPREAD + i * MORE_SPREAD);
            double distance = Mth.lerp(dinosaur.getRandom().nextDouble(), nearest, furthest);
            Vec3 place = placeAt(dinosaur, center.add(Vec3.directionFromRotation(0.0F, dinosaur.getYRot() + turn).scale(distance)), open, depth);
            if (place != null) {
                return place;
            }
        }
        return null;
    }

    /** A way that leads past another place, so many blocks beside it on one of both sides, and on into the open. Null if there is not enough water. */
    @Nullable Vec3 past(DinosaurEntity dinosaur, Vec3 other, double least, double most, SpawnRule.@Nullable Depth depth) {
        Vec3 center = dinosaur.diving().center();
        Vec3 way = other.subtract(center).multiply(1.0, 0.0, 1.0);
        way = way.lengthSqr() < 1.0 ? dinosaur.forward() : way.normalize();
        for (int i = 0; i < TRIES; i++) {
            double aside = Mth.lerp(dinosaur.getRandom().nextDouble(), least, most) * (dinosaur.getRandom().nextBoolean() ? 1.0 : -1.0);
            double beyond = Mth.lerp(dinosaur.getRandom().nextDouble(), 0.5, 1.0) * nearest;
            Vec3 place = placeAt(dinosaur, new Vec3(other.x + way.x * beyond - way.z * aside, center.y, other.z + way.z * beyond + way.x * aside), true, depth);
            if (place != null) {
                return place;
            }
        }
        return null;
    }

    /** A depth it likes above or below there, or null if there is not enough water. */
    private @Nullable Vec3 placeAt(DinosaurEntity dinosaur, Vec3 near, boolean open, SpawnRule.@Nullable Depth depth) {
        BlockPos pos = BlockPos.containing(near);
        if (!dinosaur.residing().mayGoTo(near) || !dinosaur.nesting().mayGoTo(near) || !dinosaur.level().hasChunkAt(pos) || !isWater(dinosaur, pos) || open && SpawnPlaces.isUnderRock(dinosaur.level(), pos)) {
            return null;
        }
        double lowest = near.y - water(dinosaur, near, Direction.DOWN) + offBottom;
        double surface = surface(dinosaur, near);
        if (lowest > surface - offSurface) {
            return null;
        }
        // With its back out, the middle of its body is this far under the surface.
        double back = dinosaur.swimDepth() - (dinosaur.diving().center().y - dinosaur.getY());
        boolean up = dinosaur.getRandom().nextFloat() < surfaceChance;
        double highest = Math.min(surface - offSurface, lowest + above);
        Vec3 place = new Vec3(near.x, up ? surface - back : depth == null ? Mth.lerp(dinosaur.getRandom().nextDouble(), lowest, highest) : depth.choose(dinosaur.getRandom(), surface, lowest, highest), near.z);
        // Whoever can walk would take the way over land.
        return dinosaur.diving().isAquatic() || isWaterBetween(dinosaur, dinosaur.diving().center(), place) ? place : null;
    }

    /** Whether the straight way there is all water. */
    static boolean isWaterBetween(DinosaurEntity dinosaur, Vec3 from, Vec3 to) {
        Vec3 way = to.subtract(from);
        double distance = way.length();
        for (double step = 1.0; step < distance; step++) {
            if (!isWater(dinosaur, BlockPos.containing(from.add(way.scale(step / distance))))) {
                return false;
            }
        }
        return true;
    }

    static double surface(DinosaurEntity dinosaur, Vec3 from) {
        return from.y + water(dinosaur, from, Direction.UP);
    }

    /** Blocks of water from a place in it to the surface or the bottom, as far as it looks. */
    private static double water(DinosaurEntity dinosaur, Vec3 from, Direction direction) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(from).mutable();
        int blocks = 0;
        while (blocks < LOOK_HEIGHT && isWater(dinosaur, pos)) {
            pos.move(direction);
            blocks++;
        }
        return direction == Direction.UP ? pos.getY() - from.y : from.y - pos.getY() - 1.0;
    }

    private static boolean isWater(DinosaurEntity dinosaur, BlockPos pos) {
        return dinosaur.level().getFluidState(pos).is(FluidTags.WATER);
    }
}
