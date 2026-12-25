package net.axelwf.dinomod.world;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.DinoMod;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.ConfiguredFeature;

/** 3 x 3 saplings grow into a giant, or into a medium one. Every wood has its own. */
public final class GiantSaplings {
    private static final Map<Block, String> GIANTS = Map.of(
        Blocks.SPRUCE_SAPLING, "redwood",
        Blocks.OAK_SAPLING, "ancient_oak",
        Blocks.BIRCH_SAPLING, "birch",
        Blocks.DARK_OAK_SAPLING, "dark_oak",
        Blocks.ACACIA_SAPLING, "araucaria",
        Blocks.JUNGLE_SAPLING, "jungle",
        Blocks.MANGROVE_PROPAGULE, "cypress",
        Blocks.CHERRY_SAPLING, "cherry");
    /** Oak leaves are only golden there, so elsewhere it would be no ginkgo. */
    private static final ResourceKey<Biome> GINKGO_GROVE = ResourceKey.create(Registries.BIOME, DinoMod.id("ginkgo_grove"));

    private GiantSaplings() {
    }

    /** @return false if this one is not part of a patch of 3 x 3, or if there is no room. Then they stay as they are, for vanilla */
    public static boolean grow(ServerLevel level, BlockPos sapling, RandomSource random) {
        Block kind = level.getBlockState(sapling).getBlock();
        String tree = GIANTS.get(kind);
        if (tree == null) {
            return false;
        }
        for (BlockPos middle : BlockPos.betweenClosed(sapling.offset(-1, 0, -1), sapling.offset(1, 0, 1))) {
            if (isPatch(level, middle, kind)) {
                boolean ginkgo = kind == Blocks.OAK_SAPLING && level.getBiome(middle).is(GINKGO_GROVE);
                return growPatch(level, middle.immutable(), random, ginkgo ? "ginkgo" : tree);
            }
        }
        return false;
    }

    private static boolean isPatch(ServerLevel level, BlockPos middle, Block kind) {
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
            if (!level.getBlockState(pos).is(kind)) {
                return false;
            }
        }
        return true;
    }

    /** They make room for the trunk, and come back if it does not fit. */
    private static boolean growPatch(ServerLevel level, BlockPos middle, RandomSource random, String tree) {
        Map<BlockPos, BlockState> saplings = new HashMap<>();
        for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-1, 0, -1), middle.offset(1, 0, 1))) {
            saplings.put(pos.immutable(), level.getBlockState(pos));
        }
        saplings.keySet().forEach(pos -> level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_INVISIBLE));
        // A medium one may still fit where a large one does not.
        for (String size : random.nextBoolean() ? List.of("giant_", "medium_") : List.of("medium_")) {
            ConfiguredFeature<?, ?> feature = level.registryAccess().registryOrThrow(Registries.CONFIGURED_FEATURE).get(DinoMod.id(size + tree));
            if (feature != null && feature.config() instanceof GiantTreeFeature.Config config
                && GiantTreeFeature.grow(level, middle, random, config, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, true)) {
                return true;
            }
        }
        saplings.forEach((pos, sapling) -> level.setBlock(pos, sapling, Block.UPDATE_INVISIBLE));
        return false;
    }
}
