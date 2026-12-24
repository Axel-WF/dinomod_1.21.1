package net.axelwf.dinomod.world;

import java.util.HashMap;
import java.util.Map;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.phys.Vec3;

/** A giant of up to 62 blocks. Its leaves start higher up than the head of a Tyrannosaurus. The shape comes from design_trees.py. */
public final class RedwoodFeature extends Feature<NoneFeatureConfiguration> {
    private static final int LOWEST = 42;
    private static final int HIGHEST = 62;
    /** Share of its height without branches. */
    private static final double BARE = 0.4;
    private static final int ROOTS = 7;
    /** Branches go around the trunk by this much each, so that none is right above another. */
    private static final double GOLDEN_ANGLE = Math.PI * (3.0 - Math.sqrt(5.0));

    public RedwoodFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        return grow(context.level(), context.origin(), context.random(), Heightmap.Types.OCEAN_FLOOR_WG, false);
    }

    /**
     * Turns saplings into a giant, if this one is part of a patch of 3 x 3 and there is room. Otherwise they stay as they are, for vanilla.
     */
    public static boolean growFrom(ServerLevel level, BlockPos sapling, RandomSource random) {
        for (BlockPos middle : BlockPos.betweenClosed(sapling.offset(-1, 0, -1), sapling.offset(1, 0, 1))) {
            if (isPatch(level, middle)) {
                return growPatch(level, middle.immutable(), random);
            }
        }
        return false;
    }

    /** They make room for the trunk, and come back if it does not fit. */
    private static boolean growPatch(ServerLevel level, BlockPos middle, RandomSource random) {
        Map<BlockPos, BlockState> saplings = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
            saplings.put(pos.immutable(), level.getBlockState(pos));
        }
        saplings.keySet().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_INVISIBLE));
        if (grow(level, middle, random, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, true)) {
            return true;
        }
        saplings.forEach((pos, sapling) -> level.setBlock(pos, sapling, Block.UPDATE_INVISIBLE));
        return false;
    }

    private static boolean isPatch(ServerLevel level, BlockPos middle) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
            if (!level.getBlockState(pos).is(Blocks.SPRUCE_SAPLING)) {
                return false;
            }
        }
        return true;
    }

    private static boolean grow(WorldGenLevel level, BlockPos origin, RandomSource random, Heightmap.Types ground, boolean planted) {
        int height = Mth.nextInt(random, LOWEST, HIGHEST);
        BlockPos foot = GiantTree.findFoot(level, origin, ground);
        if (foot == null || foot.getY() + height + 4 >= level.getMaxBuildHeight()) {
            return false;
        }
        GiantTree tree = new GiantTree(random);
        shape(tree, random, height);
        if (planted && !tree.fits(level, foot)) {
            return false;
        }
        tree.place(level, foot, Blocks.SPRUCE_LOG.defaultBlockState(), Blocks.SPRUCE_LEAVES.defaultBlockState(), !planted);
        return true;
    }

    private static void shape(GiantTree tree, RandomSource random, int height) {
        // Smaller ones are thinner as well.
        double size = height / 56.0;
        for (int y = 0; y < height; y++) {
            double flare = y < 7 ? 2.0 * Mth.square(1.0 - y / 7.0) : 0.0;
            tree.disc(y, (3.3 * Math.pow(1.0 - (double) y / height, 0.8) + flare) * size + 0.55);
        }
        for (int i = 0; i < ROOTS; i++) {
            Vec3 way = around(i * Math.PI * 2.0 / ROOTS + random.nextDouble() * 0.5, 7.0 * size);
            tree.branch(new Vec3(way.x * 0.4, 4.0, way.z * 0.4), way, -0.6);
        }
        double lowest = height * BARE;
        double angle = random.nextDouble() * Math.PI * 2.0;
        for (double y = lowest; y < height - 3; angle += GOLDEN_ANGLE) {
            double share = (y - lowest) / (height - lowest);
            double length = (9.0 * Math.pow(1.0 - share, 0.75) + 1.4) * (0.6 + 0.4 * Math.min(share * 5.0, 1.0)) * (0.75 + 0.4 * random.nextDouble()) * size;
            Vec3 way = around(angle, length);
            tree.branch(new Vec3(0.0, y, 0.0), new Vec3(way.x * 0.8, y - 0.8, way.z * 0.8), 0.7);
            tree.cloud(new Vec3(way.x * 0.88, y - 0.6, way.z * 0.88), 1.7 + length * 0.17, 1.15, 0.35F);
            if (length > 4.5) {
                tree.cloud(new Vec3(way.x * 0.5, y + 0.1, way.z * 0.5), 1.8, 1.0, 0.35F);
            }
            y += 0.95 + 0.25 * (1.0 - share);
        }
        tree.cloud(new Vec3(0.0, height, 0.0), 1.7, 3.2, 0.2F);
    }

    private static Vec3 around(double angle, double length) {
        return new Vec3(Math.cos(angle) * length, 0.0, Math.sin(angle) * length);
    }
}
