package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.navigation.GroundPathNavigation;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathFinder;
import net.minecraft.world.phys.Vec3;

/** Follows paths in long straight lines: always heads for the farthest point it can walk to directly. */
public final class DinosaurNavigation extends GroundPathNavigation {
    private static final int LOOK_AHEAD = 24;
    private static final int LOOK_INTERVAL = 4;
    private static final double ARRIVAL_DISTANCE = 1.5;
    /** How far the ground may be off a path point for a straight walk to count as reaching it. */
    private static final double SAME_HEIGHT = 1.5;

    private final Footing footing;

    public DinosaurNavigation(DinosaurEntity dinosaur, Level level) {
        super(dinosaur, level);
        this.footing = new Footing(dinosaur);
    }

    @Override
    protected PathFinder createPathFinder(int maxVisitedNodes) {
        nodeEvaluator = new DinosaurNodeEvaluator((DinosaurEntity) mob);
        return new PathFinder(nodeEvaluator, maxVisitedNodes);
    }

    /** Whether nothing stands between the dinosaur and this place, whatever height it is at. */
    public boolean canWalkStraightTo(Vec3 place) {
        return !Double.isNaN(footing.walkStraight(mob.position(), place));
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
