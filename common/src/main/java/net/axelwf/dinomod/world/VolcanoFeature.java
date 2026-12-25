package net.axelwf.dinomod.world;

import net.axelwf.dinomod.nest.NestStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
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
import net.minecraft.world.level.material.Fluids;

/** A small cone with a lake of lava in it. It runs over on one side. */
public final class VolcanoFeature extends Feature<NoneFeatureConfiguration> {
    private static final int NARROWEST = 11;
    private static final int WIDEST = 15;
    private static final int LOWEST = 9;
    private static final int HIGHEST = 17;
    private static final double CRATER = 3.4;
    private static final int LAVA_DEPTH = 3;
    private static final int UNEVEN = 16;
    private static final float GLOWING_CHANCE = 0.25F;

    /** Between its foot and the middle of a wild nest. */
    private static final int NEST_ROOM = 8;

    public VolcanoFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        int radius = Mth.nextInt(random, NARROWEST, WIDEST);
        int height = Mth.nextInt(random, LOWEST, HIGHEST);
        int low = origin.getY();
        int high = low;
        for (Direction side : Direction.Plane.HORIZONTAL) {
            int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, origin.getX() + side.getStepX() * radius, origin.getZ() + side.getStepZ() * radius);
            low = Math.min(low, ground);
            high = Math.max(high, ground);
        }
        if (high - low > UNEVEN || !level.getFluidState(origin).isEmpty() || NestStructure.isNear(level, origin, radius + NEST_ROOM)) {
            return false;
        }
        int rim = low + height;
        Direction outflow = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = -radius; x <= radius; x++) {
            for (int z = -radius; z <= radius; z++) {
                double distance = Math.sqrt(x * x + z * z) + random.nextDouble() * 0.7;
                if (distance > radius) {
                    continue;
                }
                boolean crater = distance <= CRATER;
                // Steeper at the top, like real ones.
                int top = crater ? rim - LAVA_DEPTH : low + (int) Math.round(height * Math.pow(1.0 - (distance - CRATER) / (radius - CRATER + 1.0), 1.35));
                int out = x * outflow.getStepX() + z * outflow.getStepZ();
                boolean channel = out > 0 && Math.abs(x * outflow.getStepZ()) + Math.abs(z * outflow.getStepX()) == 0;
                pos.set(origin.getX() + x, 0, origin.getZ() + z);
                int ground = level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, pos.getX(), pos.getZ()) - 1;
                for (int y = Math.min(ground, low) - 1; y <= (channel && !crater ? top - 1 : top); y++) {
                    level.setBlock(pos.setY(y), rock(random, crater || channel || distance < CRATER + 2.0 && y > rim - LAVA_DEPTH), Block.UPDATE_CLIENTS);
                }
                if (crater) {
                    for (int y = top + 1; y < rim; y++) {
                        level.setBlock(pos.setY(y), Blocks.LAVA.defaultBlockState(), Block.UPDATE_CLIENTS);
                    }
                    if (channel) {
                        level.scheduleTick(pos.immutable(), Fluids.LAVA, 0);
                    }
                }
            }
        }
        return true;
    }

    private static BlockState rock(RandomSource random, boolean hot) {
        if (hot && random.nextFloat() < GLOWING_CHANCE) {
            return Blocks.MAGMA_BLOCK.defaultBlockState();
        }
        return switch (random.nextInt(4)) {
            case 0 -> Blocks.BLACKSTONE.defaultBlockState();
            case 1 -> Blocks.SMOOTH_BASALT.defaultBlockState();
            default -> Blocks.BASALT.defaultBlockState();
        };
    }
}
