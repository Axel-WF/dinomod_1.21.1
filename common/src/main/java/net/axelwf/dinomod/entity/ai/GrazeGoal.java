package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Eats grass when it is hungry, mouthful after mouthful until it is full, and walks to the next one. Then it rests until it is hungry again.
 * Leaves dirt behind like a sheep, but not in a pen or while it wanders, or soon no grass would be left there. Stops for anything more important.
 */
public final class GrazeGoal extends Goal {
    private static final int PAUSE = 40;
    private static final int TRIES = 12;
    /** How much further than its mouth it looks for grass, in blocks. */
    private static final double SEARCH_DISTANCE = 10.0;
    private static final int GIVE_UP_TICKS = 200;

    private final DinosaurEntity dinosaur;
    private final Company company;
    private final Mouth mouth;
    private final boolean staying;
    private final boolean digs;
    private @Nullable BlockPos grass;
    private boolean eating;
    private boolean swallowed;
    private int nextLook;
    private int giveUpAt;

    /**
     * @param mouthDistance how far in front of its centre its mouth reaches the ground, in blocks at scale 1
     * @param staying whether this is for one that was told to stay, which only turns around on the spot. It needs one goal for each
     */
    public GrazeGoal(DinosaurEntity dinosaur, double mouthDistance, boolean staying) {
        this(dinosaur, mouthDistance, staying, false);
    }

    /** @param digs whether it also gets to grass under deep snow */
    public GrazeGoal(DinosaurEntity dinosaur, double mouthDistance, boolean staying, boolean digs) {
        this.digs = digs;
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
        this.mouth = new Mouth(dinosaur, mouthDistance);
        this.staying = staying;
        // The order to stay keeps the legs.
        setFlags(staying ? EnumSet.of(Flag.LOOK) : EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.isOrderedToSit() != staying || dinosaur.tickCount < nextLook || dinosaur.isActing() || !dinosaur.food().isHungry()
            || !dinosaur.onGround() || !dinosaur.getNavigation().isDone()) {
            return false;
        }
        nextLook = dinosaur.tickCount + PAUSE;
        grass = findGrass();
        return grass != null;
    }

    @Override
    public boolean canContinueToUse() {
        return eating ? dinosaur.action() == dinosaur.grazing() : grass != null && dinosaur.tickCount < giveUpAt && dinosaur.isOrderedToSit() == staying;
    }

    @Override
    public void start() {
        eating = false;
        swallowed = false;
        giveUpAt = dinosaur.tickCount + GIVE_UP_TICKS;
        if (!staying) {
            mouth.walkTo(grass);
        }
    }

    @Override
    public void stop() {
        grass = null;
        nextLook = dinosaur.tickCount + PAUSE;
        dinosaur.stopIdling();
        if (!staying) {
            dinosaur.getNavigation().stop();
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (eating) {
            if (!swallowed && dinosaur.actionTicks() >= dinosaur.grazing().swallowTick()) {
                swallowed = true;
                swallow();
            }
        } else if (grass != null && dinosaur.getNavigation().isDone() && mouth.aimAt(grass)) {
            eating = grassAt(mouth.ahead(), 0) != null && dinosaur.perform(dinosaur.grazing());
            if (!eating) {
                grass = null;
            }
        }
    }

    /** Right in front of its mouth if possible, or somewhere around. */
    private @Nullable BlockPos findGrass() {
        BlockPos ahead = grassAt(mouth.ahead(), 0);
        if (ahead != null) {
            return ahead;
        }
        LivingEntity owner = company.owner();
        for (int i = 0; i < TRIES; i++) {
            Vec3 direction = Vec3.directionFromRotation(0.0F, dinosaur.getRandom().nextFloat() * 360.0F);
            double walk = staying ? 0.0 : dinosaur.getRandom().nextDouble() * SEARCH_DISTANCE;
            if (owner != null && !company.leavesRoom(owner, mouth.at(direction, walk))) {
                continue;
            }
            BlockPos found = grassAt(mouth.at(direction, mouth.reach() + walk), staying ? 0 : 1);
            if (found != null && dinosaur.residing().mayGoTo(Vec3.atBottomCenterOf(found))) {
                return found;
            }
        }
        return null;
    }

    /** The block above some grass, or null. That is where taller plants grow. */
    private @Nullable BlockPos grassAt(Vec3 place, int climb) {
        // A bit up, because it may stand on farmland or a path.
        BlockPos feet = BlockPos.containing(place.x, Mth.floor(place.y + 0.2), place.z);
        for (int up = -climb; up <= climb; up++) {
            BlockPos pos = feet.above(up);
            BlockState state = dinosaur.level().getBlockState(pos);
            if (isPlant(state) || (state.getCollisionShape(dinosaur.level(), pos).isEmpty() && state.getFluidState().isEmpty() || digs && state.is(Blocks.SNOW))
                && dinosaur.level().getBlockState(pos.below()).is(Blocks.GRASS_BLOCK)) {
                return pos;
            }
        }
        return null;
    }

    private static boolean isPlant(BlockState state) {
        return state.is(Blocks.SHORT_GRASS) || state.is(Blocks.TALL_GRASS) || state.is(Blocks.FERN) || state.is(Blocks.LARGE_FERN);
    }

    private void swallow() {
        BlockPos pos = grassAt(mouth.ahead(), 0);
        if (pos == null) {
            return;
        }
        Level level = dinosaur.level();
        if (!dinosaur.residing().isSettled() && level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            if (isPlant(level.getBlockState(pos))) {
                level.destroyBlock(pos, false, dinosaur);
            } else {
                if (digs && level.getBlockState(pos).is(Blocks.SNOW)) {
                    level.destroyBlock(pos, false, dinosaur);
                }
                BlockPos ground = pos.below();
                level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, ground, Block.getId(level.getBlockState(ground)));
                level.setBlock(ground, Blocks.DIRT.defaultBlockState(), Block.UPDATE_CLIENTS);
            }
        }
        dinosaur.food().graze();
    }
}
