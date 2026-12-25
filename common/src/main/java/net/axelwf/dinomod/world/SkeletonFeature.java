package net.axelwf.dinomod.world;

import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.nest.NestStructure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.feature.Feature;
import net.minecraft.world.level.levelgen.feature.FeaturePlaceContext;
import net.minecraft.world.level.levelgen.feature.configurations.NoneFeatureConfiguration;
import net.minecraft.world.level.storage.loot.LootTable;

/** What is left of a giant, half buried. One can walk between its ribs. */
public final class SkeletonFeature extends Feature<NoneFeatureConfiguration> {
    private static final ResourceKey<LootTable> FINDS = ResourceKey.create(Registries.LOOT_TABLE, DinoMod.id("archaeology/skeleton"));
    /** Its ends would be this much in the ground or above it. */
    private static final int UNEVEN = 4;
    private static final int LENGTH = 15;
    private static final int DIGGING_REACH = 8;
    /** Between its ends and the middle of a wild nest. */
    private static final int NEST_ROOM = 8;

    public SkeletonFeature() {
        super(NoneFeatureConfiguration.CODEC);
    }

    @Override
    public boolean place(FeaturePlaceContext<NoneFeatureConfiguration> context) {
        WorldGenLevel level = context.level();
        RandomSource random = context.random();
        BlockPos origin = context.origin();
        if (!level.getFluidState(origin).isEmpty() || NestStructure.isNear(level, origin, LENGTH + NEST_ROOM)) {
            return false;
        }
        Direction forward = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int end : new int[] {-LENGTH, LENGTH}) {
            BlockPos pos = origin.relative(forward, end);
            if (Math.abs(level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, pos.getX(), pos.getZ()) - origin.getY()) > UNEVEN) {
                return false;
            }
        }
        for (Long2ObjectMap.Entry<Direction.Axis> bone : shape(random, forward).long2ObjectEntrySet()) {
            BlockPos pos = origin.offset(BlockPos.of(bone.getLongKey()));
            BlockState there = level.getBlockState(pos);
            if (GiantTree.isFree(there) || there.is(BlockTags.SAND) || there.is(BlockTags.DIRT)) {
                level.setBlock(pos, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, bone.getValue()), Block.UPDATE_CLIENTS);
            }
        }
        for (int i = 3 + random.nextInt(4); i > 0; i--) {
            BlockPos place = origin.offset(random.nextIntBetweenInclusive(-DIGGING_REACH, DIGGING_REACH), 0, random.nextIntBetweenInclusive(-DIGGING_REACH, DIGGING_REACH));
            BlockPos ground = place.atY(level.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, place.getX(), place.getZ()) - 1);
            if (level.getBlockState(ground).is(Blocks.SAND)) {
                level.setBlock(ground, Blocks.SUSPICIOUS_SAND.defaultBlockState(), Block.UPDATE_CLIENTS);
                if (level.getBlockEntity(ground) instanceof BrushableBlockEntity finds) {
                    finds.setLootTable(FINDS, random.nextLong());
                }
            }
        }
        return true;
    }

    /** All bones, by their places from the ground below its hips, and which way they lie. */
    public static Long2ObjectMap<Direction.Axis> shape(RandomSource random, Direction forward) {
        Bones bones = new Bones(new Long2ObjectLinkedOpenHashMap<>(), forward, random.nextInt(3));
        int chest = 5 + random.nextInt(2);
        // From the tip of its tail to its neck.
        for (int out = -LENGTH; out <= 7; out++) {
            bones.put(out, 0, spine(out, chest), Bone.ALONG);
            if (out > -11 && out % 2 == 0) {
                bones.put(out, 0, spine(out, chest) + 1, Bone.UP);
            }
        }
        for (int out = -4; out <= 5; out += 2) {
            if (random.nextInt(9) == 0) {
                continue;
            }
            // Widest in the middle. One gap between two ribs, so that they stay apart.
            double wide = chest * (1.0 - 0.018 * Mth.square(out - 1));
            double last = random.nextInt(4) == 0 ? 1.4 : 2.75;
            for (int side : new int[] {-1, 1}) {
                for (double turn = 0.0; turn < last; turn += 0.06) {
                    bones.put(out, (int) Math.round(side * wide * Math.sin(turn)), (int) Math.round(spine(out, chest) - wide + wide * Math.cos(turn)), turn > 0.8 && turn < 2.3 ? Bone.UP : Bone.ACROSS);
                }
            }
        }
        for (int side : new int[] {-1, 1}) {
            // Hips and what is left of its legs.
            for (int across = 1; across <= 3; across++) {
                bones.put(-6, side * across, spine(-6, chest), Bone.ACROSS);
            }
            for (int down = 1; down <= chest + 1; down++) {
                bones.put(-6 + down / 3, side * 4, spine(-6, chest) - down, Bone.UP);
            }
        }
        skull(bones, spine(7, chest) - 1);
        return bones.places;
    }

    /** A tail that comes down to the ground, and a neck that bends down. */
    private static int spine(int out, int chest) {
        double back = 2.0 * chest - 0.5;
        return (int) Math.round(out < -4 ? back * Math.pow((LENGTH + 0.5 + out) / (LENGTH - 3.5), 0.75) : out > 3 ? back - 0.35 * Mth.square(out - 3) : back);
    }

    /** Long jaws, holes for its eyes, and teeth. */
    private static void skull(Bones bones, int height) {
        for (int out = 8; out <= LENGTH; out++) {
            int wide = out < 12 ? 2 : 1;
            for (int side = -wide; side <= wide; side++) {
                boolean outside = Math.abs(side) == wide;
                if (out < 12 || out < LENGTH) {
                    bones.put(out, side, height + (out < 12 ? 2 : 1), Bone.ALONG);
                }
                if (outside && out != 10) {
                    bones.put(out, side, height + (out < 12 ? 1 : 0), Bone.ALONG);
                }
                if (outside && out < 12) {
                    bones.put(out, side, height, Bone.ALONG);
                }
                if (outside || out == LENGTH) {
                    bones.put(out, side, height - (out < 10 ? 1 : 2), Bone.ALONG);
                }
            }
        }
        bones.put(LENGTH, 0, height, Bone.UP);
    }

    private enum Bone {
        ALONG, ACROSS, UP
    }

    /** @param buried how deep it lies in the ground */
    private record Bones(Long2ObjectMap<Direction.Axis> places, Direction forward, int buried) {
        void put(int out, int side, int height, Bone bone) {
            BlockPos pos = BlockPos.ZERO.relative(forward, out).relative(forward.getClockWise(), side).above(height - buried);
            places.putIfAbsent(pos.asLong(), switch (bone) {
                case ALONG -> forward.getAxis();
                case ACROSS -> forward.getClockWise().getAxis();
                case UP -> Direction.Axis.Y;
            });
        }
    }
}
