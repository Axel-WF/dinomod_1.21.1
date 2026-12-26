package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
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
        Vec3 center = dinosaur.diving().center();
        for (int i = 0; i < TRIES; i++) {
            float turn = (dinosaur.getRandom().nextFloat() - 0.5F) * 2.0F * (SPREAD + i * MORE_SPREAD);
            double distance = Mth.lerp(dinosaur.getRandom().nextDouble(), nearest, furthest);
            Vec3 place = placeAt(dinosaur, center.add(Vec3.directionFromRotation(0.0F, dinosaur.getYRot() + turn).scale(distance)));
            if (place != null) {
                return place;
            }
        }
        return null;
    }

    /** A depth it likes above or below there, or null if there is not enough water. */
    private @Nullable Vec3 placeAt(DinosaurEntity dinosaur, Vec3 near) {
        if (!dinosaur.residing().mayGoTo(near) || !dinosaur.level().hasChunkAt(BlockPos.containing(near)) || !isWater(dinosaur, BlockPos.containing(near))) {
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
        return new Vec3(near.x, up ? surface - back : Mth.lerp(dinosaur.getRandom().nextDouble(), lowest, Math.min(surface - offSurface, lowest + above)), near.z);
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
