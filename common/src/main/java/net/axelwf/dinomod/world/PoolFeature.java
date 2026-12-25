package net.axelwf.dinomod.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.List;
import java.util.Optional;
import net.axelwf.dinomod.nest.NestStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;

/** A round pool of anything, with rings of other blocks around it: hot springs, tar, or just a puddle. */
public final class PoolFeature extends Feature<PoolFeature.Config> {
    /** New land only allows changes this close. */
    private static final int FARTHEST = 16;
    private static final int UNEVEN = 4;
    /** Between its edge and the middle of a wild nest. */
    private static final int NEST_ROOM = 8;
    /** How much longer than wide it can be. */
    private static final double LONGEST = 1.75;
    /** Plants above the water that would be left in the air. */
    private static final int CLEARED = 6;

    public PoolFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        Config config = context.config();
        BlockPos origin = context.origin();
        int radius = Mth.nextInt(random, config.smallest, config.largest);
        double ring = Math.max(radius / 7.0, 1.0);
        double bend = random.nextDouble() * Math.PI * 2.0;
        double turn = random.nextDouble() * Math.PI;
        double stretch = Math.sqrt(Mth.lerp(random.nextDouble(), 1.0, LONGEST));
        int reach = Math.min(Mth.ceil((radius * 1.26 + ring * config.rim.size()) * stretch), FARTHEST);
        if (NestStructure.isNear(level, origin, reach + NEST_ROOM)) {
            return false;
        }
        int low = Integer.MAX_VALUE;
        int high = Integer.MIN_VALUE;
        for (int x = -reach; x <= reach; x += 2) {
            for (int z = -reach; z <= reach; z += 2) {
                if (x * x + z * z <= reach * reach) {
                    int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + x, origin.getZ() + z) - 1;
                    if (!level.getFluidState(new BlockPos(origin.getX() + x, top + 1, origin.getZ() + z)).isEmpty()) {
                        return false;
                    }
                    low = Math.min(low, top);
                    high = Math.max(high, top);
                }
            }
        }
        if (high - low > UNEVEN) {
            return false;
        }
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -reach; x <= reach; x++) {
            for (int z = -reach; z <= reach; z++) {
                double angle = Math.atan2(z, x);
                double along = (x * Math.cos(turn) + z * Math.sin(turn)) / stretch;
                double across = (z * Math.cos(turn) - x * Math.sin(turn)) * stretch;
                double distance = x * x + z * z > FARTHEST * FARTHEST ? Double.MAX_VALUE : Math.sqrt(along * along + across * across);
                double edge = radius * (1.0 + 0.15 * Math.sin(3.0 * angle + bend) + 0.08 * Math.sin(5.0 * angle - bend * 2.0));
                pos.set(origin.getX() + x, 0, origin.getZ() + z);
                if (distance <= edge) {
                    double share = distance / edge;
                    int bottom = low - (int) Math.round((config.depth - 1) * (1.0 - share * share));
                    clear(level, pos, low, low + UNEVEN + CLEARED);
                    for (int y = bottom; y <= low; y++) {
                        level.setBlock(pos.setY(y), config.liquid, Block.UPDATE_CLIENTS);
                    }
                    level.setBlock(pos.setY(bottom - 1), config.floor.get(Math.min((int) ((1.0 - share) * config.floor.size()), config.floor.size() - 1)), Block.UPDATE_CLIENTS);
                } else if (distance <= edge + ring * config.rim.size()) {
                    int step = (int) ((distance - edge) / ring);
                    int top = Math.min(level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, pos.getX(), pos.getZ()) - 1, low + (step + 1) / 2);
                    clear(level, pos, top, low + UNEVEN + CLEARED);
                    level.setBlock(pos.setY(top), config.rim.get(Math.min(step, config.rim.size() - 1)), Block.UPDATE_CLIENTS);
                }
            }
        }
        if (config.middle.isPresent()) {
            for (int y = low - config.depth; y < low; y++) {
                level.setBlock(origin.atY(y), config.floor.getLast(), Block.UPDATE_CLIENTS);
            }
            level.setBlock(origin.atY(low), config.middle.get(), Block.UPDATE_CLIENTS);
        }
        return true;
    }

    private static void clear(WorldGenLevel level, BlockPos.MutableBlockPos pos, int from, int to) {
        for (int y = to; y > from; y--) {
            if (!level.getBlockState(pos.setY(y)).isAir()) {
                level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
    }

    /**
     * @param floor from the edge to the middle
     * @param rim from the edge to the outside
     * @param smallest its radius
     * @param middle a block that stands there, on a pillar up to the surface
     */
    public record Config(BlockState liquid, List<BlockState> floor, List<BlockState> rim, int smallest, int largest, int depth, Optional<BlockState> middle) implements FeatureConfiguration {
        private static final Codec<Config> CODEC = RecordCodecBuilder.create(config -> config.group(
            BlockState.CODEC.fieldOf("liquid").forGetter(Config::liquid),
            ExtraCodecs.nonEmptyList(BlockState.CODEC.listOf()).fieldOf("floor").forGetter(Config::floor),
            ExtraCodecs.nonEmptyList(BlockState.CODEC.listOf()).fieldOf("rim").forGetter(Config::rim),
            ExtraCodecs.POSITIVE_INT.fieldOf("smallest").forGetter(Config::smallest),
            ExtraCodecs.POSITIVE_INT.fieldOf("largest").forGetter(Config::largest),
            ExtraCodecs.POSITIVE_INT.fieldOf("depth").forGetter(Config::depth),
            BlockState.CODEC.optionalFieldOf("middle").forGetter(Config::middle)
        ).apply(config, Config::new));
    }
}
