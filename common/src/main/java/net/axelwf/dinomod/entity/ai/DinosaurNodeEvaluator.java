package net.axelwf.dinomod.entity.ai;

import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.PathNavigationRegion;
import net.minecraft.world.level.pathfinder.Node;
import net.minecraft.world.level.pathfinder.PathType;
import net.minecraft.world.level.pathfinder.PathfindingContext;
import net.minecraft.world.level.pathfinder.WalkNodeEvaluator;
import net.minecraft.world.phys.Vec3;

/** Vanilla pathfinding that also knows a dinosaur ignores shallow water, avoids deep water, and breaks trees when angry. */
final class DinosaurNodeEvaluator extends WalkNodeEvaluator {
    private static final float SWIM_COST = 8.0F;
    /** How far around it looks for a place to start from, in blocks. */
    private static final int WAY_OUT = 3;

    private final DinosaurEntity dinosaur;
    /** What each block means, kept during one search. The spaces a big body needs for one step and the next are nearly the same blocks. */
    private final Long2ObjectOpenHashMap<PathType> known = new Long2ObjectOpenHashMap<>();
    private boolean starting;

    DinosaurNodeEvaluator(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    @Override
    public void prepare(PathNavigationRegion region, Mob mob) {
        // Deep water is off limits, except to get out of it, to follow somebody, or for those at home there.
        mob.setPathfindingMalus(PathType.WATER, dinosaur.diving().canDive() ? 0.0F : ((DinosaurNavigation) dinosaur.getNavigation()).swims() ? SWIM_COST : -1.0F);
        // Fences and walls are 1.5 blocks high.
        setCanWalkOverFences(dinosaur.canJump());
        super.prepare(region, mob);
        // Vanilla takes one block too many for whoever is exactly so many blocks high.
        entityHeight = Math.max(Mth.ceil(mob.getBbHeight()), 1);
    }

    @Override
    public void done() {
        known.clear();
        super.done();
    }

    @Override
    public Node getStart() {
        starting = true;
        try {
            Node start = super.getStart();
            return start.costMalus < 0.0F ? wayOut(start) : start;
        } finally {
            starting = false;
        }
    }

    /**
     * The spaces of a path are whole blocks, so beside a trunk or under a branch there may be none for a body that stands there well. Without this it
     * would never get away. Then its path starts at the closest space it can really walk to.
     */
    private Node wayOut(Node start) {
        DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
        double half = entityWidth / 2.0;
        int x = Mth.floor(dinosaur.getX() - half + 0.5);
        int z = Mth.floor(dinosaur.getZ() - half + 0.5);
        BlockPos closest = null;
        double least = Double.POSITIVE_INFINITY;
        for (BlockPos pos : BlockPos.betweenClosed(x - WAY_OUT, 0, z - WAY_OUT, x + WAY_OUT, 0, z + WAY_OUT)) {
            Vec3 place = new Vec3(pos.getX() + half, dinosaur.getY(), pos.getZ() + half);
            double distance = place.distanceToSqr(dinosaur.position());
            double ground = distance < least ? navigation.walkStraightTo(place) : Double.NaN;
            if (Double.isNaN(ground)) {
                continue;
            }
            BlockPos space = pos.atY(Mth.floor(ground + 0.5));
            if (canStartAt(space)) {
                least = distance;
                closest = space;
            }
        }
        return closest == null ? start : getStartNode(closest);
    }

    /** It can swim, but where it can stand its path starts at the bottom and not at the surface. */
    @Override
    public boolean canFloat() {
        return !starting || dinosaur.isAfloat();
    }

    @Override
    public PathType getPathType(PathfindingContext context, int x, int y, int z) {
        long key = BlockPos.asLong(x, y, z);
        PathType type = known.get(key);
        if (type == null) {
            type = findPathType(context, x, y, z);
            known.put(key, type);
        }
        return type;
    }

    private PathType findPathType(PathfindingContext context, int x, int y, int z) {
        BlockPos pos = new BlockPos(x, y, z);
        if (dinosaur.trees().clears(context.level(), pos, context.getBlockState(pos))) {
            return standingOn(context, pos.below());
        }
        PathType type = super.getPathType(context, x, y, z);
        if (type == PathType.WALKABLE && context.getBlockState(pos.below()).is(ModTags.NOT_STEPPED_ON)) {
            return PathType.BLOCKED;
        }
        if (type == PathType.WATER && isShallow(context, x, y, z)) {
            return standingOn(context, pos.below());
        }
        if (type == PathType.WALKABLE && dinosaur.trees().clears(context.level(), pos.below(), context.getBlockState(pos.below()))) {
            return PathType.OPEN;
        }
        return type;
    }

    private PathType standingOn(PathfindingContext context, BlockPos below) {
        PathType type = context.getPathTypeFromState(below.getX(), below.getY(), below.getZ());
        boolean open = type == PathType.OPEN || type == PathType.WATER
            || dinosaur.trees().clears(context.level(), below, context.getBlockState(below));
        return open ? PathType.OPEN : PathType.WALKABLE;
    }

    private boolean isShallow(PathfindingContext context, int x, int y, int z) {
        int limit = (int) dinosaur.paddleDepth();
        int depth = 1;
        for (int up = y + 1; depth <= limit && context.getPathTypeFromState(x, up, z) == PathType.WATER; up++) {
            depth++;
        }
        for (int down = y - 1; depth <= limit && context.getPathTypeFromState(x, down, z) == PathType.WATER; down--) {
            depth++;
        }
        return depth <= limit;
    }
}
