package net.axelwf.dinomod.world;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;

/** The part of a structure that belongs to the chunk the game builds right now. Nothing outside of its box may be changed, and the ground is only known in there. */
public record ChunkPart(WorldGenLevel level, BoundingBox box) {
    /** How far trees go up from the ground that other chunks have already put into this one. */
    private static final int TALLEST_TREE = 80;

    /** The highest block here that is no plant. Trees of chunks next to this one may already reach into it. */
    public int ground(int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x, z) - 1, z);
        for (int down = 0; down < TALLEST_TREE; down++) {
            BlockState state = level.getBlockState(pos);
            if (state.blocksMotion() && !state.is(BlockTags.LOGS) && !state.is(BlockTags.LEAVES)) {
                break;
            }
            pos.move(Direction.DOWN);
        }
        return pos.getY();
    }

    public void put(BlockPos pos, BlockState state) {
        if (box.isInside(pos)) {
            level.setBlock(pos, state, Block.UPDATE_CLIENTS);
        }
    }

    public static boolean isFree(BlockState state) {
        return state.isAir() || state.canBeReplaced() && !state.getFluidState().is(FluidTags.WATER);
    }

    /**
     * From 0 to 1, in patches of this many blocks. The same in every chunk.
     *
     * @param salt another one for other patches
     */
    public static float noise(int x, int z, int salt, int size) {
        int cornerX = Math.floorDiv(x, size);
        int cornerZ = Math.floorDiv(z, size);
        double alongX = Mth.smoothstep((double) Math.floorMod(x, size) / size);
        double alongZ = Mth.smoothstep((double) Math.floorMod(z, size) / size);
        return (float) Mth.lerp2(alongX, alongZ, corner(cornerX, cornerZ, salt), corner(cornerX + 1, cornerZ, salt), corner(cornerX, cornerZ + 1, salt), corner(cornerX + 1, cornerZ + 1, salt));
    }

    private static float corner(int x, int z, int salt) {
        return (Mth.getSeed(x, salt, z) >>> 16 & 0xFFFF) / 65535.0F;
    }
}
