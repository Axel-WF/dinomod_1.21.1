package net.axelwf.dinomod.fossil;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleFunction;
import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.nest.NestScenery;
import net.axelwf.dinomod.world.ChunkPart;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.PointedDripstoneBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.StairBlock;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DripstoneThickness;
import net.minecraft.world.level.block.state.properties.Half;
import net.minecraft.world.level.block.state.properties.SlabType;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.phys.Vec3;

/**
 * Everything a dig site is made of. Its own coordinates are blocks from the middle: x down the slope, z to the right of that, and y from the highest
 * block of the ground, which it only guesses from the slope.
 */
final class DigPlan {
    private static final ResourceKey<LootTable> FINDS = table("dig_site");
    private static final int FEWEST = 4;
    private static final int MOST = 6;
    /** How far from the middle one may dig, in blocks. */
    private static final int DIGGING_REACH = 8;
    /** Free of bones above the ground, so that one gets there with a brush. */
    private static final int ROOM = 2;
    /** Steps along a bone, so close that it has no gaps. */
    private static final int STEPS = 120;
    /** Its round ends are above and below, where one does not see them. On top it turns into something smooth. */
    private static final BlockState SKULL = bone(Direction.Axis.Y);
    private static final BlockState KNOB = Blocks.SMOOTH_QUARTZ_SLAB.defaultBlockState();
    /** How high and low it looks for the floor of a cave. */
    private static final int CAVE_UP = 3;
    private static final int CAVE_DOWN = 5;

    final RandomSource random;
    final NestScenery scenery;
    private final DigLand land;
    private final BlockPos middle;
    private final int salt;
    private final int seaLevel;
    private final Direction way;
    /** 1, or -1 if everything is the other way round. */
    private final int mirror;
    /** By how much one side is deeper in the ground than the other. */
    private final double tilt;
    /** Which of the two looks of its land it has. */
    final boolean other;
    private final double fall;
    /** Height of the ground below the middle. */
    private final int floor;
    /** By place, in the order in which they are put down. */
    private final Long2ObjectMap<BlockState> things = new Long2ObjectLinkedOpenHashMap<>();
    private final List<Vec3> heaps = new ArrayList<>();
    /** The columns with something to brush. The first one always has a fossil. */
    private final List<ChunkPos> digging = new ArrayList<>();

    DigPlan(DigLand land, BlockPos middle, Direction way, float fall, int seaLevel, Holder<Biome> biome) {
        this.land = land;
        this.middle = middle;
        this.random = RandomSource.create(middle.asLong());
        this.scenery = NestScenery.of(biome);
        this.salt = middle.getY() * 8;
        this.seaLevel = seaLevel;
        this.way = way;
        this.mirror = random.nextBoolean() ? 1 : -1;
        this.other = random.nextBoolean();
        this.tilt = land.tilt() * (0.6 + 0.4 * random.nextDouble());
        this.floor = land.floor(middle.getY() - 1, seaLevel);
        this.fall = land.followsSlope() ? fall : 0.0;
        land.furnish(this);
        things.replaceAll((at, state) -> state == SKULL && !things.containsKey(BlockPos.of(at).above().asLong()) ? Blocks.SMOOTH_QUARTZ.defaultBlockState() : state);
        chooseDigging();
    }

    private static ResourceKey<LootTable> table(String name) {
        return ResourceKey.create(Registries.LOOT_TABLE, DinoMod.id("archaeology/" + name));
    }

    // ---- planning, the same for every chunk

    private double x(int blockX, int blockZ) {
        return (blockX - middle.getX()) * way.getStepX() + (blockZ - middle.getZ()) * way.getStepZ();
    }

    private double z(int blockX, int blockZ) {
        return ((blockZ - middle.getZ()) * way.getStepX() - (blockX - middle.getX()) * way.getStepZ()) * mirror;
    }

    private BlockPos place(double x, double y, double z) {
        double side = z * mirror;
        return BlockPos.containing(middle.getX() + x * way.getStepX() - side * way.getStepZ() + 0.5, floor - fall * x - tilt * z + y + 0.5, middle.getZ() + x * way.getStepZ() + side * way.getStepX() + 0.5);
    }

    /** What is put down last stays. */
    void put(double x, double y, double z, BlockState state) {
        things.put(place(x, y, z).asLong(), state);
    }

    /** A piece of a skull. */
    void bone(double x, double y, double z) {
        put(x, y, z, SKULL);
    }

    /** The dark inside of a skull, behind an eye. */
    void socket(double x, double y, double z) {
        put(x, y, z, Blocks.BLACKSTONE.defaultBlockState());
    }

    /**
     * Half a block, cut off at an edge.
     *
     * @param high the side that is whole, as seen on a site that goes down to the east
     */
    void edge(double x, double y, double z, Direction high, Half half) {
        put(x, y, z, edge(turn(high), half));
    }

    private static BlockState edge(Direction high, Half half) {
        return Blocks.SMOOTH_QUARTZ_STAIRS.defaultBlockState().setValue(StairBlock.FACING, high).setValue(StairBlock.HALF, half);
    }

    private Direction turn(Direction side) {
        return switch (side) {
            case EAST -> way;
            case WEST -> way.getOpposite();
            case SOUTH -> mirror > 0 ? way.getClockWise() : way.getCounterClockWise();
            case NORTH -> mirror > 0 ? way.getCounterClockWise() : way.getClockWise();
            default -> side;
        };
    }

    /** Hangs from something, or stands on it. */
    private void tooth(BlockPos root, int length, Direction points) {
        for (int i = 0; i < length; i++) {
            things.put(root.relative(points, i).asLong(), Blocks.POINTED_DRIPSTONE.defaultBlockState().setValue(PointedDripstoneBlock.TIP_DIRECTION, points)
                .setValue(PointedDripstoneBlock.THICKNESS, i == length - 1 ? DripstoneThickness.TIP : DripstoneThickness.FRUSTUM));
        }
    }

    /**
     * A bone that bends towards all points between its ends.
     *
     * @param whole how much of it is left. Only a whole one is pointed
     */
    List<BlockPos> bend(double whole, Vec3... points) {
        return trace(whole, whole == 1.0, t -> {
            Vec3[] line = points.clone();
            for (int left = line.length - 1; left > 0; left--) {
                for (int i = 0; i < left; i++) {
                    line[i] = line[i].lerp(line[i + 1], t);
                }
            }
            return line[0];
        });
    }

    /** Half a circle of bone, from one side to the other. The angle goes from 0 to pi. */
    List<BlockPos> arch(DoubleFunction<Vec3> shape) {
        return trace(1.0, false, t -> shape.apply(Math.PI * t));
    }

    private List<BlockPos> trace(double whole, boolean pointed, DoubleFunction<Vec3> shape) {
        List<BlockPos> cells = new ArrayList<>();
        for (int step = 0; step <= STEPS * whole; step++) {
            Vec3 point = shape.apply((double) step / STEPS);
            BlockPos pos = place(point.x, point.y, point.z);
            if (cells.isEmpty() || !pos.equals(cells.getLast())) {
                cells.add(pos);
            }
        }
        lay(cells, pointed);
        return cells;
    }

    /** Bone blocks show their round ends only where a bone really ends, so every step to the side is an edge. */
    private void lay(List<BlockPos> cells, boolean pointed) {
        int last = cells.size() - 1;
        for (int i = 0; i <= last; i++) {
            BlockPos pos = cells.get(i);
            Direction back = i == 0 ? null : side(pos, cells.get(i - 1));
            Direction on = i == last ? null : side(pos, cells.get(i + 1));
            BlockState state;
            if (i == last && pointed && back != null) {
                state = back.getAxis().isVertical() ? edge(leaning(cells), back == Direction.DOWN ? Half.BOTTOM : Half.TOP) : KNOB.setValue(SlabBlock.TYPE, SlabType.TOP);
            } else if (back != null && on != null && back.getAxis().isVertical() != on.getAxis().isVertical()) {
                Direction up = back.getAxis().isVertical() ? back : on;
                state = edge(up == back ? on : back, up == Direction.DOWN ? Half.BOTTOM : Half.TOP);
            } else if (back != null && on != null && back.getAxis() != on.getAxis()) {
                state = Blocks.SMOOTH_QUARTZ.defaultBlockState();
            } else {
                Direction along = on == null ? back : on;
                state = bone(along == null ? Direction.Axis.Y : along.getAxis());
            }
            things.put(pos.asLong(), state);
        }
    }

    /** Where a bone went last before it only went up or down. */
    private Direction leaning(List<BlockPos> cells) {
        for (int i = cells.size() - 1; i > 0; i--) {
            Direction side = side(cells.get(i - 1), cells.get(i));
            if (side.getAxis().isHorizontal()) {
                return side;
            }
        }
        return way;
    }

    /** To the next cell of a bone. It may also be diagonal, then the height counts. */
    private static Direction side(BlockPos from, BlockPos to) {
        int up = to.getY() - from.getY();
        return up != 0 ? up > 0 ? Direction.UP : Direction.DOWN : Direction.getNearest(to.getX() - from.getX(), 0.0, to.getZ() - from.getZ());
    }

    private static BlockState bone(Direction.Axis axis) {
        return Blocks.BONE_BLOCK.defaultBlockState().setValue(RotatedPillarBlock.AXIS, axis);
    }

    Direction.Axis along() {
        return way.getAxis();
    }

    /**
     * Two ribs that go out of the ground and come back together at the top.
     *
     * @param wide from the middle to a rib where it is widest
     * @param deep where they start, below the ground
     */
    void ribs(double x, double wide, double high, double deep, double left, double right) {
        for (int side : new int[] {-1, 1}) {
            double whole = side < 0 ? left : right;
            if (whole > 0.0) {
                bend(whole, new Vec3(x, -deep, side), new Vec3(x, high * 0.2 - deep * 0.5, side * (2.0 * wide - 1.0)), new Vec3(x, high + 0.4, side * wide * 0.3));
            }
        }
    }

    /** A row of teeth on a jaw, the longest in front. Now and then one is missing. */
    void teeth(List<BlockPos> jaw, Direction points) {
        for (int i = 2; i < jaw.size() - 2; i++) {
            BlockPos root = jaw.get(i).relative(points);
            boolean front = Math.abs(2 * i - jaw.size()) < jaw.size() / 2;
            if (random.nextFloat() < 0.9F && !things.containsKey(root.asLong())) {
                tooth(root, front && i % 2 == 0 ? 2 : 1, points);
            }
        }
    }

    /** A spike on every other piece of a spine, smaller towards both ends. */
    void spikes(List<BlockPos> spine) {
        for (int i = 2; i < spine.size() - 1; i += 2) {
            BlockPos above = spine.get(i).above();
            double size = 1.0 - Math.abs(2.0 * i / (spine.size() - 1) - 1.0);
            if (things.containsKey(above.asLong())) {
                continue;
            }
            if (size > 0.35) {
                things.put(above.asLong(), Blocks.SMOOTH_QUARTZ.defaultBlockState());
                above = above.above();
            }
            if (size > 0.65 || size <= 0.35) {
                things.put(above.asLong(), KNOB);
            }
        }
    }

    /** The skull of a meat eater that looks down the slope: holes for the eyes below its brows, and a long snout. */
    void hunter(double x, double y, double z) {
        for (int side = -1; side <= 1; side++) {
            for (int out = 0; out <= 4; out++) {
                bone(x + out, y + 1.0, z + side);
            }
            bone(x, y + 2.0, z + side);
            bone(x + 2.0, y + 2.0, z + side);
            edge(x + 3.0, y + 2.0, z + side, Direction.WEST, Half.BOTTOM);
            edge(x, y + 3.0, z + side, Direction.EAST, Half.BOTTOM);
            edge(x + 1.0, y + 3.0, z + side, Direction.WEST, Half.BOTTOM);
        }
        socket(x + 1.0, y + 2.0, z);
        edge(x + 5.0, y + 1.0, z, Direction.WEST, Half.BOTTOM);
    }

    /** What the wind or the water has left against something, in blocks around that place. */
    void heap(double x, double z, double size) {
        heaps.add(new Vec3(x, size, z));
    }

    private double heaped(double x, double z) {
        double most = 0.0;
        for (Vec3 heap : heaps) {
            most = Math.max(most, 1.0 - (Mth.square(x - heap.x) + Mth.square(z - heap.z)) / (heap.y * heap.y));
        }
        return most;
    }

    /** Not where a bone is in the way, and not next to each other if there is room. */
    private void chooseDigging() {
        List<ChunkPos> free = new ArrayList<>();
        for (int x = middle.getX() - DIGGING_REACH; x <= middle.getX() + DIGGING_REACH; x++) {
            for (int z = middle.getZ() - DIGGING_REACH; z <= middle.getZ() + DIGGING_REACH; z++) {
                if (land.isDigging(x(x, z), z(x, z)) && hasRoom(x, z)) {
                    free.add(new ChunkPos(x, z));
                }
            }
        }
        Util.shuffle(free, random);
        int count = random.nextIntBetweenInclusive(FEWEST, MOST);
        for (double apart = 2.0; apart >= 0.0 && digging.size() < count; apart--) {
            for (ChunkPos column : free) {
                double least = apart;
                if (digging.size() < count && !digging.contains(column) && digging.stream().allMatch(other -> Math.hypot(other.x - column.x, other.z - column.z) > least)) {
                    digging.add(column);
                }
            }
        }
    }

    private boolean hasRoom(int x, int z) {
        int guess = (int) Math.round(floor - fall * x(x, z) - land.depth(x(x, z), z(x, z), 0.0));
        for (int y = guess - 1; y <= guess + ROOM + 1; y++) {
            if (things.containsKey(BlockPos.asLong(x, y, z))) {
                return false;
            }
        }
        return true;
    }

    /** From 0 to 1, in patches of this many blocks. */
    private float noise(int x, int z, int kind, int size) {
        return ChunkPart.noise(x, z, salt + kind, size);
    }

    // ---- building one chunk

    void build(ChunkPart part) {
        Long2IntMap heights = new Long2IntOpenHashMap();
        for (int x = Math.max(part.box().minX(), middle.getX() - DigSitePiece.REACH); x <= Math.min(part.box().maxX(), middle.getX() + DigSitePiece.REACH); x++) {
            for (int z = Math.max(part.box().minZ(), middle.getZ() - DigSitePiece.REACH); z <= Math.min(part.box().maxZ(), middle.getZ() + DigSitePiece.REACH); z++) {
                Integer height = land == DigLand.CAVE ? shapeCave(part, x, z) : shape(part, x, z);
                if (height != null) {
                    heights.put(ChunkPos.asLong(x, z), (int) height);
                }
            }
        }
        things.long2ObjectEntrySet().forEach(thing -> {
            BlockPos pos = BlockPos.of(thing.getLongKey());
            BlockState state = thing.getValue();
            boolean wet = part.box().isInside(pos) && state.hasProperty(BlockStateProperties.WATERLOGGED) && part.level().getFluidState(pos).is(FluidTags.WATER);
            part.put(pos, wet ? state.setValue(BlockStateProperties.WATERLOGGED, true) : state);
        });
        for (int i = 0; i < digging.size(); i++) {
            ChunkPos column = digging.get(i);
            long seed = random.nextLong();
            if (heights.containsKey(column.toLong())) {
                hide(part, new BlockPos(column.x, heights.get(column.toLong()), column.z), i == 0 ? table("fossil_" + land.getSerializedName()) : FINDS, seed);
            }
        }
    }

    /** Digs or fills one column. Returns the height of its highest block. */
    private Integer shape(ChunkPart part, int blockX, int blockZ) {
        double x = x(blockX, blockZ);
        double z = z(blockX, blockZ);
        int ground = part.ground(blockX, blockZ);
        BlockPos top = new BlockPos(blockX, ground, blockZ);
        BlockState surface = part.level().getBlockState(top);
        boolean wet = !part.level().getFluidState(top.above()).isEmpty();
        boolean digs = digging.contains(new ChunkPos(blockX, blockZ));
        if (wet && land != DigLand.SEA) {
            if (!digs) {
                return ground;
            }
            // Nobody has to dive for what is on the bank.
            int shore = Math.max(ground, seaLevel - 1);
            for (int y = ground + 1; y <= shore; y++) {
                part.put(top.atY(y), Blocks.GRAVEL.defaultBlockState());
            }
            return shore;
        }
        double ragged = 0.5 * noise(blockX, blockZ, 0, 3) + 0.2 * noise(blockX, blockZ, 1, 1) - 0.35;
        int height = land.height(ground, floor, x, z, ragged);
        double heaped = heaped(x, z);
        height += Math.max((int) Math.round(1.8 * heaped - ragged), 0);
        if (!wet) {
            // Or the water next to it would stand there like a wall.
            height = Math.max(height, Math.min(ground, seaLevel - 1));
        }
        BlockState empty = (wet ? Blocks.WATER : Blocks.AIR).defaultBlockState();
        for (int y = ground; y > height; y--) {
            part.put(top.atY(y), empty);
        }
        if (height < ground) {
            // Whatever grew there would float now.
            for (int up = 1; up <= 2 && !wet && ChunkPart.isFree(part.level().getBlockState(top.above(up))); up++) {
                part.put(top.above(up), empty);
            }
        }
        if (height > ground) {
            part.put(top, below(surface));
        }
        for (int y = land.showsLayers(x, z, ragged) ? floor + 1 : ground + 1; y <= height; y++) {
            BlockState inside = land.inside(y - floor, noise(blockX, y * 3 + blockZ, 2, 2));
            if (inside != null || y > ground) {
                part.put(top.atY(y), inside != null ? inside : y == height ? surface : below(surface));
            }
        }
        BlockState cover = land.cover(x, z, ragged, surface, 0.7F * noise(blockX, blockZ, 3, 2) + 0.3F * noise(blockX, blockZ, 4, 1));
        if (cover != null) {
            part.put(top.atY(height), heaped > 0.0 && height > ground ? land.heap(surface) : cover);
            support(part, top.atY(height - 1), surface);
        }
        return height;
    }

    private static BlockState below(BlockState surface) {
        return surface.is(BlockTags.DIRT) ? Blocks.DIRT.defaultBlockState() : surface;
    }

    /** Sand and gravel fall when nothing is below them. */
    private static void support(ChunkPart part, BlockPos pos, BlockState surface) {
        if (part.box().isInside(pos) && !part.level().getBlockState(pos).blocksMotion()) {
            part.put(pos, firm(surface));
        }
    }

    /** Not simply stone, because the game still puts veins of gravel into that later. */
    private static BlockState firm(BlockState surface) {
        return (surface.is(BlockTags.SAND) ? surface.is(Blocks.RED_SAND) ? Blocks.RED_SANDSTONE : Blocks.SANDSTONE : surface.is(BlockTags.DIRT) ? Blocks.DIRT : Blocks.COBBLESTONE).defaultBlockState();
    }

    /** The floor of a cave, with everything free that is close enough to dig. Null where there is a wall. */
    private Integer shapeCave(ChunkPart part, int blockX, int blockZ) {
        double away = Math.hypot(blockX - middle.getX(), blockZ - middle.getZ());
        BlockPos column = new BlockPos(blockX, floor, blockZ);
        if (away > DigLand.CAVE_REACH) {
            return null;
        }
        if (away <= DigLand.CAVE_ROOM) {
            for (int up = 1; up <= CAVE_UP; up++) {
                part.put(column.above(up), Blocks.AIR.defaultBlockState());
            }
            part.put(column.below(), Blocks.COBBLESTONE.defaultBlockState());
            part.put(column, Blocks.GRAVEL.defaultBlockState());
            return floor;
        }
        BlockPos.MutableBlockPos pos = column.above(CAVE_UP).mutable();
        if (!part.level().getBlockState(pos).isAir()) {
            return null;
        }
        while (part.level().getBlockState(pos).isAir() && pos.getY() > floor - CAVE_DOWN) {
            pos.move(Direction.DOWN);
        }
        if (!part.level().getBlockState(pos).blocksMotion()) {
            return null;
        }
        if (noise(blockX, blockZ, 0, 2) > 0.35F + 0.5F * (float) ((away - DigLand.CAVE_ROOM) / (DigLand.CAVE_REACH - DigLand.CAVE_ROOM))) {
            support(part, pos.below(), Blocks.STONE.defaultBlockState());
            part.put(pos.immutable(), Blocks.GRAVEL.defaultBlockState());
        }
        if (RandomSource.create(Mth.getSeed(pos)).nextFloat() < 0.08F) {
            part.put(pos.above(), Blocks.COBWEB.defaultBlockState());
        }
        return pos.getY();
    }

    /** Hides something to brush. It always lies on something solid, or it would fall and break. */
    private static void hide(ChunkPart part, BlockPos pos, ResourceKey<LootTable> finds, long seed) {
        BlockState surface = part.level().getBlockState(pos);
        boolean wet = !part.level().getFluidState(pos.above()).isEmpty();
        part.put(pos.below(), firm(surface));
        part.put(pos, (surface.is(BlockTags.SAND) ? Blocks.SUSPICIOUS_SAND : Blocks.SUSPICIOUS_GRAVEL).defaultBlockState());
        for (int up = 1; up <= ROOM; up++) {
            part.put(pos.above(up), (wet ? Blocks.WATER : Blocks.AIR).defaultBlockState());
        }
        if (part.box().isInside(pos) && part.level().getBlockEntity(pos) instanceof BrushableBlockEntity hidden) {
            hidden.setLootTable(finds, seed);
        }
    }
}
