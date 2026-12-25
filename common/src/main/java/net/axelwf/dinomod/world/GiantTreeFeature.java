package net.axelwf.dinomod.world;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.axelwf.dinomod.nest.NestStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.FeatureConfiguration;
import net.minecraft.world.level.levelgen.feature.stateproviders.BlockStateProvider;

/** A giant or medium tree. Which one, and out of what, is in {@code data/dinomod/worldgen/configured_feature}. */
public final class GiantTreeFeature extends Feature<GiantTreeFeature.Config> {
    /** From the middle of its trunk to the middle of a wild nest, in blocks. */
    private static final int NEST_ROOM = 10;

    public GiantTreeFeature() {
        super(Config.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<Config> context) {
        return !NestStructure.isNear(context.level(), context.origin(), NEST_ROOM) && grow(context.level(), context.origin(), context.random(), context.config(), Heightmap.Types.OCEAN_FLOOR_WG, false);
    }

    /** @param planted whether it has to leave everything alone that stands in its way */
    static boolean grow(WorldGenLevel level, BlockPos origin, RandomSource random, Config config, Heightmap.Types ground, boolean planted) {
        int height = Mth.nextInt(random, config.lowest, config.highest);
        BlockPos foot = level.getBlockState(origin.below()).is(config.ground) ? GiantTree.findFoot(level, origin, ground, config.apart, config.water) : null;
        if (foot == null || foot.getY() + height + 6 >= level.getMaxBuildHeight()) {
            return false;
        }
        GiantTree tree = new GiantTree(random);
        config.shape.grow(tree, random, height);
        if (planted && !tree.fits(level, foot)) {
            return false;
        }
        tree.place(level, foot, config.log, config.leaves, !planted);
        if (!planted) {
            config.litter.ifPresent(litter -> tree.scatter(level, foot, litter));
        }
        return true;
    }

    /**
     * @param lowest how high it is at least, in blocks
     * @param apart how much room it needs to other giants, in blocks
     * @param water how deep the water may be that it stands in
     * @param ground what it grows on
     * @param litter what lies below it in new land
     */
    public record Config(GiantShape shape, BlockState log, BlockState leaves, int lowest, int highest, int apart, int water, TagKey<Block> ground,
                         Optional<BlockStateProvider> litter) implements FeatureConfiguration {
        private static final Codec<Config> CODEC = RecordCodecBuilder.create(config -> config.group(
            GiantShape.CODEC.fieldOf("shape").forGetter(Config::shape),
            BlockState.CODEC.fieldOf("log").forGetter(Config::log),
            BlockState.CODEC.fieldOf("leaves").forGetter(Config::leaves),
            ExtraCodecs.POSITIVE_INT.fieldOf("lowest").forGetter(Config::lowest),
            ExtraCodecs.POSITIVE_INT.fieldOf("highest").forGetter(Config::highest),
            ExtraCodecs.NON_NEGATIVE_INT.fieldOf("apart").forGetter(Config::apart),
            ExtraCodecs.NON_NEGATIVE_INT.optionalFieldOf("water", 0).forGetter(Config::water),
            TagKey.codec(Registries.BLOCK).optionalFieldOf("ground", BlockTags.DIRT).forGetter(Config::ground),
            BlockStateProvider.CODEC.optionalFieldOf("litter").forGetter(Config::litter)
        ).apply(config, Config::new));
    }
}
