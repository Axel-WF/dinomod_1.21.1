package net.axelwf.dinomod.entity;

import it.unimi.dsi.fastutil.longs.Long2LongMap;
import it.unimi.dsi.fastutil.longs.Long2LongOpenHashMap;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import net.axelwf.dinomod.entity.ai.TreeBreaker;
import net.minecraft.Util;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Ramming a trunk so hard that something falls out of the tree: what its leaves always drop when they break. The tree stays as it is, and has nothing
 * left for a while. {@link TreeBreaker} says what a tree is. Giant ones do not even notice.
 */
public final class Shaking {
    /** How long a tree needs until something hangs loose again. */
    private static final int REST_TICKS = 10 * 60 * 20;
    /** How often each leaf gets the chance to drop something. */
    private static final int ROLLS = 2;
    private static final int LEAF_DISTANCE = 4;
    /** How many of them, or a big oak would be a farm. */
    private static final int MOST_LEAVES = 80;
    private static final int RUSTLING = 40;
    /** How much closer and further away than usual a trunk may be, in blocks at scale 1. It steps back or up to it while it swings. */
    private static final double CLOSER = 3.0;
    private static final double FURTHER = 2.0;
    /** How far beside the middle, and how much higher or lower than its feet, in blocks. */
    private static final double ASIDE = 1.0;
    private static final int LOWEST = -1;
    private static final int HIGHEST = 2;
    private static final double STEP = 0.2;
    /** Until when each tree rests, by its lowest log. Forgotten when the world closes. */
    private static final Map<ServerLevel, Long2LongMap> RESTING = new WeakHashMap<>();

    private final DinosaurEntity dinosaur;
    private final @Nullable Shake shake;

    Shaking(DinosaurEntity dinosaur, @Nullable Shake shake) {
        this.dinosaur = dinosaur;
        this.shake = shake;
    }

    public boolean isAble() {
        return shake != null && dinosaur.growth().hasReached(shake.action().from());
    }

    private boolean isActive() {
        return shake != null && dinosaur.action() == shake.action();
    }

    /** Rams the tree in this direction, if there is one. */
    public boolean start(Vec3 direction) {
        return isAble() && trunk(direction) != null && dinosaur.perform(shake.action());
    }

    /** Runs on the server. */
    void tick() {
        if (isActive() && dinosaur.actionTicks() == shake.tick()) {
            strike();
        }
    }

    /** Hits the trunk in front of it, also by accident. */
    void strike() {
        BlockPos trunk = shake == null ? null : trunk(dinosaur.forward());
        if (trunk != null) {
            shake((ServerLevel) dinosaur.level(), dinosaur.trees().tree(dinosaur.level(), trunk));
        }
    }

    /** While it swings it gets to where its head meets the trunk. On the side that moves it. */
    Vec3 step() {
        BlockPos trunk = isActive() && dinosaur.actionTicks() < shake.tick() ? trunk(dinosaur.forward()) : null;
        return trunk == null ? Vec3.ZERO : dinosaur.forward().scale(Mth.clamp(ahead(trunk, dinosaur.forward()) - shake.reach() * dinosaur.getScale(), -STEP, STEP));
    }

    private double ahead(BlockPos block, Vec3 direction) {
        return Vec3.atBottomCenterOf(block).subtract(dinosaur.position()).dot(direction);
    }

    /** The closest log of a tree in this direction that its head can get to, or null. */
    private @Nullable BlockPos trunk(Vec3 direction) {
        double scale = dinosaur.getScale();
        Vec3 near = dinosaur.position().add(direction.scale((shake.reach() - CLOSER) * scale));
        Vec3 far = dinosaur.position().add(direction.scale((shake.reach() + FURTHER) * scale));
        Vec3 right = new Vec3(-direction.z, 0.0, direction.x);
        return BlockPos.betweenClosedStream(BlockPos.containing(Math.min(near.x, far.x) - ASIDE, dinosaur.getY() + LOWEST, Math.min(near.z, far.z) - ASIDE),
                BlockPos.containing(Math.max(near.x, far.x) + ASIDE, dinosaur.getY() + HIGHEST, Math.max(near.z, far.z) + ASIDE))
            .filter(pos -> Math.abs(Vec3.atBottomCenterOf(pos).subtract(dinosaur.position()).dot(right)) <= ASIDE && ahead(pos, direction) >= (shake.reach() - CLOSER) * scale)
            .map(BlockPos::immutable).sorted(Comparator.comparingDouble(pos -> ahead(pos, direction)))
            .filter(pos -> !dinosaur.trees().tree(dinosaur.level(), pos).isEmpty()).findFirst().orElse(null);
    }

    /** Whether something would fall out of the tree with this log. */
    public boolean isWorthIt(BlockPos log) {
        List<BlockPos> logs = dinosaur.trees().tree(dinosaur.level(), log);
        return !logs.isEmpty() && dinosaur.level() instanceof ServerLevel level && mayTake(level) && level.getGameTime() >= resting(level).get(foot(logs));
    }

    private static boolean mayTake(ServerLevel level) {
        return level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    private static Long2LongMap resting(ServerLevel level) {
        return RESTING.computeIfAbsent(level, any -> new Long2LongOpenHashMap());
    }

    private static long foot(List<BlockPos> logs) {
        return logs.stream().min(Comparator.<BlockPos>comparingInt(BlockPos::getY).thenComparingLong(BlockPos::asLong)).orElseThrow().asLong();
    }

    private void shake(ServerLevel level, List<BlockPos> logs) {
        dinosaur.playSound(SoundEvents.GOAT_RAM_IMPACT, 2.0F, 0.6F);
        dinosaur.playSound(SoundEvents.ZOMBIE_ATTACK_WOODEN_DOOR, 0.6F, 0.7F);
        dinosaur.playSound(SoundEvents.AZALEA_LEAVES_BREAK, 2.0F, 0.7F);
        List<BlockPos> leaves = TreeBreaker.leaves(level, logs, LEAF_DISTANCE).stream().filter(pos -> TreeBreaker.isGrownLeaf(level.getBlockState(pos))).toList();
        if (leaves.isEmpty()) {
            return;
        }
        for (int i = 0; i < RUSTLING; i++) {
            BlockPos leaf = leaves.get(dinosaur.getRandom().nextInt(leaves.size()));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, level.getBlockState(leaf)), leaf.getX() + 0.5, leaf.getY(), leaf.getZ() + 0.5, 4, 0.4, 0.2, 0.4, 0.0);
        }
        long now = level.getGameTime();
        Long2LongMap resting = resting(level);
        if (!mayTake(level) || now < resting.get(foot(logs))) {
            return;
        }
        resting.values().removeIf(until -> until <= now);
        resting.put(foot(logs), now + REST_TICKS);
        for (BlockPos leaf : Util.toShuffledList(leaves.stream(), dinosaur.getRandom()).stream().limit(MOST_LEAVES).toList()) {
            BlockState state = level.getBlockState(leaf);
            for (int i = 0; i < ROLLS; i++) {
                Block.getDrops(state, level, leaf, null, dinosaur, ItemStack.EMPTY).forEach(stack -> drop(level, leaf, stack));
            }
        }
    }

    /** Below all leaves, or it would stay in the treetop. */
    private static void drop(ServerLevel level, BlockPos leaf, ItemStack stack) {
        BlockPos.MutableBlockPos pos = leaf.mutable();
        while (level.getBlockState(pos).getBlock() instanceof LeavesBlock) {
            pos.move(0, -1, 0);
        }
        ItemEntity item = new ItemEntity(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, stack);
        item.setDefaultPickUpDelay();
        level.addFreshEntity(item);
    }
}
