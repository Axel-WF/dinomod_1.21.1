package net.axelwf.dinomod.spawning;

import java.util.Objects;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.registry.ModTags;
import net.axelwf.dinomod.zoo.Tank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

/** Finds out where a dinosaur can appear without standing in a wall, on a tree or in somebody's sight. */
public final class SpawnPlaces {
    /** Most of our dinosaurs are not even sent to players further away than this, see {@link net.axelwf.dinomod.registry.ModEntityTypes}. */
    static final int TRACKED = 160;
    /** The cosine of how far from the middle of the view something still is in the picture. That is about 75 degrees. */
    private static final double EDGE_OF_VIEW = 0.26;
    /** The same for giants that must not be noticed at all, about 80 degrees. */
    private static final double BEYOND_VIEW = 0.17;
    /** How much higher or lower than its feet the ground under its body may be, in blocks. */
    private static final int UNEVEN = 3;
    /** Share of its body that may still be over a hole or in a trunk. */
    private static final double TOLERANCE = 0.1;
    private static final double STEP = 1.5;
    /** The same as UNEVEN for the neck and the tail of a giant, and how close others may be to it, as a share of both their sizes. */
    private static final int SLOPE = 6;
    private static final double ELBOW_ROOM = 0.6;
    /** How far the water may be from a shore. */
    private static final int SHORE = 24;
    private static final int SHORE_LOOKS = 16;
    /** The deepest water at a coast. */
    private static final int COAST_DEPTH = 12;
    /** The least for somebody who lies in shallow water. */
    private static final int LEAST_WATER = 2;
    /** Water between the ground of the sea and whoever appears above it, and how much higher than that those who stay close to it are, in blocks. */
    private static final double OFF_BOTTOM = 0.3;
    private static final double CLOSE_TO_BOTTOM = 2.0;
    /** Blocks between two places where the water is measured, and how close to a player nobody appears even behind a rock. */
    private static final double SOUNDING = 4.0;
    public static final double HIDDEN_NEAREST = 42.0;
    /** The depth for whoever does not care. */
    private static final SpawnRule.Depth ANY_DEPTH = new SpawnRule.Depth(0.0F, Float.MAX_VALUE);
    /** How far above and below somebody in a cave they look for a floor. */
    private static final int CAVE_LOOK = 24;

    private SpawnPlaces() {
    }

    /** Moves it into this column if it fits there. Returns false if it does not. The height only matters in caves. */
    public static boolean settle(ServerLevel level, DinosaurEntity dinosaur, SpawnRule.Place place, BlockPos column) {
        int x = column.getX();
        int z = column.getZ();
        int reach = Mth.ceil(dinosaur.bodyRadius());
        if (!level.getWorldBorder().isWithinBounds(column) || !level.hasChunksAt(x - reach, z - reach, x + reach, z + reach)) {
            return false;
        }
        RandomSource random = level.random;
        float yaw = random.nextFloat() * 360.0F;
        double y = switch (place) {
            case SEA, COAST -> swimmingHeight(level, dinosaur, x, z);
            case SEA_FLOOR -> seaFloor(level, dinosaur, x, z);
            case SHALLOWS -> wadingHeight(level, dinosaur, x, z);
            case CAVE -> caveFloor(level, column);
            case LAND, SHORE -> groundHeight(level, x, z);
            case OPEN -> giantHeight(level, dinosaur, x, z);
        };
        if (y == Integer.MIN_VALUE) {
            return false;
        }
        dinosaur.moveTo(x + 0.5, y, z + 0.5, yaw, 0.0F);
        dinosaur.yBodyRot = yaw;
        dinosaur.setYHeadRot(yaw);
        // The trees in the way of a giant are no obstacle.
        return (place == SpawnRule.Place.OPEN || level.noCollision(dinosaur)) && !(place.isWater() && isInTank(level, dinosaur)) && switch (place) {
            case SEA, SEA_FLOOR -> true;
            case COAST -> waterDepth(level, x, z) <= COAST_DEPTH && hasLand(level, x, z);
            case CAVE -> hasRoomToMove(level, dinosaur);
            case SHALLOWS -> isLevel(level, dinosaur, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z));
            case LAND -> isLevel(level, dinosaur, dinosaur.getBlockY());
            case SHORE -> isLevel(level, dinosaur, dinosaur.getBlockY()) && hasWater(level, x, z);
            case OPEN -> hasRoomForGiant(level, dinosaur);
        };
    }

    /** Where feet would stand, or the lowest number there is if that is nothing for a dinosaur. Torches keep them away. */
    private static int groundHeight(ServerLevel level, int x, int z) {
        BlockPos pos = new BlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z), z);
        return level.getBlockState(pos.below()).is(ModTags.DINOSAURS_APPEAR_ON) && level.getBrightness(LightLayer.BLOCK, pos) == 0 ? pos.getY() : Integer.MIN_VALUE;
    }

    /** Puts one of a shoal into this column, about as deep as the first one is. Returns false if it does not fit there. */
    static boolean settleBeside(ServerLevel level, DinosaurEntity dinosaur, DinosaurEntity first, BlockPos column, double spread) {
        int x = column.getX();
        int z = column.getZ();
        if (!level.getWorldBorder().isWithinBounds(column) || !level.isLoaded(column) || !isSea(level, x, z)) {
            return false;
        }
        double lowest = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z) + OFF_BOTTOM;
        double highest = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - dinosaur.getBbHeight();
        if (highest < lowest) {
            return false;
        }
        float yaw = first.getYRot();
        dinosaur.moveTo(x + level.random.nextDouble(), Mth.clamp(first.getY() + (level.random.nextDouble() - 0.5) * 2.0 * spread, lowest, highest), z + level.random.nextDouble(), yaw, 0.0F);
        dinosaur.yBodyRot = yaw;
        dinosaur.setYHeadRot(yaw);
        return level.noCollision(dinosaur) && !isInTank(level, dinosaur);
    }

    /** Nobody appears by himself in a tank. */
    private static boolean isInTank(ServerLevel level, DinosaurEntity dinosaur) {
        // One that is still being measured may be one.
        return Tank.at(level, dinosaur.blockPosition(), false) != null;
    }

    /** Whether there is sea in this column, with nothing on top of it. */
    public static boolean isSea(ServerLevel level, int x, int z) {
        BlockPos top = new BlockPos(x, level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - 1, z);
        return level.getFluidState(top).is(FluidTags.WATER) && SpawnRules.isSea(level.getNoiseBiome(QuartPos.fromBlock(x), QuartPos.fromBlock(top.getY()), QuartPos.fromBlock(z)));
    }

    /** Whether there is more than water and ice above this place. */
    public static boolean isUnderRock(Level level, BlockPos pos) {
        int top = level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) - 1;
        return top > pos.getY() && !level.getBlockState(pos.atY(top)).is(BlockTags.ICE);
    }

    /** At a depth it likes, all of it in the water. */
    private static double swimmingHeight(ServerLevel level, DinosaurEntity dinosaur, int x, int z) {
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int bottom = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
        double highest = surface - dinosaur.getBbHeight();
        if (surface - bottom < LEAST_WATER || highest < bottom + OFF_BOTTOM || !level.getFluidState(new BlockPos(x, surface - 1, z)).is(FluidTags.WATER)) {
            return Integer.MIN_VALUE;
        }
        double middle = dinosaur.diving().center().y - dinosaur.getY();
        return Objects.requireNonNullElse(SpawnRules.depth(dinosaur.getType()), ANY_DEPTH).choose(level.random, surface, bottom + OFF_BOTTOM + middle, highest + middle) - middle;
    }

    private static double seaFloor(ServerLevel level, DinosaurEntity dinosaur, int x, int z) {
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int bottom = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
        if (surface - bottom < LEAST_WATER || !level.getFluidState(new BlockPos(x, surface - 1, z)).is(FluidTags.WATER)) {
            return Integer.MIN_VALUE;
        }
        return dinosaur.crawls() ? bottom : Math.min(bottom + OFF_BOTTOM + level.random.nextDouble() * CLOSE_TO_BOTTOM, surface - dinosaur.getBbHeight());
    }

    /** On the bottom, or floating at the surface where the water is deeper than that. Always in the water: whoever is put on top of it is a fish on land until it falls in. */
    private static int wadingHeight(ServerLevel level, DinosaurEntity dinosaur, int x, int z) {
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
        int bottom = level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
        return surface - bottom < LEAST_WATER || !level.getFluidState(new BlockPos(x, surface - 1, z)).is(FluidTags.WATER) ? Integer.MIN_VALUE : dinosaur.crawls() ? bottom : Math.max(bottom, surface - Math.max(Mth.floor(dinosaur.swimDepth()), 1));
    }

    /** Any of the floors in this column that are completely dark, or the lowest number there is if there are none. */
    private static int caveFloor(ServerLevel level, BlockPos column) {
        BlockPos.MutableBlockPos pos = column.mutable();
        int floors = 0;
        int chosen = Integer.MIN_VALUE;
        boolean open = false;
        for (int y = column.getY() + CAVE_LOOK; y >= Math.max(column.getY() - CAVE_LOOK, level.getMinBuildHeight()); y--) {
            BlockState state = level.getBlockState(pos.setY(y));
            if (open && state.is(ModTags.CAVE_DINOSAURS_APPEAR_ON) && level.getRawBrightness(pos.above(), 0) == 0 && level.random.nextInt(++floors) == 0) {
                chosen = y + 1;
            }
            open = state.isAir();
        }
        return chosen;
    }

    /** Whether it is in a cave instead of a crack. The floor may be uneven. */
    private static boolean hasRoomToMove(ServerLevel level, DinosaurEntity dinosaur) {
        return level.noCollision(dinosaur, dinosaur.getBoundingBox().inflate(1.0, 0.0, 1.0).move(0.0, 1.0, 0.0));
    }

    /** Whether there is ground or water at about this height from its head to its tail, and no trunk in the way. Leaves do not matter. */
    private static boolean isLevel(ServerLevel level, DinosaurEntity dinosaur, int ground) {
        Vec3 forward = dinosaur.forward();
        Vec3 side = new Vec3(-forward.z, 0.0, forward.x).scale(dinosaur.getBbWidth() / 2.0);
        double reach = dinosaur.bodyRadius();
        int looks = 0;
        int bad = 0;
        for (double along = -reach; along <= reach; along += STEP) {
            for (int across = -1; across <= 1; across++) {
                Vec3 point = dinosaur.position().add(forward.scale(along)).add(side.scale(across));
                int height = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, Mth.floor(point.x), Mth.floor(point.z));
                looks++;
                if (Math.abs(height - ground) > UNEVEN) {
                    bad++;
                }
            }
        }
        return bad <= looks * TOLERANCE;
    }

    /**
     * Whether there is room for a giant: natural ground under it from head to tail, which may slope a little, and nothing it could not step over
     * or walk down. Small trees do not count, they fall as soon as it is there. The neck is above everything but giant trees. And nobody of its
     * size may stand there.
     */
    private static boolean hasRoomForGiant(ServerLevel level, DinosaurEntity dinosaur) {
        double reach = dinosaur.bodyRadius();
        for (DinosaurEntity other : ((DinosaurTracker) level).dinomod$dinosaurs()) {
            if (other.position().subtract(dinosaur.position()).horizontalDistance() < (reach + other.bodyRadius()) * ELBOW_ROOM) {
                return false;
            }
        }
        Vec3 forward = dinosaur.forward();
        double flank = dinosaur.getBbWidth() / 2.0;
        int looks = 0;
        int bad = 0;
        for (double along = -reach; along <= reach; along += STEP) {
            for (double across = -flank; across <= flank; across += STEP) {
                int x = Mth.floor(dinosaur.getX() + forward.x * along - forward.z * across);
                int z = Mth.floor(dinosaur.getZ() + forward.z * along + forward.x * across);
                int ground = groundUnderTree(level, dinosaur, x, z);
                boolean below = Math.abs(along) <= flank;
                looks++;
                if (ground == Integer.MIN_VALUE || Math.abs(ground - dinosaur.getBlockY()) > (below ? UNEVEN : SLOPE)) {
                    if (below) {
                        return false;
                    }
                    bad++;
                }
            }
        }
        return bad <= looks * TOLERANCE;
    }

    /** The highest ground under its box, from which it could step down to the rest, or the lowest number there is if something is in the way. */
    private static int giantHeight(ServerLevel level, DinosaurEntity dinosaur, int x, int z) {
        int highest = groundHeight(level, x, z);
        int flank = Mth.ceil(dinosaur.getBbWidth() / 2.0);
        for (int offsetX = -flank; offsetX <= flank && highest != Integer.MIN_VALUE; offsetX++) {
            for (int offsetZ = -flank; offsetZ <= flank; offsetZ++) {
                int ground = groundUnderTree(level, dinosaur, x + offsetX, z + offsetZ);
                if (ground == Integer.MIN_VALUE) {
                    return ground;
                }
                highest = Math.max(highest, ground);
            }
        }
        return highest;
    }

    /** The natural ground in this column, also below a tree that it walks down, or the lowest number there is if something else stands there. */
    private static int groundUnderTree(ServerLevel level, DinosaurEntity dinosaur, int x, int z) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos(x, level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, x, z) - 1, z);
        BlockState state = level.getBlockState(pos);
        while (!state.is(ModTags.DINOSAURS_APPEAR_ON)) {
            if (!state.isAir() && !dinosaur.trees().clears(level, pos, state)) {
                return Integer.MIN_VALUE;
            }
            state = level.getBlockState(pos.move(0, -1, 0));
        }
        return pos.getY() + 1;
    }

    /** Blocks of water in a column of the sea. */
    static int waterDepth(ServerLevel level, int x, int z) {
        return level.getHeight(Heightmap.Types.WORLD_SURFACE, x, z) - level.getHeight(Heightmap.Types.OCEAN_FLOOR, x, z);
    }

    private static boolean hasLand(ServerLevel level, int x, int z) {
        for (int look = 0; look < SHORE_LOOKS; look++) {
            BlockPos pos = new BlockPos(x + Mth.nextInt(level.random, -SHORE, SHORE), 0, z + Mth.nextInt(level.random, -SHORE, SHORE));
            if (level.isLoaded(pos) && level.getFluidState(pos.atY(level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ()) - 1)).isEmpty()) {
                return true;
            }
        }
        return false;
    }

    /**
     * Puts a big one into the sea on the way to a place, so many blocks away from it, where nobody sees it appear. All the way there has to be deep
     * enough for it, until it is close. Returns false if it did not find anything this time.
     *
     * @param nearest how far from the place at least
     * @param furthest the same at most
     * @param close from here on it does not have to get any closer
     */
    public static boolean settleOnTheWay(ServerLevel level, DinosaurEntity dinosaur, Vec3 goal, double nearest, double furthest, double close) {
        double angle = level.random.nextDouble() * Math.TAU;
        double away = Mth.nextDouble(level.random, nearest, furthest);
        Vec3 way = new Vec3(Math.cos(angle), 0.0, Math.sin(angle));
        int needed = Mth.ceil(dinosaur.getBbHeight()) + LEAST_WATER;
        for (double step = close; step <= away; step += SOUNDING) {
            int x = Mth.floor(goal.x + way.x * step);
            int z = Mth.floor(goal.z + way.z * step);
            if (!level.isLoaded(new BlockPos(x, 0, z)) || !isSea(level, x, z) || waterDepth(level, x, z) < needed) {
                return false;
            }
        }
        return settle(level, dinosaur, SpawnRule.Place.SEA, BlockPos.containing(goal.add(way.scale(away)))) && isAllHidden(level, dinosaur, HIDDEN_NEAREST);
    }

    private static boolean hasWater(ServerLevel level, int x, int z) {
        for (int look = 0; look < SHORE_LOOKS; look++) {
            int waterX = x + Mth.nextInt(level.random, -SHORE, SHORE);
            int waterZ = z + Mth.nextInt(level.random, -SHORE, SHORE);
            BlockPos pos = new BlockPos(waterX, 0, waterZ);
            if (level.isLoaded(pos) && level.getFluidState(pos.atY(level.getHeight(Heightmap.Types.WORLD_SURFACE, waterX, waterZ) - 1)).is(FluidTags.WATER)) {
                return true;
            }
        }
        return false;
    }

    /** Further away than this a player does not get to see what is sent to him from {@code tracked} on, in blocks. */
    static int sight(ServerLevel level, ServerPlayer player, int tracked) {
        return Math.min(Mth.clamp(player.requestedViewDistance(), 2, level.getServer().getPlayerList().getViewDistance()) * 16, tracked);
    }

    /** Whether every player is at least that many blocks away. */
    static boolean isAway(ServerLevel level, DinosaurEntity dinosaur, double nearest) {
        return level.players().stream().allMatch(player -> player.position().subtract(dinosaur.position()).horizontalDistance() >= nearest);
    }

    /** Whether nobody would see it appear: it is far away, behind everyone, or behind something. Never closer than {@code nearest} blocks. */
    public static boolean isHidden(ServerLevel level, DinosaurEntity dinosaur, double nearest) {
        if (!isAway(level, dinosaur, nearest)) {
            return false;
        }
        int tracked = dinosaur.seenFrom();
        Vec3 middle = dinosaur.position().add(0.0, dinosaur.getBbHeight() * 0.5, 0.0);
        Vec3 top = dinosaur.position().add(0.0, Math.max(dinosaur.getBbHeight() * 1.2, dinosaur.getEyeHeight()), 0.0);
        for (ServerPlayer player : level.players()) {
            Vec3 eye = player.getEyePosition();
            if (isInView(level, player, eye, middle, tracked, EDGE_OF_VIEW) && (sees(level, player, eye, middle) || sees(level, player, eye, top))) {
                return false;
            }
        }
        return true;
    }

    /** The same for a giant that comes or goes close to somebody: neither its middle nor its head or tail may be in sight, the way it looks now. */
    public static boolean isAllHidden(ServerLevel level, DinosaurEntity dinosaur, double nearest) {
        if (!isHidden(level, dinosaur, nearest)) {
            return false;
        }
        int tracked = dinosaur.seenFrom();
        Vec3 middle = dinosaur.position().add(0.0, dinosaur.getBbHeight() * 0.5, 0.0);
        Vec3 ahead = Vec3.directionFromRotation(0.0F, dinosaur.getYRot()).scale(dinosaur.bodyRadius());
        for (ServerPlayer player : level.players()) {
            Vec3 eye = player.getEyePosition();
            for (double share = -1.0; share <= 1.0; share += 0.5) {
                Vec3 part = middle.add(ahead.scale(share));
                // Its back may stick out over a slope that hides the rest.
                Vec3 back = part.add(0.0, dinosaur.getBbHeight() * 0.5, 0.0);
                if (isInView(level, player, eye, part, tracked, BEYOND_VIEW) && (sees(level, player, eye, part) || sees(level, player, eye, back))) {
                    return false;
                }
            }
        }
        return true;
    }

    private static boolean isInView(ServerLevel level, ServerPlayer player, Vec3 eye, Vec3 point, int tracked, double edge) {
        Vec3 way = point.subtract(eye);
        return way.horizontalDistance() < sight(level, player, tracked) && way.normalize().dot(player.getLookAngle()) > edge;
    }

    private static boolean sees(ServerLevel level, ServerPlayer player, Vec3 eye, Vec3 point) {
        return level.clip(new ClipContext(eye, point, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, player)).getType() == HitResult.Type.MISS;
    }
}
