package net.axelwf.dinomod.zoo;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The land around the place where one dinosaur was told to wander. Unlike a {@link Pen} nobody measures it, because each of a hundred has its own.
 *
 * @param reach how far from there it picks places to go to, in blocks
 */
public record Range(ServerLevel level, BlockPos center, double reach) implements Grounds {
    /** How far from its place it gets at most, in blocks. */
    public static final int DISTANCE = 24;
    /** It turns around this much sooner, plus a share of its size, because it needs room for that. */
    private static final double EDGE = 4.0;
    private static final double EDGE_SHARE = 0.2;
    /** How much higher or lower than its place the ground may be, in blocks. */
    private static final int CLIMB = 16;

    public static Range around(ServerLevel level, BlockPos center, double bodyRadius) {
        return new Range(level, center, DISTANCE - EDGE - bodyRadius * EDGE_SHARE);
    }

    @Override
    public boolean contains(Vec3 place) {
        return distance(place) <= reach;
    }

    /** From its place, level with the ground. */
    public double distance(Vec3 place) {
        return Mth.length(place.x - center.getX() - 0.5, place.z - center.getZ() - 0.5);
    }

    @Override
    public @Nullable Vec3 randomPlace(RandomSource random) {
        double angle = random.nextDouble() * Math.TAU;
        double distance = Math.sqrt(random.nextDouble()) * reach;
        double x = center.getX() + 0.5 + Math.cos(angle) * distance;
        double z = center.getZ() + 0.5 + Math.sin(angle) * distance;
        BlockPos.MutableBlockPos pos = BlockPos.containing(x, center.getY(), z).mutable();
        if (!level.hasChunk(pos.getX() >> 4, pos.getZ() >> 4)) {
            return null;
        }
        for (int i = 0; i <= 2 * CLIMB; i++) {
            int feet = center.getY() + (i % 2 == 0 ? -i / 2 : (i + 1) / 2);
            if (Pen.isFree(level, pos.setY(feet)) && Pen.isGround(level, pos.setY(feet - 1))) {
                return new Vec3(x, feet, z);
            }
        }
        return null;
    }

    /** There may be a river, or somebody's fence. */
    @Override
    public boolean isConnected() {
        return false;
    }
}
