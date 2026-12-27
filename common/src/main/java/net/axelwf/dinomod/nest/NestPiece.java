package net.axelwf.dinomod.nest;

import java.util.List;
import java.util.Objects;
import net.axelwf.dinomod.egg.EggTraits;
import net.axelwf.dinomod.entity.DinosaurSpecies;
import net.axelwf.dinomod.registry.ModBlocks;
import net.axelwf.dinomod.registry.ModStructures;
import net.axelwf.dinomod.world.ChunkPart;
import net.axelwf.dinomod.world.Landmark;
import net.axelwf.dinomod.world.SkeletonFeature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.WorldGenLevel;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.GrowingPlantHeadBlock;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SeaPickleBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import org.jetbrains.annotations.Nullable;

/**
 * A wild nest and what is around it. The game builds it chunk by chunk, each on its own and in any order. So every random number comes from the
 * place of the nest, never from what is already there, and the height of the ground is only asked for in the chunk that is being built.
 */
public final class NestPiece extends StructurePiece implements Landmark {
    /** How far everything around it goes, in blocks. */
    private static final int REACH = 16;
    private static final int DEPTH = 24;
    private static final int HEIGHT = 16;
    /** Flat ground next to the nest, and how wide the slope is that leads to the land around it. */
    private static final double FLAT = 1.5;
    private static final double SLOPE = 5.0;
    /** Up to here the ground is bare now and then. */
    private static final double TRODDEN = 8.0;
    /** And up to here no tree finds any ground. */
    private static final double BARREN = 3.0;
    /** Nothing grows next to the nest. */
    private static final int CLEARED = 6;
    private static final float WEB_CHANCE = 0.12F;
    private static final double WEB_REACH = 7.0;
    private static final double TRUNK_RADIUS = 2.3;
    private static final double TRUNK_HOLLOW = 1.1;
    private static final int TRUNK_HALF = 6;
    private static final double POOL_RADIUS = 3.0;
    private static final double POOL_RIM = 1.4;
    private static final List<Block> CORALS = List.of(Blocks.TUBE_CORAL_BLOCK, Blocks.BRAIN_CORAL_BLOCK, Blocks.BUBBLE_CORAL_BLOCK, Blocks.FIRE_CORAL_BLOCK, Blocks.HORN_CORAL_BLOCK);
    private static final List<Block> CORAL_PLANTS = List.of(Blocks.TUBE_CORAL, Blocks.BRAIN_CORAL, Blocks.BUBBLE_CORAL, Blocks.FIRE_CORAL, Blocks.HORN_CORAL);
    private static final List<Block> CORAL_FANS = List.of(Blocks.TUBE_CORAL_FAN, Blocks.BRAIN_CORAL_FAN, Blocks.BUBBLE_CORAL_FAN, Blocks.FIRE_CORAL_FAN, Blocks.HORN_CORAL_FAN);
    private static final String SPECIES_TAG = "Species";
    private static final String SPOT_TAG = "Spot";
    private static final String SCENERY_TAG = "Scenery";
    private static final String NEST_TAG = "Nest";
    private static final String FAMILY_TAG = "Family";

    private final EntityType<?> species;
    private final NestSpot spot;
    private final NestScenery scenery;
    private final BlockPos nest;
    private final int family;

    NestPiece(EntityType<?> species, NestSpot spot, NestScenery scenery, BlockPos nest, int family) {
        super(ModStructures.NEST_PIECE.get(), 0, new BoundingBox(nest.getX() - REACH, nest.getY() - DEPTH, nest.getZ() - REACH, nest.getX() + REACH, nest.getY() + HEIGHT, nest.getZ() + REACH));
        this.species = species;
        this.spot = spot;
        this.scenery = scenery;
        this.nest = nest;
        this.family = family;
    }

    public NestPiece(CompoundTag tag) {
        super(ModStructures.NEST_PIECE.get(), tag);
        this.species = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(tag.getString(SPECIES_TAG)));
        this.spot = NestSpot.valueOf(tag.getString(SPOT_TAG));
        this.scenery = NestScenery.valueOf(tag.getString(SCENERY_TAG));
        this.nest = NbtUtils.readBlockPos(tag, NEST_TAG).orElseGet(() -> boundingBox.getCenter());
        this.family = tag.getInt(FAMILY_TAG);
    }

    @Override
    protected void addAdditionalSaveData(StructurePieceSerializationContext context, CompoundTag tag) {
        tag.putString(SPECIES_TAG, BuiltInRegistries.ENTITY_TYPE.getKey(species).toString());
        tag.putString(SPOT_TAG, spot.name());
        tag.putString(SCENERY_TAG, scenery.name());
        tag.put(NEST_TAG, NbtUtils.writeBlockPos(nest));
        tag.putInt(FAMILY_TAG, family);
    }

    public BlockPos nest() {
        return nest;
    }

    @Override
    public BlockPos middle() {
        return nest;
    }

    @Override
    public void postProcess(WorldGenLevel level, StructureManager structures, ChunkGenerator generator, RandomSource chunkRandom, BoundingBox box, ChunkPos chunk, BlockPos pivot) {
        DinosaurSpecies known = Objects.requireNonNull(DinosaurSpecies.of(species));
        EggTraits eggs = Objects.requireNonNull(known.eggs());
        new Site(level, box, RandomSource.create(nest.asLong()), NestBlock.radius(eggs.size()) + FLAT).build(eggs, !known.diet().grazes());
    }

    /** The part of all this that belongs to one chunk. */
    private final class Site {
        private final WorldGenLevel level;
        private final BoundingBox box;
        private final ChunkPart part;
        private final RandomSource random;
        private final double flat;
        /** The highest block of the ground below the nest. */
        private final int floor = nest.getY() - 1;

        private Site(WorldGenLevel level, BoundingBox box, RandomSource random, double flat) {
            this.level = level;
            this.box = box;
            this.part = new ChunkPart(level, box);
            this.random = random;
            this.flat = flat;
        }

        private void build(EggTraits eggs, boolean eatsMeat) {
            if (spot.isOutside()) {
                shapeGround();
                surround();
                if (eatsMeat) {
                    scatterBones();
                }
            } else {
                digOut();
                spin();
            }
            NestBlock block = ModBlocks.nest(eggs, scenery);
            block.parts().forEach((offset, state) -> {
                put(nest.offset(offset), state);
                if (!offset.equals(BlockPos.ZERO) && box.isInside(nest.offset(offset))) {
                    // The game expects data for each of them, and would warn about all but the middle.
                    level.getChunk(nest.offset(offset)).removeBlockEntity(nest.offset(offset));
                }
                for (int up = 1; up <= 3; up++) {
                    clear(nest.offset(offset).above(up));
                }
            });
            if (box.isInside(nest) && level.getBlockEntity(nest) instanceof NestBlockEntity middle) {
                middle.settle(species, family);
            }
        }

        // ---- ground

        private void shapeGround() {
            float trail = random.nextFloat() * Mth.TWO_PI;
            for (int x = Math.max(box.minX(), nest.getX() - REACH); x <= Math.min(box.maxX(), nest.getX() + REACH); x++) {
                for (int z = Math.max(box.minZ(), nest.getZ() - REACH); z <= Math.min(box.maxZ(), nest.getZ() + REACH); z++) {
                    double away = Math.hypot(x - nest.getX(), z - nest.getZ());
                    double beyond = Math.max(away - flat, 0.0);
                    int ground = ground(x, z);
                    BlockState surface = level.getBlockState(new BlockPos(x, ground, z));
                    boolean wet = !level.getFluidState(new BlockPos(x, ground + 1, z)).isEmpty();
                    if (beyond <= SLOPE) {
                        int slack = Mth.ceil(beyond * (0.6F + 0.8F * noise(x, z, 0, 4)));
                        ground = level(x, z, ground, surface, floor - slack, floor + slack, wet && beyond > 1.0 && spot != NestSpot.SEABED);
                    }
                    boolean step = isStep(x - nest.getX(), z - nest.getZ(), away, trail);
                    // On a ledge there is only room next to the nest.
                    double bare = 1.0 - beyond / (spot.isLedge() ? 1.0 : TRODDEN);
                    if (!wet && (bare > 0.75F * noise(x, z, 1, 3) + 0.2F * noise(x, z, 2, 1) || step)) {
                        put(new BlockPos(x, ground, z), trodden(surface, 0.75F * noise(x, z, 3, 3) + 0.25F * noise(x, z, 4, 1), beyond <= BARREN));
                    }
                    if (beyond <= 1.0 || step && !wet) {
                        for (int up = 1; up <= (step ? 1 : CLEARED); up++) {
                            clear(new BlockPos(x, ground + up, z));
                        }
                    }
                }
            }
        }

        /** Cuts off what is too high and fills up what is too low. Returns the new height. */
        private int level(int x, int z, int ground, BlockState surface, int lowest, int highest, boolean keepWater) {
            if (ground > highest) {
                for (int y = ground; y > highest; y--) {
                    clear(new BlockPos(x, y, z));
                }
                put(new BlockPos(x, highest, z), surface);
                return highest;
            }
            if (ground < lowest && !keepWater) {
                for (int y = Math.max(ground, lowest - DEPTH); y < lowest; y++) {
                    put(new BlockPos(x, y, z), spot.isLedge() ? Blocks.STONE.defaultBlockState() : below(surface));
                }
                put(new BlockPos(x, lowest, z), surface);
                return lowest;
            }
            return ground;
        }

        private static BlockState below(BlockState surface) {
            return surface.is(BlockTags.DIRT) && !surface.is(Blocks.MUD) ? Blocks.DIRT.defaultBlockState() : surface;
        }

        /** From 0 to 1, in patches of this many blocks. */
        private float noise(int x, int z, int kind, int size) {
            return ChunkPart.noise(x, z, nest.getY() * 8 + kind, size);
        }

        /** @param barren whether nothing may grow there later, so that the clearing stays one */
        private static BlockState trodden(BlockState surface, float chance, boolean barren) {
            Block block = surface.getBlock();
            if (surface.is(Blocks.MUD)) {
                block = barren || chance < 0.4F ? Blocks.PACKED_MUD : Blocks.MUD;
            } else if (surface.is(BlockTags.DIRT)) {
                block = chance < 0.5F ? barren ? Blocks.PACKED_MUD : Blocks.COARSE_DIRT : Blocks.DIRT_PATH;
            } else if (surface.is(Blocks.SAND)) {
                block = chance < 0.25F ? Blocks.SANDSTONE : Blocks.SAND;
            } else if (surface.is(BlockTags.BASE_STONE_OVERWORLD) || surface.is(Blocks.GRAVEL) || surface.is(Blocks.SNOW_BLOCK)) {
                block = chance < 0.5F ? Blocks.GRAVEL : chance < 0.75F ? Blocks.COBBLESTONE : Blocks.ANDESITE;
            } else if (surface.is(Blocks.BASALT) || surface.is(Blocks.SMOOTH_BASALT) || surface.is(Blocks.BLACKSTONE)) {
                block = chance < 0.6F ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE;
            }
            return surface.is(block) ? surface : block.defaultBlockState();
        }

        /** Whether this is one of the footprints that lead to the nest, left and right in turn. */
        private boolean isStep(int x, int z, double away, float trail) {
            if (away < flat || away > REACH || !spot.isOutside()) {
                return false;
            }
            double along = x * Mth.cos(trail) + z * Mth.sin(trail);
            double side = z * Mth.cos(trail) - x * Mth.sin(trail);
            double stride = flat * 0.9;
            int number = Mth.floor(along / stride);
            double foot = flat * 0.18;
            return along > 0.0 && Math.hypot(along - (number + 0.5) * stride, side - (number % 2 == 0 ? 1.0 : -1.0) * flat * 0.3) <= Math.max(foot, 0.6);
        }

        // ---- things around it

        /** Leaves nothing there but air, or water in the sea. */
        private void clear(BlockPos pos) {
            put(pos, (spot == NestSpot.SEABED && pos.getY() < level.getSeaLevel() ? Blocks.WATER : Blocks.AIR).defaultBlockState());
        }

        private void surround() {
            switch (spot) {
                case HIDDEN -> {
                    fallenTrunk();
                    for (int i = 0; i < 6; i++) {
                        bush(ring(2.0, 6.0));
                    }
                }
                case ROCKS -> {
                    if (scenery == NestScenery.SPRING) {
                        pool();
                    } else if (scenery == NestScenery.BONES) {
                        ribs();
                    } else {
                        float side = random.nextFloat() * Mth.TWO_PI;
                        for (int i = 0; i < 7; i++) {
                            boulder(ring(side + (i - 3) * 0.45F, 1.8, 4.5), 1.2 + random.nextDouble() * 1.4);
                        }
                    }
                }
                case WATERSIDE -> {
                    reeds();
                    for (int i = 0; i < 3; i++) {
                        wood(ring(1.0, 6.0), 3 + random.nextInt(3));
                    }
                }
                case HIGH -> {
                    for (int i = 0; i < 6; i++) {
                        wood(ring(0.0, 2.5), 2 + random.nextInt(3));
                    }
                }
                case CLIFF -> {
                    for (int i = 0; i < 3; i++) {
                        boulder(ring(1.0, 4.0), 0.8 + random.nextDouble() * 0.8);
                    }
                }
                case SEABED -> {
                    if (scenery.underWater() == NestLook.REEF) {
                        reef();
                    } else {
                        kelp();
                    }
                }
                default -> { }
            }
            if (scenery == NestScenery.VOLCANO) {
                for (int i = 0; i < 4; i++) {
                    BlockPos place = ring(1.0, 7.0);
                    onGround(place.getX(), place.getZ(), 0, Blocks.MAGMA_BLOCK.defaultBlockState());
                }
            }
        }

        private BlockPos ring(double from, double to) {
            return ring(random.nextFloat() * Mth.TWO_PI, from, to);
        }

        /** Somewhere next to the flat ground. */
        private BlockPos ring(float angle, double from, double to) {
            double away = flat + Mth.lerp(random.nextDouble(), from, to);
            return nest.offset((int) Math.round(Math.cos(angle) * away), 0, (int) Math.round(Math.sin(angle) * away));
        }

        /** @param up blocks above the ground of its own column, 0 to replace that */
        private void onGround(int x, int z, int up, BlockState state) {
            if (box.isInside(new BlockPos(x, nest.getY(), z))) {
                BlockPos pos = new BlockPos(x, ground(x, z) + up, z);
                if ((spot == NestSpot.SEABED || level.getFluidState(pos).isEmpty()) && (up == 0 || isFree(level.getBlockState(pos)) || spot == NestSpot.SEABED && level.getBlockState(pos).canBeReplaced())) {
                    put(pos, state);
                }
            }
        }

        /** Lies on the ground. */
        private void wood(BlockPos middle, int length) {
            Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            for (int i = 0; i < length; i++) {
                BlockPos pos = middle.relative(way, i - length / 2);
                if (Math.hypot(pos.getX() - nest.getX(), pos.getZ() - nest.getZ()) >= flat - 0.5) {
                    onGround(pos.getX(), pos.getZ(), 1, scenery.log().defaultBlockState().setValue(RotatedPillarBlock.AXIS, way.getAxis()));
                }
            }
        }

        private void scatterBones() {
            for (int i = 2 + random.nextInt(2); i > 0; i--) {
                BlockPos middle = ring(0.5, 6.0);
                Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
                int length = 2 + random.nextInt(2);
                for (int part = 0; part < length; part++) {
                    BlockPos pos = middle.relative(way, part);
                    onGround(pos.getX(), pos.getZ(), 1, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, way.getAxis()));
                }
            }
        }

        /** Mossy rocks on one side, and kelp and seagrass all around it. */
        private void kelp() {
            float side = random.nextFloat() * Mth.TWO_PI;
            for (int i = 0; i < 6; i++) {
                boulder(ring(side + (i - 2.5F) * 0.5F, 1.8, 5.0), 1.2 + random.nextDouble() * 1.6);
            }
            for (int i = 0; i < 18; i++) {
                BlockPos place = ring(1.5, 9.0);
                int height = 4 + random.nextInt(9);
                for (int up = 1; up <= height; up++) {
                    plant(place, up, up == height ? Blocks.KELP.defaultBlockState().setValue(GrowingPlantHeadBlock.AGE, GrowingPlantHeadBlock.MAX_AGE) : Blocks.KELP_PLANT.defaultBlockState());
                }
            }
            for (int i = 0; i < 26; i++) {
                plant(ring(0.5, 9.0), 1, Blocks.SEAGRASS.defaultBlockState());
            }
            pickles(10);
        }

        /** Lumps of coral with fans on them, and lights between them. */
        private void reef() {
            for (int i = 0; i < 9; i++) {
                int kind = random.nextInt(CORALS.size());
                BlockPos middle = ring(1.6, 7.0);
                double radius = 1.0 + random.nextDouble() * 1.3;
                boulder(middle, radius, CORALS.get(kind));
                for (int branch = 0; branch < 4; branch++) {
                    BlockPos place = middle.offset(random.nextInt(3) - 1, 0, random.nextInt(3) - 1);
                    plant(place, 1, (branch < 2 ? CORAL_FANS : CORAL_PLANTS).get(random.nextInt(CORALS.size())).defaultBlockState());
                }
            }
            for (int i = 0; i < 16; i++) {
                plant(ring(0.0, 8.0), 1, (random.nextBoolean() ? CORAL_FANS : CORAL_PLANTS).get(random.nextInt(CORALS.size())).defaultBlockState());
            }
            pickles(8);
        }

        /** They glow, or nobody would see anything of the nest down there. */
        private void pickles(int groups) {
            for (int i = 0; i < groups; i++) {
                plant(ring(0.0, 4.0), 1, Blocks.SEA_PICKLE.defaultBlockState().setValue(SeaPickleBlock.PICKLES, 2 + random.nextInt(3)));
            }
        }

        /** Something that grows in the water, with water above it. */
        private void plant(BlockPos column, int up, BlockState plant) {
            if (!box.isInside(new BlockPos(column.getX(), nest.getY(), column.getZ()))) {
                return;
            }
            BlockPos pos = new BlockPos(column.getX(), ground(column.getX(), column.getZ()) + up, column.getZ());
            if (level.getBlockState(pos).is(Blocks.WATER) && level.getFluidState(pos.above()).is(FluidTags.WATER) && plant.canSurvive(level, pos)) {
                put(pos, plant);
            }
        }

        private void boulder(BlockPos middle, double radius) {
            boulder(middle, radius, null);
        }

        /** @param block what it is made of, or null for the rock of that place */
        private void boulder(BlockPos middle, double radius, @Nullable Block block) {
            int reach = Mth.ceil(radius);
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    double height = radius * radius - x * x - z * z;
                    float chance = random.nextFloat();
                    if (height <= 0.0 || !box.isInside(middle.offset(x, 0, z))) {
                        continue;
                    }
                    int ground = ground(middle.getX() + x, middle.getZ() + z);
                    BlockState rock = block != null ? block.defaultBlockState() : rock(level.getBlockState(new BlockPos(middle.getX() + x, ground, middle.getZ() + z)), chance);
                    for (int up = 1; up <= Math.round(Math.sqrt(height)); up++) {
                        put(new BlockPos(middle.getX() + x, ground + up, middle.getZ() + z), rock);
                    }
                }
            }
        }

        private BlockState rock(BlockState ground, float chance) {
            Block block;
            if (spot != NestSpot.SEABED && (ground.is(Blocks.SAND) || ground.is(Blocks.SANDSTONE))) {
                block = chance < 0.5F ? Blocks.SANDSTONE : Blocks.SMOOTH_SANDSTONE;
            } else if (ground.is(BlockTags.TERRACOTTA) || ground.is(Blocks.RED_SAND)) {
                block = chance < 0.6F ? Blocks.RED_SANDSTONE : Blocks.TERRACOTTA;
            } else if (scenery == NestScenery.VOLCANO) {
                block = chance < 0.6F ? Blocks.SMOOTH_BASALT : Blocks.BLACKSTONE;
            } else if (scenery == NestScenery.ACACIA || scenery == NestScenery.TAR || spot.isLedge()) {
                block = chance < 0.5F ? Blocks.STONE : chance < 0.8F ? Blocks.ANDESITE : Blocks.COBBLESTONE;
            } else {
                block = chance < 0.4F ? Blocks.MOSSY_COBBLESTONE : chance < 0.7F ? Blocks.COBBLESTONE : Blocks.STONE;
            }
            return block.defaultBlockState();
        }

        /** Leaves around a log, so that they do not decay. */
        private void bush(BlockPos middle) {
            for (int x = -2; x <= 2; x++) {
                for (int z = -2; z <= 2; z++) {
                    int across = Math.abs(x) + Math.abs(z);
                    boolean ragged = random.nextFloat() < 0.25F;
                    if (across > 2 || across == 2 && ragged || Math.hypot(middle.getX() + x - nest.getX(), middle.getZ() + z - nest.getZ()) < flat) {
                        continue;
                    }
                    for (int up = 1; up <= 2 && across + up <= 3; up++) {
                        onGround(middle.getX() + x, middle.getZ() + z, up, across + up == 1 ? scenery.log().defaultBlockState()
                            : scenery.leaves().defaultBlockState().setValue(LeavesBlock.DISTANCE, across + up - 1));
                    }
                }
            }
        }

        /** Lies next to the nest like a wall, hollow like the other old ones in our forests. */
        private void fallenTrunk() {
            Direction side = Direction.Plane.HORIZONTAL.getRandomDirection(random);
            Direction way = side.getClockWise();
            BlockPos middle = nest.relative(side, Mth.ceil(flat + TRUNK_RADIUS + 0.5));
            int reach = Mth.ceil(TRUNK_RADIUS);
            BlockState log = scenery.log().defaultBlockState().setValue(RotatedPillarBlock.AXIS, way.getAxis());
            for (int along = -TRUNK_HALF; along <= TRUNK_HALF; along++) {
                for (int out = -reach; out <= reach; out++) {
                    for (int up = -reach; up <= reach; up++) {
                        double distance = Math.hypot(out, up);
                        boolean broken = Math.abs(along) == TRUNK_HALF && random.nextFloat() < 0.4F;
                        boolean mossy = random.nextFloat() < 0.4F;
                        if (distance > TRUNK_RADIUS || broken) {
                            continue;
                        }
                        BlockPos pos = middle.relative(way, along).relative(side, out).above(up + 1);
                        put(pos, distance <= TRUNK_HOLLOW ? Blocks.AIR.defaultBlockState() : log);
                        if (mossy && up > 0 && Math.hypot(out, up + 1) > TRUNK_RADIUS) {
                            put(pos.above(), Blocks.MOSS_CARPET.defaultBlockState());
                        }
                    }
                }
            }
        }

        /** A small hot spring. */
        private void pool() {
            BlockPos middle = ring(random.nextFloat() * Mth.TWO_PI, POOL_RADIUS + 2.0, POOL_RADIUS + 3.0);
            int reach = Mth.ceil(POOL_RADIUS + POOL_RIM);
            for (int x = -reach; x <= reach; x++) {
                for (int z = -reach; z <= reach; z++) {
                    double away = Math.hypot(x, z);
                    if (away > POOL_RADIUS + POOL_RIM || !box.isInside(middle.offset(x, 0, z))) {
                        continue;
                    }
                    BlockPos top = middle.offset(x, 0, z).atY(floor);
                    int ground = ground(top.getX(), top.getZ());
                    for (int y = floor + 1; y <= Math.max(ground, floor + CLEARED); y++) {
                        put(top.atY(y), Blocks.AIR.defaultBlockState());
                    }
                    for (int y = Math.min(ground, floor - 3); y < floor; y++) {
                        put(top.atY(y), Blocks.CALCITE.defaultBlockState());
                    }
                    if (away <= POOL_RADIUS) {
                        put(top.below(2), (away < 1.5 ? Blocks.CYAN_TERRACOTTA : Blocks.LIGHT_BLUE_TERRACOTTA).defaultBlockState());
                        put(top.below(), away < 1.5 ? Blocks.WATER.defaultBlockState() : Blocks.YELLOW_TERRACOTTA.defaultBlockState());
                        put(top, Blocks.WATER.defaultBlockState());
                    } else {
                        put(top, (away < POOL_RADIUS + 0.7 ? Blocks.ORANGE_TERRACOTTA : Blocks.CALCITE).defaultBlockState());
                    }
                }
            }
        }

        private void ribs() {
            SkeletonFeature.shape(random, Direction.Plane.HORIZONTAL.getRandomDirection(random)).forEach((offset, axis) -> {
                BlockPos pos = nest.offset(BlockPos.of(offset));
                if (Math.hypot(pos.getX() - nest.getX(), pos.getZ() - nest.getZ()) >= flat - 0.5 || pos.getY() > nest.getY() + 3) {
                    put(pos, Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis));
                }
            });
        }

        /** Sugar cane wherever the ground meets the water. */
        private void reeds() {
            for (int x = Math.max(box.minX(), nest.getX() - REACH); x <= Math.min(box.maxX(), nest.getX() + REACH); x++) {
                for (int z = Math.max(box.minZ(), nest.getZ() - REACH); z <= Math.min(box.maxZ(), nest.getZ() + REACH); z++) {
                    RandomSource dice = RandomSource.create(Mth.getSeed(z, nest.getY(), x));
                    BlockPos pos = new BlockPos(x, ground(x, z) + 1, z);
                    BlockState cane = Blocks.SUGAR_CANE.defaultBlockState();
                    if (Math.hypot(x - nest.getX(), z - nest.getZ()) > flat && dice.nextFloat() < 0.35F && isFree(level.getBlockState(pos)) && level.getFluidState(pos).isEmpty() && cane.canSurvive(level, pos)) {
                        for (int up = 1 + dice.nextInt(3); up > 0; up--) {
                            put(pos, cane);
                            pos = pos.above();
                        }
                    }
                }
            }
        }

        // ---- in a cave

        private void digOut() {
            for (BlockPos pos : BlockPos.betweenClosed(nest.offset(-2, 0, -2), nest.offset(2, 2, 2))) {
                if (Math.hypot(pos.getX() - nest.getX(), pos.getZ() - nest.getZ()) <= flat - 0.5) {
                    put(pos, Blocks.AIR.defaultBlockState());
                    if (pos.getY() == nest.getY() && box.isInside(pos) && !level.getBlockState(pos.below()).isFaceSturdy(level, pos.below(), Direction.UP)) {
                        put(pos.below(), Blocks.STONE.defaultBlockState());
                    }
                }
            }
        }

        /** Webs on the walls, the floor and the ceiling. */
        private void spin() {
            int reach = Mth.ceil(WEB_REACH);
            for (BlockPos pos : BlockPos.betweenClosed(nest.offset(-reach, -3, -reach), nest.offset(reach, 5, reach))) {
                boolean web = RandomSource.create(Mth.getSeed(pos)).nextFloat() < WEB_CHANCE;
                double away = Math.sqrt(pos.distSqr(nest));
                if (web && away > flat && away <= WEB_REACH && box.isInside(pos) && level.getBlockState(pos).isAir() && touchesRock(pos)) {
                    put(pos, Blocks.COBWEB.defaultBlockState());
                }
            }
        }

        private boolean touchesRock(BlockPos pos) {
            for (Direction side : Direction.values()) {
                if (level.getBlockState(pos.relative(side)).blocksMotion()) {
                    return true;
                }
            }
            return false;
        }

        private static boolean isFree(BlockState state) {
            return ChunkPart.isFree(state);
        }

        private int ground(int x, int z) {
            return part.ground(x, z);
        }

        private void put(BlockPos pos, BlockState state) {
            part.put(pos, state);
        }
    }
}
