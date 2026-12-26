package net.axelwf.dinomod.zoo;

import net.axelwf.dinomod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/**
 * The bars of one column of a {@link SteelGateBlock}, in its top panel. They only hang there for the eye: the panels decide row by row
 * what is closed, and the bars follow them. So nobody has to send or save anything.
 */
public final class SteelGateBlockEntity extends BlockEntity {
    /** How far they are rolled up into the drum when the gate is open. Only their lower edge still looks out. */
    private static final float ROLLED_UP = -3.0F / 16.0F;
    /** Whoever has not looked at it for this long sees it where it is by now, in ticks. */
    private static final double LOOKED_AWAY = 20.0;

    private float length;
    private double lastLook = Double.NEGATIVE_INFINITY;

    public SteelGateBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlocks.STEEL_GATE_ENTITY.get(), pos, state);
    }

    /** Whether there is a drum here. It may have been the top one only until somebody put another one on it. */
    public boolean isTop() {
        return getBlockState().getValue(SteelGateBlock.TOP);
    }

    public Direction.Axis axis() {
        return getBlockState().getValue(SteelGateBlock.AXIS);
    }

    /** Whether the panel this many rows below has a rail at that side. */
    public boolean hasRail(int below, Direction.AxisDirection side) {
        BlockState panel = level.getBlockState(worldPosition.below(below));
        return SteelGateBlock.runsAlong(panel, axis()) && panel.getValue(side == Direction.AxisDirection.NEGATIVE ? SteelGateBlock.RAIL_BEFORE : SteelGateBlock.RAIL_AFTER);
    }

    /** How far the bars hang down below this block, in blocks. For the client, once for each frame. */
    public float length(float partialTick) {
        double now = level.getGameTime() + partialTick;
        float moved = (float) (now - lastLook) / SteelGateBlock.TICKS_PER_ROW;
        length = now - lastLook > LOOKED_AWAY ? closed() : Mth.approach(length, closed(), Math.max(moved, 0.0F));
        lastLook = now;
        return length;
    }

    private float closed() {
        if (getBlockState().getValue(SteelGateBlock.OPEN)) {
            return ROLLED_UP;
        }
        int rows = 0;
        BlockPos.MutableBlockPos pos = worldPosition.mutable().move(Direction.DOWN);
        for (BlockState state = level.getBlockState(pos); SteelGateBlock.runsAlong(state, axis()) && !state.getValue(SteelGateBlock.OPEN); state = level.getBlockState(pos)) {
            rows++;
            pos.move(Direction.DOWN);
        }
        return rows;
    }
}
