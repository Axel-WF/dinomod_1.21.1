package net.axelwf.dinomod.world;

import it.unimi.dsi.fastutil.longs.Long2IntMap;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongArrayFIFOQueue;
import it.unimi.dsi.fastutil.longs.LongArrayList;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import it.unimi.dsi.fastutil.objects.Object2IntOpenHashMap;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.function.Supplier;
import net.axelwf.dinomod.entity.FallingTreeEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.RotatedPillarBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import org.jetbrains.annotations.Nullable;

/**
 * A giant tree that nothing holds anymore. First its blocks disappear behind a {@link FallingTreeEntity} that looks the same, then that tips
 * over, and then its logs lie on the ground in the same shape.
 */
final class FallingTree {
    /** Until everybody sees the copy. */
    private static final int HEAD_START = 12;
    /** The copy stays this long after the logs are there, because it takes a moment until everybody sees them. */
    private static final int GOODBYE = 6;
    /** A tall one takes longer, as in nature. */
    private static final double TICKS_PER_ROOT_OF_HEIGHT = 8.0;
    private static final int CREAK_INTERVAL = 9;
    /** All 26 places around a block, from the top down. A trunk gets thinner, so the walls of a room in it often only touch at their edges. */
    private static final BlockPos[] AROUND = BlockPos.betweenClosedStream(-1, -1, -1, 1, 1, 1).map(BlockPos::immutable).filter(way -> !way.equals(BlockPos.ZERO))
        .sorted(Comparator.<BlockPos>comparingInt(BlockPos::getY).reversed()).toArray(BlockPos[]::new);
    /** Layers at the lower end of the trunk that may be cut unevenly. */
    private static final int RAGGED = 4;
    /** How far above the last cut a log that is not upright may still be a root. */
    private static final int ROOTS = 3;
    /** No trunk goes further from where it is chopped. */
    private static final int WIDEST_TRUNK = 11;
    /** Upright logs further away from the middle belong to other trees. */
    private static final int TRUNK_REACH = 7;
    private static final int BRANCH_REACH = 16;
    /** Fewer leaves are no tree, but maybe a bush next to somebody's walls. */
    private static final int MIN_LEAVES = 32;
    /** The ground it lands on may be this much higher or lower than the cut. */
    private static final int HIGHER = 12;
    private static final int LOWER = 30;
    /** Layers above the cut that may still belong to the thick foot of the trunk. */
    private static final int FOOT = 7;
    /** How far to the sides the ground is looked at. */
    private static final int LANE = 2;
    /** Blocks up per block of length. On anything steeper it stays in the air at one end. */
    private static final double STEEPEST = 0.5;
    /** It lies level if its ends would differ by less than this. */
    private static final double LEVEL = 5.0;
    /** This share of its length lies on the ground or above it. Bumps and walls that are shorter than the rest stick into the trunk instead of lifting it. */
    private static final double TOUCHING = 0.85;
    /** Into how many piles its leaves fall. */
    private static final int PILES = 16;

    private final ServerLevel level;
    private final Block wood;
    /** The middle of the trunk where it was cut. */
    private final BlockPos cut;
    private final Direction direction;
    /** How far the stump goes in that direction. */
    private final int stump;
    /** From the top down. */
    private final List<BlockPos> blocks;
    private final int height;
    /** How far it slides, so that it does not lie on the foot of its stump. */
    private final int slide;
    /** For each layer above the cut, how high its lowest side will lie. All of them are on a straight line. */
    private final int[] rest;
    private final int duration;
    private final FallingTreeEntity copy;
    /** Logs that are gone and have not landed yet. */
    private final List<Log> logs = new ArrayList<>();
    private final Object2IntMap<Item> drops = new Object2IntOpenHashMap<>();
    private int age;
    /** Logs that found no place to lie. */
    private int spare;

    private FallingTree(ServerLevel level, Block wood, BlockPos cut, Direction direction, int stump, List<BlockPos> blocks) {
        this.level = level;
        this.wood = wood;
        this.cut = cut;
        this.direction = direction;
        this.stump = stump;
        this.blocks = blocks;
        height = blocks.getFirst().getY() - cut.getY();
        slide = findSlide();
        Long2ObjectMap<BlockState> states = new Long2ObjectOpenHashMap<>();
        // How far each layer of the trunk goes in the direction it falls. That side will be at the bottom.
        int[] bottom = new int[height + 1];
        for (BlockPos pos : blocks) {
            BlockState state = level.getBlockState(pos);
            states.put(pos.asLong(), state);
            if (isUpright(state, wood)) {
                int layer = pos.getY() - cut.getY();
                bottom[layer] = Math.max(bottom[layer], along(pos.subtract(cut), direction));
            }
        }
        rest = findRest(bottom);
        duration = (int) Math.round(Math.sqrt(height) * TICKS_PER_ROOT_OF_HEIGHT);
        double slope = Math.toDegrees(Math.atan2(rest[height] - rest[0], height));
        copy = new FallingTreeEntity(level, states, direction, duration, (float) (90.0 - slope), cut.getY() + 1 - rest[0], slide);
        Vec3 edge = Vec3.atBottomCenterOf(cut.above()).relative(direction, stump + 0.5);
        copy.setPos(edge);
        level.addFreshEntity(copy);
        playSound(cut, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.5F);
    }

    /**
     * @param chopped where a log was until just now
     * @param from where it was chopped from. It falls the other way
     * @return null if this is no giant, or if anything still connects it to the ground
     */
    static @Nullable FallingTree cut(ServerLevel level, BlockPos chopped, Block wood, Vec3 from) {
        LongSet standing = new LongOpenHashSet();
        for (BlockPos way : AROUND) {
            BlockPos start = chopped.offset(way);
            if (standing.contains(start.asLong()) || !level.getBlockState(start).is(wood)) {
                continue;
            }
            LongSet part = new LongOpenHashSet();
            if (isHeld(level, start, chopped, wood, part)) {
                standing.addAll(part);
            } else if (isThick(part)) {
                return fell(level, part, wood, from);
            }
        }
        return null;
    }

    /**
     * Whether there is a way to the ground, or to anything solid that somebody put under it.
     *
     * @param part gets all logs on the way, or all that are connected if there is no way
     */
    private static boolean isHeld(ServerLevel level, BlockPos start, BlockPos chopped, Block wood, LongSet part) {
        LongArrayList open = new LongArrayList();
        part.add(start.asLong());
        open.add(start.asLong());
        while (!open.isEmpty()) {
            BlockPos log = BlockPos.of(open.removeLong(open.size() - 1));
            // The last one is looked at first, so the search goes down where it can.
            for (BlockPos way : AROUND) {
                BlockPos pos = log.offset(way);
                if (part.contains(pos.asLong())) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                // Roots hold it, but branches may only lean on another tree.
                if (state.is(wood) && (isUpright(state, wood) || pos.getY() <= chopped.getY() + ROOTS)) {
                    if (Math.hypot(pos.getX() - chopped.getX(), pos.getZ() - chopped.getZ()) <= WIDEST_TRUNK) {
                        part.add(pos.asLong());
                        open.add(pos.asLong());
                    }
                } else if (way.equals(BlockPos.ZERO.below()) && !state.is(wood) && !state.is(BlockTags.LEAVES) && state.blocksMotion()) {
                    return true;
                }
            }
        }
        return false;
    }

    /** Walls and vanilla's trees have no place with logs all around it. */
    private static boolean isThick(LongSet logs) {
        return logs.longStream().anyMatch(log -> {
            BlockPos middle = BlockPos.of(log);
            return BlockPos.betweenClosedStream(middle.offset(-1, 0, -1), middle.offset(1, 0, 1)).allMatch(pos -> logs.contains(pos.asLong()));
        });
    }

    private static @Nullable FallingTree fell(ServerLevel level, LongSet trunk, Block wood, Vec3 from) {
        int lowest = trunk.longStream().mapToInt(BlockPos::getY).min().orElseThrow();
        // The cut may be ragged, and that would move the middle.
        List<BlockPos> whole = trunk.longStream().filter(log -> BlockPos.getY(log) >= lowest + RAGGED && BlockPos.getY(log) < lowest + 2 * RAGGED).mapToObj(BlockPos::of).toList();
        if (whole.isEmpty()) {
            return null;
        }
        double x = whole.stream().mapToInt(BlockPos::getX).average().orElseThrow();
        double z = whole.stream().mapToInt(BlockPos::getZ).average().orElseThrow();
        BlockPos middle = new BlockPos((int) Math.round(x), lowest - 1, (int) Math.round(z));
        LongSet logs = findLogs(level, trunk, middle, wood);
        List<BlockPos> blocks = findLeaves(level, logs);
        if (blocks.size() < MIN_LEAVES) {
            return null;
        }
        logs.forEach(log -> blocks.add(BlockPos.of(log)));
        blocks.sort(Comparator.<BlockPos>comparingInt(BlockPos::getY).reversed());
        Direction direction = Direction.getNearest(x + 0.5 - from.x, 0.0, z + 0.5 - from.z);
        int stump = trunk.longStream().filter(log -> BlockPos.getY(log) < lowest + RAGGED).mapToInt(log -> along(BlockPos.of(log).subtract(middle), direction)).max().orElseThrow();
        return new FallingTree(level, wood, middle, direction, Math.max(stump, 0), blocks);
    }

    /** The trunk with its branches, but without the stump and the trees next to it. */
    private static LongSet findLogs(ServerLevel level, LongSet trunk, BlockPos middle, Block wood) {
        LongSet logs = new LongOpenHashSet(trunk);
        LongSet others = new LongOpenHashSet();
        LongArrayFIFOQueue open = new LongArrayFIFOQueue(trunk.size());
        trunk.forEach(open::enqueue);
        while (!open.isEmpty()) {
            BlockPos log = BlockPos.of(open.dequeueLong());
            for (BlockPos pos : BlockPos.betweenClosed(log.offset(-1, -1, -1), log.offset(1, 1, 1))) {
                double distance = Math.hypot(pos.getX() - middle.getX(), pos.getZ() - middle.getZ());
                if (pos.getY() <= middle.getY() || distance > BRANCH_REACH || logs.contains(pos.asLong())) {
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                if (state.is(wood) && (distance <= TRUNK_REACH || !isUpright(state, wood))) {
                    logs.add(pos.asLong());
                    open.enqueue(pos.asLong());
                } else if (state.is(wood)) {
                    others.add(BlockPos.asLong(pos.getX(), 0, pos.getZ()));
                }
            }
        }
        // Where their branches touch, each keeps those that are closer to its own trunk.
        logs.removeIf(log -> !trunk.contains(log) && others.longStream().anyMatch(other -> across(log, other) < across(log, middle.asLong())));
        return logs;
    }

    /** From side to side, without the height. */
    private static double across(long one, long other) {
        return Math.hypot(BlockPos.getX(one) - BlockPos.getX(other), BlockPos.getZ(one) - BlockPos.getZ(other));
    }

    /** Leaves that no other log is closer to. */
    private static List<BlockPos> findLeaves(ServerLevel level, LongSet logs) {
        List<BlockPos> leaves = new ArrayList<>();
        Long2IntMap distances = new Long2IntOpenHashMap();
        LongArrayFIFOQueue open = new LongArrayFIFOQueue();
        logs.forEach(log -> {
            distances.put(log, 0);
            open.enqueue(log);
        });
        while (!open.isEmpty()) {
            long from = open.dequeueLong();
            int distance = distances.get(from) + 1;
            for (Direction side : Direction.values()) {
                long place = BlockPos.offset(from, side);
                if (distances.containsKey(place)) {
                    continue;
                }
                BlockPos pos = BlockPos.of(place);
                BlockState state = level.getBlockState(pos);
                if (distance < LeavesBlock.DECAY_DISTANCE && isGrownLeaf(state) && state.getValue(LeavesBlock.DISTANCE) == distance) {
                    distances.put(place, distance);
                    open.enqueue(place);
                    leaves.add(pos);
                }
            }
        }
        return leaves;
    }

    boolean isIn(ServerLevel level) {
        return this.level == level;
    }

    boolean isAt(ServerLevel level, BlockPos pos) {
        return isIn(level) && Math.hypot(pos.getX() - cut.getX(), pos.getZ() - cut.getZ()) <= BRANCH_REACH;
    }

    /** @return whether there is more to come */
    boolean tick() {
        age++;
        if (age == HEAD_START) {
            blocks.forEach(this::remove);
        }
        int landing = FallingTreeEntity.CREAK + duration;
        if (age < landing) {
            if (age % CREAK_INTERVAL == 0) {
                playSound(cut, SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.4F + 0.2F * level.random.nextFloat());
            }
            return true;
        }
        if (age == landing) {
            // From the bottom up, so that broken branches do not take the place of the trunk.
            logs.sort(Comparator.comparingInt(log -> -along(log.pos, direction)));
            logs.forEach(this::land);
            crash();
        }
        if (age < landing + GOODBYE) {
            return true;
        }
        copy.discard();
        drop(wood.asItem(), spare, spare, () -> cut.above());
        return false;
    }

    private void remove(BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        // Somebody may have been quicker.
        if (state.is(wood)) {
            logs.add(new Log(pos, state));
        } else if (isGrownLeaf(state)) {
            drops.mergeInt(state.getBlock().asItem(), 1, Integer::sum);
            Block.getDrops(state, level, pos, null).forEach(stack -> drops.mergeInt(stack.getItem(), stack.getCount(), Integer::sum));
        } else {
            return;
        }
        level.removeBlock(pos, false);
    }

    /** Its leaves are torn off. */
    private void crash() {
        for (int layer = 1; layer <= height; layer += 3) {
            BlockPos place = at(layer, 0, 1);
            boolean crown = layer > height / 3;
            ParticleOptions particle = crown && !drops.isEmpty() ? new BlockParticleOption(ParticleTypes.BLOCK, leaf()) : new BlockParticleOption(ParticleTypes.BLOCK, wood.defaultBlockState());
            for (ServerPlayer player : level.players()) {
                level.sendParticles(player, particle, true, place.getX() + 0.5, place.getY() + 1.0, place.getZ() + 0.5, crown ? 60 : 25, 2.5, 1.2, 2.5, 0.2);
                level.sendParticles(player, ParticleTypes.CAMPFIRE_COSY_SMOKE, true, place.getX() + 0.5, place.getY(), place.getZ() + 0.5, 4, 2.5, 0.2, 2.5, 0.02);
            }
            if (layer % 12 == 1) {
                level.playSound(null, place, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.BLOCKS, 3.0F, 0.5F);
                playSound(place, SoundEvents.ZOMBIE_BREAK_WOODEN_DOOR, 0.4F);
            }
        }
        drops.forEach((item, count) -> drop(item, count, Mth.positiveCeilDiv(count, PILES), () -> {
            int side = level.random.nextIntBetweenInclusive(2, 6);
            BlockPos place = at(level.random.nextIntBetweenInclusive(Math.max(height * 2 / 5, 1), height), level.random.nextBoolean() ? side : -side, 1);
            BlockPos ground = findGround(place, false);
            return ground == null ? place : ground;
        }));
    }

    private BlockState leaf() {
        return drops.keySet().stream().map(Block::byItem).map(Block::defaultBlockState).filter(state -> state.is(BlockTags.LEAVES)).findFirst().orElse(wood.defaultBlockState());
    }

    private void drop(Item item, int count, int most, Supplier<BlockPos> place) {
        int size = Math.min(most, item.getDefaultMaxStackSize());
        for (int left = count; left > 0; left -= size) {
            Block.popResource(level, place.get(), new ItemStack(item, Math.min(left, size)));
        }
    }

    private void playSound(BlockPos pos, SoundEvent sound, float pitch) {
        level.playSound(null, pos, sound, SoundSource.BLOCKS, 4.0F, pitch);
    }

    /** @param up from the lowest side of the trunk */
    private BlockPos at(int layer, int side, int up) {
        return cut.relative(direction, stump + slide + layer).relative(direction.getClockWise(), side).atY(rest[layer] + up);
    }

    /** What was high up lies far away. */
    private void land(Log log) {
        BlockPos way = log.pos.subtract(cut);
        int side = along(way, direction.getClockWise());
        BlockPos place = at(way.getY(), side, stump - along(way, direction));
        // Branches on the lower side break, and lie wherever there is room.
        if (!isUpright(log.state, wood) && !isCrushed(level.getBlockState(place))) {
            place = findGround(place, false);
        }
        Direction.Axis axis = log.state.getValue(RotatedPillarBlock.AXIS);
        BlockState lying = log.state.setValue(RotatedPillarBlock.AXIS, axis == Direction.Axis.Y ? direction.getAxis() : axis);
        if (place == null || !level.isLoaded(place) || !isCrushed(level.getBlockState(place)) || !level.isUnobstructed(lying, place, CollisionContext.empty())) {
            spare++;
        } else {
            level.setBlockAndUpdate(place, lying);
        }
    }

    /** The stump gets wider towards the ground, and has roots. */
    private int findSlide() {
        int reach = stump;
        for (int out = stump + 1; out <= BRANCH_REACH; out++) {
            for (int side = -LANE; side <= LANE; side++) {
                BlockPos.MutableBlockPos pos = cut.relative(direction, out).relative(direction.getClockWise(), side).mutable();
                for (int down = 0; down <= LOWER && !level.getBlockState(pos).is(BlockTags.DIRT); down++, pos.move(Direction.DOWN)) {
                    if (level.getBlockState(pos).is(wood)) {
                        reach = out;
                    }
                }
            }
        }
        return reach - stump;
    }

    /** A straight line that follows the slope of the ground. It lies on the high places on its way and leaves hollows open. */
    private int[] findRest(int[] bottom) {
        int[] ground = new int[height + 1];
        double layers = 0.0;
        double grounds = 0.0;
        int known = 0;
        for (int layer = 0; layer <= height; layer++) {
            ground[layer] = Integer.MIN_VALUE;
            for (int side = -LANE; side <= LANE; side += LANE) {
                BlockPos place = findGround(cut.relative(direction, stump + slide + layer).relative(direction.getClockWise(), side), true);
                // Otherwise something high is in the way there.
                if (place != null) {
                    ground[layer] = Math.max(ground[layer], place.getY());
                }
            }
            if (ground[layer] != Integer.MIN_VALUE) {
                known++;
                layers += layer;
                grounds += ground[layer];
            }
        }
        int[] rest = new int[height + 1];
        if (known == 0) {
            Arrays.fill(rest, cut.getY());
            return rest;
        }
        double middle = layers / known;
        double average = grounds / known;
        double together = 0.0;
        double spread = 0.0;
        for (int layer = 0; layer <= height; layer++) {
            if (ground[layer] != Integer.MIN_VALUE) {
                together += (layer - middle) * (ground[layer] - average);
                spread += (layer - middle) * (layer - middle);
            }
        }
        double slope = spread == 0.0 ? 0.0 : Math.clamp(together / spread, -STEEPEST, STEEPEST);
        if (Math.abs(slope * height) < LEVEL) {
            slope = 0.0;
        }
        // Its foot is thicker and sinks into the ground. Otherwise it would hold up all of the rest.
        double[] lifts = new double[height + 1];
        int count = 0;
        for (int layer = Math.min(FOOT, height); layer <= height; layer++) {
            if (ground[layer] != Integer.MIN_VALUE) {
                // The upper part is thinner still, so it does not touch the ground that early.
                lifts[count++] = ground[layer] - (stump - bottom[layer]) - average - slope * (layer - middle);
            }
        }
        Arrays.sort(lifts, 0, count);
        double lift = count == 0 ? 0.0 : lifts[(int) ((count - 1) * TOUCHING)];
        for (int layer = 0; layer <= height; layer++) {
            rest[layer] = (int) Math.ceil(average + slope * (layer - middle) + lift - 0.01);
        }
        return rest;
    }

    /**
     * Below the leaves of other trees.
     *
     * @param throughWood whether it looks for the ground below other trees, or for a place on top of what lies there
     */
    private @Nullable BlockPos findGround(BlockPos column, boolean throughWood) {
        BlockPos.MutableBlockPos pos = column.above(HIGHER).mutable();
        if (!level.isLoaded(pos) || !isOpen(level.getBlockState(pos), throughWood)) {
            return null;
        }
        for (int y = 0; y < HIGHER + LOWER; y++) {
            BlockState below = level.getBlockState(pos.move(Direction.DOWN));
            if (!isOpen(below, throughWood)) {
                // It would stay on top of a trunk like a hat.
                boolean trunk = below.is(BlockTags.LOGS) && below.hasProperty(RotatedPillarBlock.AXIS) && below.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y;
                return trunk ? null : pos.above();
            }
        }
        return null;
    }

    private static boolean isOpen(BlockState state, boolean throughWood) {
        return isCrushed(state) || throughWood && state.is(BlockTags.LOGS);
    }

    private static boolean isCrushed(BlockState state) {
        return state.canBeReplaced() && state.getFluidState().isEmpty() || isGrownLeaf(state) || state.is(BlockTags.SMALL_FLOWERS)
            || state.is(Blocks.MOSS_CARPET) || state.is(Blocks.BROWN_MUSHROOM) || state.is(Blocks.RED_MUSHROOM);
    }

    private static int along(BlockPos way, Direction direction) {
        return way.getX() * direction.getStepX() + way.getZ() * direction.getStepZ();
    }

    static boolean isUpright(BlockState state, Block wood) {
        return state.is(wood) && state.hasProperty(RotatedPillarBlock.AXIS) && state.getValue(RotatedPillarBlock.AXIS) == Direction.Axis.Y;
    }

    private static boolean isGrownLeaf(BlockState state) {
        return state.is(BlockTags.LEAVES) && state.hasProperty(LeavesBlock.PERSISTENT) && !state.getValue(LeavesBlock.PERSISTENT);
    }

    private record Log(BlockPos pos, BlockState state) {
    }
}
