package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.axelwf.dinomod.animation.NeckReach;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.LevelEvent;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Eats leaves out of treetops when it is hungry, one mouthful after the other. Only those that grew: what somebody has placed stays, and so do
 * logs. Comes before the {@link GrazeGoal}, which is for where there is no tree.
 */
public final class BrowseGoal extends Goal {
    private static final int PAUSE = 60;
    private static final int TRIES = 24;
    /** How much further than its mouth it looks for a tree, in blocks. */
    private static final double SEARCH_DISTANCE = 24.0;
    private static final int GIVE_UP_TICKS = 400;
    /** A treetop fills as much as this many mouthfuls of grass. */
    private static final int MOUTHFULS = 3;
    /** How exactly its mouth has to get there, in blocks and degrees. */
    private static final double SLACK = 1.0;
    private static final float AIM = 4.0F;
    private static final float BACK_UP_SPEED = -0.6F;

    private final DinosaurEntity dinosaur;
    private final Company company;
    private final boolean staying;
    private @Nullable BlockPos leaf;
    private boolean eating;
    private boolean swallowed;
    private int nextLook;
    private int giveUpAt;

    /** @param staying whether this is for one that was told to stay, which only turns around on the spot. It needs one goal for each */
    public BrowseGoal(DinosaurEntity dinosaur, boolean staying) {
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
        this.staying = staying;
        // The order to stay keeps the legs.
        setFlags(staying ? EnumSet.of(Flag.LOOK) : EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.isOrderedToSit() != staying || dinosaur.tickCount < nextLook || dinosaur.isActing() && dinosaur.action() != DinosaurAction.GRAZE_LOW || !dinosaur.food().isHungry()
            || !dinosaur.onGround() || !dinosaur.getNavigation().isDone()) {
            return false;
        }
        nextLook = dinosaur.tickCount + PAUSE + dinosaur.getRandom().nextInt(PAUSE);
        leaf = findLeaf();
        return leaf != null;
    }

    @Override
    public boolean canContinueToUse() {
        return eating ? dinosaur.action() == DinosaurAction.BROWSE : leaf != null && dinosaur.tickCount < giveUpAt && dinosaur.isOrderedToSit() == staying;
    }

    @Override
    public void start() {
        eating = false;
        swallowed = false;
        giveUpAt = dinosaur.tickCount + GIVE_UP_TICKS;
        NeckReach.Place reach = reach(leaf);
        if (!staying && reach != null && distance(leaf) > reach.ahead() + SLACK) {
            Vec3 place = Vec3.atCenterOf(leaf).subtract(way(leaf).scale(reach.ahead()));
            dinosaur.getNavigation().moveTo(place.x, dinosaur.getY(), place.z, 1.0);
        }
    }

    @Override
    public void stop() {
        // Straight to the next mouthful, but after a failure it leaves the trees alone for a while.
        nextLook = swallowed ? dinosaur.tickCount : dinosaur.tickCount + 2 * PAUSE;
        leaf = null;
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
        if (leaf == null) {
            return;
        }
        if (eating) {
            if (!swallowed && dinosaur.actionTicks() >= dinosaur.action().swallowTick()) {
                swallowed = true;
                swallow();
            }
            return;
        }
        if (!dinosaur.getNavigation().isDone()) {
            return;
        }
        NeckReach.Place reach = reach(leaf);
        if (reach == null || !TreeBreaker.isGrownLeaf(dinosaur.level().getBlockState(leaf))) {
            leaf = null;
            return;
        }
        Vec3 way = way(leaf);
        double missing = distance(leaf) - reach.ahead();
        if (!staying && missing > SLACK) {
            Vec3 place = dinosaur.position().add(way.scale(missing));
            dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, 1.0);
            return;
        }
        // Its mouth comes down a bit to one side.
        Vec3 right = new Vec3(-way.z, 0.0, way.x);
        boolean aimed = dinosaur.turnTowards(Vec3.atCenterOf(leaf).subtract(right.scale(reach.side()))) < AIM;
        if (!staying && missing < -SLACK) {
            dinosaur.getMoveControl().strafe(BACK_UP_SPEED, 0.0F);
        } else if (aimed) {
            eating = dinosaur.browsing().start(reach);
            if (!eating) {
                leaf = null;
            }
        }
    }

    private @Nullable NeckReach.Place reach(BlockPos leaf) {
        return dinosaur.browsing().reach(leaf.getY() + 0.5 - dinosaur.getY());
    }

    private double distance(BlockPos leaf) {
        return Vec3.atCenterOf(leaf).subtract(dinosaur.position()).horizontalDistance();
    }

    private Vec3 way(BlockPos leaf) {
        return Vec3.atCenterOf(leaf).subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).normalize();
    }

    /** The closest of a few that its mouth gets to, on the outside of a treetop. */
    private @Nullable BlockPos findLeaf() {
        LivingEntity owner = company.owner();
        BlockPos nearest = null;
        double least = Double.POSITIVE_INFINITY;
        for (int i = 0; i < TRIES; i++) {
            Vec3 direction = Vec3.directionFromRotation(0.0F, dinosaur.getRandom().nextFloat() * 360.0F);
            double distance = dinosaur.browsing().highest() * 0.5 + dinosaur.getRandom().nextDouble() * (staying ? dinosaur.browsing().highest() * 0.25 : SEARCH_DISTANCE);
            Vec3 column = dinosaur.position().add(direction.scale(distance));
            BlockPos found = leafIn(Mth.floor(column.x), Mth.floor(column.z));
            NeckReach.Place reach = found == null ? null : reach(found);
            if (reach == null) {
                continue;
            }
            double walk = Math.abs(distance(found) - reach.ahead());
            Vec3 place = dinosaur.position().add(direction.scale(distance(found) - reach.ahead()));
            if (walk >= least || (staying ? walk > SLACK : !dinosaur.residing().mayGoTo(place)) || owner != null && !company.leavesRoom(owner, place)) {
                continue;
            }
            nearest = found;
            least = walk;
        }
        return nearest;
    }

    /** The highest leaf of this column that it gets to. */
    private @Nullable BlockPos leafIn(int x, int z) {
        Level level = dinosaur.level();
        if (!level.hasChunk(x >> 4, z >> 4)) {
            return null;
        }
        int top = Math.min(level.getHeight(Heightmap.Types.MOTION_BLOCKING, x, z) - 1, Mth.floor(dinosaur.getY() + dinosaur.browsing().highest()));
        for (int y = top; y >= dinosaur.getY() + dinosaur.browsing().lowest(); y--) {
            BlockPos pos = new BlockPos(x, y, z);
            if (TreeBreaker.isGrownLeaf(level.getBlockState(pos))) {
                return pos;
            }
        }
        return null;
    }

    private void swallow() {
        Level level = dinosaur.level();
        BlockPos middle = leaf;
        List<BlockPos> leaves = BlockPos.betweenClosedStream(middle.offset(-1, -1, -1), middle.offset(1, 1, 1)).map(BlockPos::immutable)
            .filter(pos -> TreeBreaker.isGrownLeaf(level.getBlockState(pos))).sorted(Comparator.comparingDouble(middle::distSqr)).limit(dinosaur.browsing().leaves()).toList();
        if (leaves.isEmpty()) {
            return;
        }
        if (level.getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) {
            leaves.forEach(pos -> level.destroyBlock(pos, false, dinosaur));
        } else {
            level.levelEvent(LevelEvent.PARTICLES_DESTROY_BLOCK, middle, Block.getId(level.getBlockState(middle)));
        }
        dinosaur.food().graze(MOUTHFULS);
    }
}
