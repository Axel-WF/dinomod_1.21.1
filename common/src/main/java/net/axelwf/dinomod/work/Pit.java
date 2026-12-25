package net.axelwf.dinomod.work;

import net.minecraft.core.BlockPos;

/**
 * Where a dinosaur digs for stone: a square hole, {@link #RADIUS} blocks to every side of its middle, that gets one block deeper with every
 * block towards it. So there are steps on all sides, and everybody can walk in and out.
 *
 * @param middle at the height of the feet of whoever stands on the ground there
 */
public record Pit(BlockPos middle) {
    public static final int RADIUS = 9;
    /** Ground that is higher than its middle by more than this stays. */
    public static final int HILL = 5;

    /** The lowest block that goes in this column. */
    public int bottom(int x, int z) {
        return middle.getY() - RADIUS - 1 + ring(x, z);
    }

    /** From 1 in the middle to {@link #RADIUS} at the edge. */
    private int ring(int x, int z) {
        return Math.max(Math.max(Math.abs(x - middle.getX()), Math.abs(z - middle.getZ())), 1);
    }

    public boolean contains(BlockPos pos) {
        return Math.abs(pos.getX() - middle.getX()) <= RADIUS && Math.abs(pos.getZ() - middle.getZ()) <= RADIUS && pos.getY() >= bottom(pos.getX(), pos.getZ()) && pos.getY() < middle.getY() + HILL;
    }

    /** Which blocks go first: a small hole becomes a bigger one of the same shape, and nothing ever hangs over it. */
    public int turn(BlockPos pos) {
        return ring(pos.getX(), pos.getZ()) + middle.getY() - pos.getY();
    }
}
