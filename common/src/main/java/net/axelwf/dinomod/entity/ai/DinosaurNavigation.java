package net.axelwf.dinomod.entity.ai;

import java.util.Set;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Follows paths in long straight lines: always heads for the farthest point it can walk to directly. */
public final class DinosaurNavigation extends GroundPathNavigation {
    private static final int LOOK_AHEAD = 24;
    private static final int LOOK_INTERVAL = 4;
    private static final double ARRIVAL_DISTANCE = 1.5;
    /** Where paths have ended for sure, in blocks. */
    private static final double LAST_BIT = 3.0;
    /** How far the ground may be off a path point for a straight walk to count as reaching it. */
    private static final double SAME_HEIGHT = 1.5;
    private static final int LEVEL_LOOKS = 6;
    /** Longest way it looks for with {@link #findLongWay}, in blocks, and how many places it looks at for that. */
    private static final float LONG_WAY = 160.0F;
    private static final float LONG_WAY_NODES = 8000.0F;

    private final Footing footing;
    private boolean searching;
    private boolean maySwim;

    public DinosaurNavigation(DinosaurEntity dinosaur, Level level) {
        super(dinosaur, level);
        this.footing = new Footing(dinosaur);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        nodeEvaluator = new DinosaurNodeEvaluator((DinosaurEntity) mob);
        return new PathFinder(nodeEvaluator, maxVisitedNodes);
    }

    @Override
    protected @Nullable Path createPath(Set<BlockPos> targets, int regionOffset, boolean offsetUpward, int accuracy, float followRange) {
        searching = true;
        try {
            return super.createPath(targets, regionOffset, offsetUpward, accuracy, followRange);
        } finally {
            searching = false;
        }
    }

    /** A way there that may be much longer than normal, like all around a fence to its gate. Null if there is none. Costs too much to do it often. */
    @Nullable Path findLongWay(BlockPos place) {
        setMaxVisitedNodesMultiplier(LONG_WAY_NODES / (float) (mob.getAttributeValue(Attributes.FOLLOW_RANGE) * 16.0));
        try {
            Path way = createPath(Set.of(place), 8, false, 1, LONG_WAY);
            return way != null && way.canReach() ? way : null;
        } finally {
            resetMaxVisitedNodesMultiplier();
        }
    }

    /** Whether it is looking for a path right now, instead of walking. */
    public boolean isSearching() {
        return searching;
    }

    /** Allows ways through deep water for now, to those that do not live there. They still go around it if that is not much longer. */
    void setMaySwim(boolean maySwim) {
        this.maySwim = maySwim;
    }

    /** Whether deep water is in its way, or just a part of it. */
    boolean swims() {
        DinosaurEntity dinosaur = (DinosaurEntity) mob;
        return maySwim || dinosaur.isInDeepWater() || dinosaur.diving().canDive();
    }

    /** Whether the straight way there soon leads up something too high to step on. */
    boolean needsJump(Vec3 place) {
        return footing.needsJump(mob.position(), place);
    }

    /** Whether nothing stands between the dinosaur and this place, whatever height it is at. */
    public boolean canWalkStraightTo(Vec3 place) {
        return !Double.isNaN(walkStraightTo(place));
    }

    /** The height a straight walk there ends at, or NaN if something is in the way. */
    double walkStraightTo(Vec3 place) {
        return footing.walkStraight(mob.position(), place);
    }

    /** Whether it can walk there straight, and the ground nowhere is more than {@code slope} blocks higher or lower than here. */
    boolean staysLevel(Vec3 place, double slope) {
        for (int i = 1; i <= LEVEL_LOOKS; i++) {
            double height = footing.walkStraight(mob.position(), mob.position().lerp(place, (double) i / LEVEL_LOOKS));
            if (Double.isNaN(height) || Math.abs(height - mob.getY()) > slope) {
                return false;
            }
        }
        return true;
    }

    /** Whether something too high to climb stands on the straight way there, before any cliff or deep water. */
    public boolean hasWall(Vec3 place) {
        return footing.hasWall(mob.position(), place);
    }

    /**
     * Walks the last bit of the way straight on. Paths end up to two blocks short of a place, and whoever is small cannot reach it from there.
     * Has to be called every tick. Returns false if it is not that close yet, or if something is in the way.
     */
    boolean closeIn(Vec3 place, double speed) {
        if (!isDone() || place.subtract(mob.position()).horizontalDistance() > LAST_BIT || !canWalkStraightTo(place)) {
            return false;
        }
        mob.getMoveControl().setWantedPosition(place.x, place.y, place.z, speed);
        return true;
    }

    @Override
    protected void followThePath() {
        Vec3 here = mob.position();
        int next = path.getNextNodeIndex();
        if (tick % LOOK_INTERVAL == 0) {
            for (int i = Math.min(path.getNodeCount() - 1, next + LOOK_AHEAD); i > next; i--) {
                Vec3 point = path.getEntityPosAtNode(mob, i);
                if (Math.abs(footing.walkStraight(here, point) - point.y) <= SAME_HEIGHT) {
                    path.setNextNodeIndex(i);
                    break;
                }
            }
        }
        if (path.getNextEntityPos(mob).subtract(here).horizontalDistance() < ARRIVAL_DISTANCE) {
            path.advance();
        }
        doStuckDetection(here);
    }
}
