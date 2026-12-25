package net.axelwf.dinomod.entity;

import java.util.Set;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.jetbrains.annotations.Nullable;

/**
 * How something small flies: from place to place near the ground, with rests in between. {@link Flight} is for those big enough to carry somebody.
 * Takes the animations {@code fly}, {@code hover} and {@code perch}, and {@code glide} if it does that.
 *
 * @param motion how fast it is, see {@link FreeMotion}
 * @param low how high above whatever is below it flies at least, in blocks
 * @param high the same at most
 * @param reach how far away the next place is at most, in blocks
 * @param hover ticks it stays in the air at each of them, on average, or 0 if it never stops
 * @param wobble degrees it strays off its way all the time
 * @param air seconds between two rests, on average
 * @param rest how long those are, the same way
 * @param nocturnal whether it flies by night and rests by day, instead of the other way round
 * @param spots where it rests
 * @param likes what it rather flies to than anywhere else, like flowers, or null
 * @param walks whether it lives on the ground, and only flies to get away or to sit in a tree
 */
public record Flit(FreeMotion motion, double low, double high, double reach, int hover, float wobble, int air, int rest, boolean nocturnal, Set<Spot> spots, @Nullable TagKey<Block> likes, boolean walks) {
    private static final int DAY = 24000;
    private static final int DUSK = 12600;
    private static final int DAWN = 23400;

    /** Known on every side, unlike vanilla's. */
    public static boolean isNight(Level level) {
        long time = level.getDayTime() % DAY;
        return time > DUSK && time < DAWN;
    }

    /** Whether it flies around at this time. */
    public boolean isAwake(Level level) {
        return isNight(level) == nocturnal;
    }

    /** What it holds on to, or stands on. */
    public enum Spot {
        GROUND,
        /** Flowers, grass and whatever else has no collision. */
        PLANT,
        /** On top of a tree. */
        LEAVES,
        /** Hanging on the side of one. */
        TRUNK
    }
}
