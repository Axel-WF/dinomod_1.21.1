package net.axelwf.dinomod.entity;

import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Breaking stone with its paws. At work each block takes a whole animation, see {@link net.axelwf.dinomod.entity.ai.MineChore}. With a rider
 * every single hit breaks the block he looks at. Runs on the server.
 */
public final class Mining {
    private static final int CRACKS = 10;
    private static final int BITS = 8;
    /** With a rider it also gets to blocks this much higher or lower. */
    private static final int RIDER_REACH = 1;

    private final DinosaurEntity dinosaur;
    private final @Nullable Mine mine;
    /** What it is breaking, unless a rider decides. */
    private @Nullable BlockPos block;
    private Stroke stroke = left -> { };

    Mining(DinosaurEntity dinosaur, @Nullable Mine mine) {
        this.dinosaur = dinosaur;
        this.mine = mine;
    }

    /** Whether it may take blocks out of the world at all. */
    public boolean isAllowed() {
        return mine != null && dinosaur.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    /** Whether this is something it brings home. */
    public boolean isWorth(BlockState state) {
        return mine != null && state.is(mine.blocks()) && !state.hasBlockEntity();
    }

    /** Whether it reaches a block this much higher than its feet. */
    public boolean reaches(int height) {
        return mine.swings().stream().anyMatch(swing -> height >= swing.lowest() && height <= swing.highest());
    }

    private @Nullable Mine.Swing current() {
        if (mine != null) {
            for (Mine.Swing swing : mine.swings()) {
                if (swing.action() == dinosaur.action()) {
                    return swing;
                }
            }
        }
        return null;
    }

    public boolean isActive() {
        return current() != null;
    }

    /**
     * Starts to work on a block in front of it.
     *
     * @param stroke runs with every hit, and has to take away what gives way
     */
    public boolean start(BlockPos block, Stroke stroke) {
        List<Mine.Swing> fitting = fitting(height(block));
        int all = fitting.stream().mapToInt(Mine.Swing::weight).sum();
        if (fitting.isEmpty() || !dinosaur.perform(pick(fitting, dinosaur.getRandom().nextInt(all)).action())) {
            return false;
        }
        this.block = block;
        this.stroke = stroke;
        return true;
    }

    private static Mine.Swing pick(List<Mine.Swing> swings, int number) {
        for (Mine.Swing swing : swings) {
            number -= swing.weight();
            if (number < 0) {
                return swing;
            }
        }
        return swings.getLast();
    }

    private List<Mine.Swing> fitting(int height) {
        return mine.swings().stream().filter(swing -> height >= swing.lowest() && height <= swing.highest()).toList();
    }

    /** Breaks what its rider looks at, if it is something for it. Returns false if it is not. */
    boolean swing(Player rider) {
        BlockPos looked = isAllowed() ? lookedAt(rider) : null;
        if (looked == null) {
            return false;
        }
        block = null;
        mine.swings().stream().min(Comparator.<Mine.Swing>comparingInt(swing -> missing(swing, height(looked))).thenComparingInt(swing -> -swing.weight()))
            .ifPresent(swing -> dinosaur.perform(swing.action()));
        return true;
    }

    private int height(BlockPos pos) {
        return pos.getY() - dinosaur.getBlockY();
    }

    /** How many blocks the swing is too low or too high for this height. */
    private static int missing(Mine.Swing swing, int height) {
        return Math.max(Math.max(swing.lowest() - height, height - swing.highest()), 0);
    }

    /** The block its rider looks at if it breaks that, he may, and it gets there, or nearly. */
    private @Nullable BlockPos lookedAt(Player rider) {
        HitResult hit = rider.pick(rider.blockInteractionRange(), 1.0F, false);
        if (!(hit instanceof BlockHitResult found) || hit.getType() == HitResult.Type.MISS) {
            return null;
        }
        BlockPos pos = found.getBlockPos();
        boolean may = dinosaur.level().mayInteract(rider, pos) && !(rider instanceof ServerPlayer player && player.blockActionRestricted(dinosaur.level(), pos, player.gameMode.getGameModeForPlayer()));
        return may && isWorth(dinosaur.level().getBlockState(pos)) && mine.swings().stream().anyMatch(swing -> missing(swing, height(pos)) <= RIDER_REACH) ? pos : null;
    }

    void tick() {
        Mine.Swing swing = current();
        if (swing == null) {
            if (block != null) {
                crack(-1);
                block = null;
            }
            return;
        }
        int hit = swing.hits().indexOf(dinosaur.actionTicks());
        if (hit < 0) {
            return;
        }
        Player rider = dinosaur.riding().rider();
        if (rider != null) {
            BlockPos looked = isAllowed() ? lookedAt(rider) : null;
            if (looked != null) {
                chip(looked);
                take(looked, this::pack);
            }
            return;
        }
        if (block == null) {
            return;
        }
        int left = swing.hits().size() - 1 - hit;
        if (!dinosaur.level().getBlockState(block).isAir()) {
            chip(block);
            crack(left == 0 ? -1 : (hit + 1) * CRACKS / swing.hits().size());
        }
        if (isAllowed()) {
            stroke.hit(left);
        }
        if (left == 0) {
            block = null;
        }
    }

    private void crack(int progress) {
        dinosaur.level().destroyBlockProgress(dinosaur.getId(), block, progress);
    }

    /** Bits fly off. */
    private void chip(BlockPos pos) {
        BlockState state = dinosaur.level().getBlockState(pos);
        SoundType sound = state.getSoundType();
        dinosaur.level().playSound(null, pos, sound.getHitSound(), SoundSource.BLOCKS, sound.getVolume(), sound.getPitch() * 0.7F);
        if (dinosaur.level() instanceof ServerLevel level) {
            Vec3 side = Vec3.atCenterOf(pos).add(dinosaur.position().subtract(Vec3.atCenterOf(pos)).multiply(1.0, 0.0, 1.0).normalize().scale(0.55));
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), side.x, side.y, side.z, BITS, 0.2, 0.2, 0.2, 0.1);
        }
    }

    /** Takes a block out of the world, with everything it drops. */
    public void take(BlockPos pos, Consumer<ItemStack> bag) {
        ServerLevel level = (ServerLevel) dinosaur.level();
        BlockState state = level.getBlockState(pos);
        List<ItemStack> drops = Block.getDrops(state, level, pos, null, dinosaur, ItemStack.EMPTY);
        if (level.destroyBlock(pos, false, dinosaur)) {
            drops.forEach(bag);
        }
    }

    /** Into its inventory, or on the ground when that is full. */
    private void pack(ItemStack stack) {
        ItemStack left = dinosaur.inventory().addItem(stack);
        if (!left.isEmpty()) {
            dinosaur.spawnAtLocation(left);
        }
    }

    /** What one of the hits of a swing does. */
    @FunctionalInterface
    public interface Stroke {
        /** @param left how many come after this one */
        void hit(int left);
    }
}
