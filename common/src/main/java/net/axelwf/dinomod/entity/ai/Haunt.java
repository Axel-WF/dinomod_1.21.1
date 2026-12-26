package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The water nearest to a dinosaur that likes it there, and where that meets the land. Looks around rarely, and only at a few places at a time. */
public final class Haunt {
    private static final int DIRECTIONS = 8;
    private static final double RING_WIDTH = 8.0;
    private static final int RINGS = 6;
    /** How far it sees the nearest water, in blocks, and how exactly. */
    private static final double CLOSE = 12.0;
    private static final double STEP = 2.0;
    /** Ticks between two rings, and between two rounds: at least, and at most that much longer. */
    private static final int RING_INTERVAL = 10;
    private static final int ROUND_INTERVAL = 1200;
    private static final int ROUND_VARIATION = 800;
    /** Anything less deep is a puddle, in blocks. */
    private static final int MIN_DEPTH = 3;
    /** Water this much deeper than its swimming line is worth diving in. */
    private static final double DIVING_ROOM = 2.0;
    /** From this much deeper on the water carries it, also when its surface is a bit lower than a full block. */
    private static final double SWIMMING_ROOM = 1.0;
    /** Highest place above or below it that still counts as near. */
    private static final double MAX_CLIMB = 16.0;
    /** Room around its body in the water, so that it also fits when it stops a bit short, in blocks. */
    private static final double MARGIN = 0.5;
    private static final int CORNERS = 4;

    private final DinosaurEntity dinosaur;
    private @Nullable Spot water;
    private @Nullable Spot shore;
    private @Nullable Spot deepest;
    private @Nullable Spot driest;
    private float firstAngle;
    private int ring;
    private int nextLook;

    public Haunt(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        this.nextLook = dinosaur.getRandom().nextInt(ROUND_VARIATION / 4);
    }

    /** The deepest place it knows nearby. */
    public @Nullable Spot water() {
        return water;
    }

    /** Dry ground next to it. */
    public @Nullable Spot shore() {
        return shore;
    }

    /** Where it gets into the water from here: close by with nothing in between, or else the deepest place it knows. */
    @Nullable Spot nearest() {
        DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
        for (double away = STEP; away <= CLOSE; away += STEP) {
            for (int i = 0; i < DIRECTIONS; i++) {
                Vec3 place = dinosaur.position().add(Vec3.directionFromRotation(0.0F, i * 360.0F / DIRECTIONS).scale(away));
                Spot spot = spotAt(place.x, place.z);
                if (spot != null && isGood(spot) && navigation.canWalkStraightTo(spot.place())) {
                    return spot;
                }
            }
        }
        return water;
    }

    /** Looks for other water as soon as it can, because this one is no good. */
    void forget() {
        water = null;
        shore = null;
        ring = 0;
        nextLook = 0;
    }

    /** Looks at a few places if it is time for that. */
    void lookAround() {
        if (dinosaur.tickCount < nextLook) {
            return;
        }
        if (ring == 0) {
            firstAngle = dinosaur.getRandom().nextFloat() * 360.0F;
            deepest = null;
            driest = null;
            look(dinosaur.position());
        }
        ring++;
        for (int i = 0; i < DIRECTIONS; i++) {
            look(dinosaur.position().add(Vec3.directionFromRotation(0.0F, firstAngle + i * 360.0F / DIRECTIONS).scale(ring * RING_WIDTH)));
        }
        nextLook = dinosaur.tickCount + RING_INTERVAL;
        if (ring == RINGS || deepest != null && driest != null && isDeep(deepest)) {
            ring = 0;
            nextLook += ROUND_INTERVAL + dinosaur.getRandom().nextInt(ROUND_VARIATION);
            water = deepest;
            shore = deepest == null || driest == null ? null : edge(deepest, driest);
        }
    }

    private void look(Vec3 place) {
        Spot spot = spotAt(place.x, place.z);
        if (spot == null || Math.abs(spot.place().y - dinosaur.getY()) > MAX_CLIMB) {
            return;
        }
        if (spot.depth() == 0) {
            driest = driest == null ? spot : driest;
        } else if ((deepest == null || spot.depth() > deepest.depth()) && isGood(spot)) {
            deepest = spot;
        }
    }

    /** Whether that is more than a puddle, and its whole body gets into the water there. On a ledge beside it, it would stand in the dry. */
    private boolean isGood(Spot spot) {
        if (spot.depth() < MIN_DEPTH) {
            return false;
        }
        double shallow = dinosaur.crawls() ? 0.0 : dinosaur.paddleDepth();
        double half = dinosaur.getBbWidth() / 2.0 + MARGIN;
        for (int corner = 0; corner < CORNERS; corner++) {
            Spot beside = spotAt(spot.place().x + (corner % 2 == 0 ? -half : half), spot.place().z + (corner < 2 ? -half : half));
            if (beside == null || beside.depth() <= shallow) {
                return false;
            }
        }
        return true;
    }

    /** The last dry place on the way from land to water. */
    private Spot edge(Spot wet, Spot dry) {
        Spot edge = dry;
        Vec3 from = dry.place();
        Vec3 way = wet.place().subtract(from);
        for (double step = 2.0; step < way.horizontalDistance(); step += 2.0) {
            Vec3 place = from.add(way.scale(step / way.horizontalDistance()));
            Spot spot = spotAt(place.x, place.z);
            if (spot == null || spot.depth() > 0) {
                break;
            }
            edge = spot;
        }
        return edge;
    }

    /** Whether it could go under there. */
    boolean isDeep(Spot spot) {
        return spot.depth() >= dinosaur.swimDepth() + DIVING_ROOM;
    }

    /** Whether it could swim there, and not only stand in it. */
    boolean canSwimIn(Spot spot) {
        return !dinosaur.crawls() && spot.depth() >= dinosaur.swimDepth() + SWIMMING_ROOM;
    }

    /** What the sky sees at a place, or null where nothing is loaded. */
    @Nullable Spot spotAt(double x, double z) {
        return spotAt(dinosaur.level(), x, z);
    }

    public static @Nullable Spot spotAt(Level level, double x, double z) {
        int blockX = Mth.floor(x);
        int blockZ = Mth.floor(z);
        if (!level.hasChunk(blockX >> 4, blockZ >> 4)) {
            return null;
        }
        int top = level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, blockX, blockZ);
        boolean wet = level.getFluidState(new BlockPos(blockX, top - 1, blockZ)).is(FluidTags.WATER);
        return new Spot(new Vec3(x, top, z), wet ? top - level.getHeight(Heightmap.Types.OCEAN_FLOOR, blockX, blockZ) : 0);
    }

    /**
     * @param place at the surface
     * @param depth blocks of water, 0 on land
     */
    public record Spot(Vec3 place, int depth) {
    }
}
