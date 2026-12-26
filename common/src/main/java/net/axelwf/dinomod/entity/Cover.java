package net.axelwf.dinomod.entity;

import java.util.ArrayList;
import java.util.List;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * What stands between a dinosaur and somebody else. No attack gets through anything solid. That is measured from the middle of its body, which
 * never stands inside of a wall, while its head may. Leaves and whatever it runs down anyway protect nobody, and glass only until it is smashed.
 * One free line is enough, so whoever can shoot out through a gap can be bitten through it as well.
 */
public final class Cover {
    private static final double SIGHT = 128.0;
    /** Where the lines begin, as shares of the height of its box, and end, as shares of that of the other one. */
    private static final double[] FROM = {0.85, 0.5, 0.25};
    private static final double[] TO = {0.5, 0.9, 0.1};
    /** From this size of its body on it smashes glass, and from the other one on a whole window. In blocks, see {@link DinosaurEntity#bodyRadius}. */
    private static final double SMASHES = 2.0;
    private static final double SMASHES_WINDOWS = 6.0;
    /** Smashing glass takes the force out of an attack. Until then it hurts nobody. */
    private static final int RECOIL_TICKS = 20;
    /** How long goals take an answer for granted. */
    private static final int MEMORY_TICKS = 4;

    private final DinosaurEntity dinosaur;
    private int recoilUntil;
    private @Nullable LivingEntity asked;
    private int askedAt;
    private boolean exposed;

    Cover(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Whether it sees somebody. Like vanilla, but also through glass. */
    boolean sees(Entity entity) {
        Vec3 eyes = dinosaur.getEyePosition();
        Vec3 there = entity.getEyePosition();
        return entity.level() == dinosaur.level() && eyes.closerThan(there, SIGHT) && new Line(eyes, there, Glass.IGNORED).isFree();
    }

    /** Whether attacking somebody is worth it. Glass that it can smash does not count. For goals, which may ask in every tick. */
    public boolean isExposed(LivingEntity target) {
        if (target != asked || dinosaur.tickCount - askedAt >= MEMORY_TICKS) {
            asked = target;
            askedAt = dinosaur.tickCount;
            exposed = findLine(target) != null;
        }
        return exposed;
    }

    /** The same, but always up to date. */
    boolean isInReach(LivingEntity target) {
        return findLine(target) != null;
    }

    /** Whether an attack hits somebody right now. If only glass is in the way, that breaks instead. Runs on the server. */
    boolean letsHit(LivingEntity target) {
        if (dinosaur.tickCount < recoilUntil) {
            return false;
        }
        Line line = findLine(target);
        if (line == null) {
            return false;
        }
        if (line.glass.isEmpty()) {
            return true;
        }
        smash(line.glass);
        return false;
    }

    /** The best line to somebody: a free one, or else one through glass that it can smash. Null if there is none. */
    private @Nullable Line findLine(LivingEntity target) {
        // Giants reach over the fence of a pen.
        if (!dinosaur.residing().allows(target)) {
            return null;
        }
        Glass glass = canSmash() ? Glass.SMASHED : Glass.SOLID;
        Vec3 feet = dinosaur.position();
        Line best = null;
        for (double from : FROM) {
            Vec3 start = feet.add(0.0, dinosaur.getBbHeight() * from, 0.0);
            for (double to : TO) {
                Line line = new Line(start, target.position().add(0.0, target.getBbHeight() * to, 0.0), glass);
                if (line.isFree()) {
                    if (line.glass.isEmpty()) {
                        return line;
                    }
                    best = best == null ? line : best;
                }
            }
            if (target instanceof DinosaurEntity giant) {
                // Its middle can be far behind a corner that its head looks around.
                Line line = new Line(start, giant.closestPoint(start), glass);
                if (line.isFree() && line.glass.isEmpty()) {
                    return line;
                }
            }
        }
        return best;
    }

    private boolean canSmash() {
        return dinosaur.bodyRadius() >= SMASHES && dinosaur.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
    }

    private void smash(List<BlockPos> glass) {
        recoilUntil = dinosaur.tickCount + RECOIL_TICKS;
        int around = dinosaur.bodyRadius() >= SMASHES_WINDOWS ? 1 : 0;
        for (BlockPos hit : glass) {
            for (BlockPos pos : BlockPos.betweenClosed(hit.offset(-around, -around, -around), hit.offset(around, around, around))) {
                if (dinosaur.level().getBlockState(pos).is(ModTags.SMASHED_BY_DINOSAURS)) {
                    dinosaur.level().destroyBlock(pos, false, dinosaur);
                }
            }
        }
    }

    private enum Glass {
        /** One sees through all of it. */
        IGNORED,
        SMASHED,
        SOLID
    }

    /** A straight line through the blocks. */
    private final class Line extends ClipContext {
        private final Glass kind;
        /** What it goes through, if that can be smashed. */
        private final List<BlockPos> glass = new ArrayList<>(0);

        private Line(Vec3 from, Vec3 to, Glass kind) {
            super(from, to, Block.COLLIDER, Fluid.NONE, dinosaur);
            this.kind = kind;
        }

        private boolean isFree() {
            return dinosaur.level().clip(this).getType() == HitResult.Type.MISS;
        }

        @Override
        public VoxelShape getBlockShape(BlockState state, BlockGetter level, BlockPos pos) {
            if (state.isAir()) {
                return Shapes.empty();
            }
            if (kind == Glass.IGNORED) {
                return state.is(ModTags.SEEN_THROUGH) ? Shapes.empty() : super.getBlockShape(state, level, pos);
            }
            if (state.is(BlockTags.LEAVES) || dinosaur.trees().clears(level, pos, state)) {
                return Shapes.empty();
            }
            VoxelShape shape = super.getBlockShape(state, level, pos);
            if (kind == Glass.SMASHED && state.is(ModTags.SMASHED_BY_DINOSAURS)) {
                if (shape.clip(getFrom(), getTo(), pos) != null) {
                    glass.add(pos.immutable());
                }
                return Shapes.empty();
            }
            return shape;
        }
    }
}
