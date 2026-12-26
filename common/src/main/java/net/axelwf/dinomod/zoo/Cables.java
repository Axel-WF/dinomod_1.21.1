package net.axelwf.dinomod.zoo;

import net.axelwf.dinomod.registry.ModBlocks;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** Where cables go. Two posts in a straight line get one in every block between them. On a slope the lower post also gets some that end at the ground. */
final class Cables {
    /** Blocks between two posts. */
    private static final int LONGEST = 5;
    /** How much lower the next post on a slope may stand, in blocks. */
    private static final int SLOPE = 8;

    private Cables() {
    }

    /** For one block of a post. Returns whether there are new ones. */
    static boolean stringAround(ServerLevel level, BlockPos post) {
        boolean strung = false;
        for (Direction way : Direction.Plane.HORIZONTAL) {
            strung |= string(level, post, way);
            for (int down = 1; down <= SLOPE; down++) {
                BlockPos lower = nextPost(level, post.below(down), way);
                if (lower != null) {
                    strung |= string(level, lower, way.getOpposite());
                }
            }
        }
        return strung;
    }

    private static boolean string(ServerLevel level, BlockPos post, Direction way) {
        int end = 0;
        BlockPos next = nextPost(level, post, way);
        if (next != null) {
            end = post.distManhattan(next);
        } else if (hasHigherPost(level, post, way)) {
            end = distanceToGround(level, post, way);
        }
        boolean strung = false;
        for (int i = 1; i < end; i++) {
            strung |= place(level, post.relative(way, i), way.getAxis());
        }
        return strung;
    }

    /** The next one at the same height, or null. */
    private static BlockPos nextPost(ServerLevel level, BlockPos from, Direction way) {
        for (int i = 1; i <= LONGEST + 1; i++) {
            BlockPos pos = from.relative(way, i);
            if (!level.isLoaded(pos)) {
                return null;
            }
            if (isPost(level, pos)) {
                return pos;
            }
        }
        return null;
    }

    private static boolean hasHigherPost(ServerLevel level, BlockPos post, Direction way) {
        for (int up = 1; up <= SLOPE; up++) {
            if (nextPost(level, post.above(up), way) != null) {
                return true;
            }
        }
        return false;
    }

    /** 0 if there is none before the next post would come. */
    private static int distanceToGround(ServerLevel level, BlockPos post, Direction way) {
        for (int i = 1; i <= LONGEST + 1; i++) {
            BlockState state = level.getBlockState(post.relative(way, i));
            if (!isFree(state) && !state.is(ModBlocks.STEEL_CABLE.get())) {
                return i;
            }
        }
        return 0;
    }

    private static boolean place(ServerLevel level, BlockPos pos, Direction.Axis axis) {
        BlockState old = level.getBlockState(pos);
        if (SteelCableBlock.runsAlong(old, axis) || !isFree(old) && !old.is(ModBlocks.STEEL_CABLE.get())) {
            return false;
        }
        return level.setBlock(pos, SteelCableBlock.along(old, axis), Block.UPDATE_ALL);
    }

    private static boolean isFree(BlockState state) {
        return state.canBeReplaced() && (state.getFluidState().isEmpty() || SteelCableBlock.isWater(state));
    }

    private static boolean isPost(ServerLevel level, BlockPos pos) {
        return level.getBlockState(pos).is(ModBlocks.STEEL_POST.get());
    }
}
