package net.axelwf.dinomod.entity.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** When it is hungry it sometimes shakes a tree, see {@link net.axelwf.dinomod.entity.Shaking}, and eats what falls out of it with its {@link ScavengeGoal}. */
public final class ShakeTreeGoal extends Goal {
    private static final int LOOK_INTERVAL = 100;
    /** One in this many looks it feels like it. */
    private static final int CHANCE = 4;
    /** Until it does so again. */
    private static final int PAUSE = 5 * 60 * 20;
    private static final int DISTANCE = 14;
    /** How many trees it looks at before it decides. */
    private static final int LOOKS = 6;
    private static final int CLIMB = 3;
    private static final int GIVE_UP_TICKS = 300;

    private final DinosaurEntity dinosaur;
    private final Company company;
    private final Mouth reach;
    /** The lowest log. */
    private @Nullable BlockPos tree;
    private boolean ramming;
    private int nextLook;
    private int giveUpAt;

    /** @param distance how far in front of its centre the trunk has to stand, in blocks at scale 1 */
    public ShakeTreeGoal(DinosaurEntity dinosaur, double distance) {
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
        this.reach = new Mouth(dinosaur, distance);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook || !dinosaur.shaking().isAble() || !dinosaur.food().isHungry() || dinosaur.isOrderedToSit() || dinosaur.isActing() && !dinosaur.action().isIdle() || !dinosaur.onGround()) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        tree = dinosaur.getRandom().nextInt(CHANCE) == 0 ? findTree() : null;
        return tree != null;
    }

    /** The closest one, or null. */
    private @Nullable BlockPos findTree() {
        LivingEntity owner = company.owner();
        List<BlockPos> trunks = new ArrayList<>();
        BlockPos center = dinosaur.blockPosition();
        for (BlockPos column : BlockPos.betweenClosed(center.offset(-DISTANCE, 0, -DISTANCE), center.offset(DISTANCE, 0, DISTANCE))) {
            BlockPos trunk = dinosaur.level().isLoaded(column) ? TreeBreaker.trunk(dinosaur.level(), dinosaur.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, column).below()) : null;
            if (trunk != null && Math.abs(trunk.getY() - dinosaur.getY()) <= CLIMB && dinosaur.residing().mayGoTo(Vec3.atBottomCenterOf(trunk)) && (owner == null || company.leavesRoom(owner, Vec3.atBottomCenterOf(trunk)))) {
                trunks.add(trunk);
            }
        }
        trunks.sort(Comparator.comparingDouble(trunk -> trunk.distToCenterSqr(dinosaur.position())));
        return trunks.stream().limit(LOOKS).filter(dinosaur.shaking()::isWorthIt).findFirst().orElse(null);
    }

    @Override
    public boolean canContinueToUse() {
        return ramming ? dinosaur.isActing() : tree != null && dinosaur.tickCount < giveUpAt && !dinosaur.isOrderedToSit();
    }

    @Override
    public void start() {
        ramming = false;
        giveUpAt = dinosaur.tickCount + GIVE_UP_TICKS;
        reach.walkTo(tree);
    }

    @Override
    public void stop() {
        tree = null;
        nextLook = dinosaur.tickCount + (ramming ? PAUSE : LOOK_INTERVAL);
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (!ramming && dinosaur.getNavigation().isDone() && reach.lineUp(tree)) {
            ramming = dinosaur.shaking().start(dinosaur.forward());
            if (!ramming) {
                tree = null;
            }
        }
    }
}
