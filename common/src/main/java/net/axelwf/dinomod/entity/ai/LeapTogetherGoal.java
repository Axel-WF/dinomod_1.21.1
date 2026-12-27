package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.List;
import java.util.stream.Stream;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Now and then calm wild ones shoot out of the water one after another, hardly ever where nobody sees it. The first one of the {@link Shoal} says when and where. */
public final class LeapTogetherGoal extends Goal {
    private static final int LOOK_INTERVAL = 20;
    /** How often they do that, one in this many looks: with a player nearby, and without. */
    private static final int OFTEN = 25;
    private static final int SELDOM = 400;
    /** How close he has to be for that, and how far from him they like to come up, in blocks. */
    private static final double AUDIENCE = 64.0;
    private static final double SHOW_DISTANCE = 16.0;
    private static final double TOGETHER = 24.0;
    /** How long they get up speed below the surface, and how much later each of them comes up than the one before, in ticks. */
    private static final int RUN_UP_TICKS = 50;
    private static final int PAUSE = 8;
    /** When it has not made it out of the water by then it gives up. */
    private static final int PATIENCE = 50;
    /** How deep the middle of its body is until it comes up, and how much water there has to be on the whole way, in blocks. */
    private static final double RUN_UP_DEPTH = 5.0;
    private static final int LEAST_WATER = 8;
    /** Where on the way it looks for that. The last one but one is about where they come up. */
    private static final double[] LOOKS = {12.0, 24.0, 34.0, 46.0};
    private static final double SHOW = 34.0;
    private static final int DIRECTIONS = 16;
    /** Turning around costs as much as this many blocks. */
    private static final double TURNING = 12.0;
    private static final float DOWN = 9.0F;
    private static final float STEEPEST = 35.0F;
    private static final float LEAP_PITCH = -58.0F;
    /** How high they leap, in blocks. */
    private static final double LOWEST = 4.0;
    private static final double HIGHEST = 5.0;

    private final DinosaurEntity dinosaur;
    private @Nullable Turn turn;
    private int nextLook;
    private boolean leaped;
    private final int rarity;

    public LeapTogetherGoal(DinosaurEntity dinosaur) {
        this(dinosaur, 1);
    }

    /** @param rarity so many times less often */
    public LeapTogetherGoal(DinosaurEntity dinosaur, int rarity) {
        this.dinosaur = dinosaur;
        this.rarity = rarity;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    /**
     * Whose turn it is.
     *
     * @param yaw where all of them go, in degrees
     * @param at when this one comes up, in game time
     */
    record Turn(float yaw, long at) {
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            Shoal shoal = dinosaur.pack().shoal();
            if (dinosaur.pack().turn() == null && shoal != null && shoal.leader() == dinosaur && isReady(dinosaur)) {
                invite();
            }
        }
        turn = dinosaur.pack().turn();
        return turn != null;
    }

    private static boolean isReady(DinosaurEntity dinosaur) {
        return !dinosaur.isTame() && dinosaur.isDiving() && !dinosaur.isActing() && dinosaur.threat() == null && dinosaur.getTarget() == null && dinosaur.growth().hasReached(GrowthStage.ADOLESCENT);
    }

    private void invite() {
        Player audience = dinosaur.level().getNearestPlayer(dinosaur, AUDIENCE);
        if (dinosaur.getRandom().nextInt(rarity * (audience == null ? SELDOM : OFTEN)) == 0) {
            Vec3 way = findWay(audience);
            if (way != null) {
                start(dinosaur, way);
            }
        }
    }

    /** All that are ready go the same way, and whoever is in front comes up first. */
    static void start(DinosaurEntity first, Vec3 way) {
        List<DinosaurEntity> all = Stream.concat(Stream.of(first), first.pack().mates(TOGETHER).stream()).filter(LeapTogetherGoal::isReady)
            .sorted(Comparator.comparingDouble(one -> -one.position().dot(way))).toList();
        for (int i = 0; i < all.size(); i++) {
            all.get(i).pack().setTurn(new Turn(FreeSteering.yawOf(way), first.level().getGameTime() + RUN_UP_TICKS + (long) i * PAUSE));
        }
    }

    /** The way with enough water that leads past whoever could see it, or about straight on. Null if there is none. */
    private @Nullable Vec3 findWay(@Nullable Player audience) {
        Vec3 center = dinosaur.diving().center();
        Vec3 best = null;
        double lowest = Double.POSITIVE_INFINITY;
        for (int i = 0; i < DIRECTIONS; i++) {
            Vec3 way = dinosaur.forward().yRot((float) (Math.TAU * i / DIRECTIONS));
            double cost = TURNING * (1.0 - way.dot(dinosaur.forward()));
            if (audience != null) {
                cost += Math.abs(center.add(way.scale(SHOW)).subtract(audience.position()).horizontalDistance() - SHOW_DISTANCE);
            }
            if (cost < lowest && isDeep(center, way)) {
                lowest = cost;
                best = way;
            }
        }
        return best;
    }

    private boolean isDeep(Vec3 center, Vec3 way) {
        double surface = SwimRoute.surface(dinosaur, center);
        for (double distance : LOOKS) {
            Vec3 place = center.add(way.scale(distance));
            for (int depth = 1; depth <= LEAST_WATER; depth++) {
                BlockPos pos = BlockPos.containing(place.x, surface - depth + 0.5, place.z);
                if (!dinosaur.level().hasChunkAt(pos) || !dinosaur.level().isWaterAt(pos)) {
                    return false;
                }
            }
            if (!dinosaur.level().getBlockState(BlockPos.containing(place.x, surface + 0.5, place.z)).isAir()) {
                return false;
            }
        }
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return turn != null && dinosaur.threat() == null && (dinosaur.isDiving() || dinosaur.diving().isLeaping()) && (leaped ? dinosaur.diving().isLeaping() : dinosaur.level().getGameTime() < turn.at() + PATIENCE);
    }

    @Override
    public void start() {
        leaped = false;
        dinosaur.diving().limitLeap(Mth.nextDouble(dinosaur.getRandom(), LOWEST, HIGHEST));
    }

    @Override
    public void stop() {
        turn = null;
        dinosaur.pack().setTurn(null);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (turn == null) {
            return;
        }
        leaped |= dinosaur.diving().isLeaping();
        Vec3 center = dinosaur.diving().center();
        double depth = SwimRoute.surface(dinosaur, center) - center.y;
        boolean up = dinosaur.level().getGameTime() >= turn.at();
        float pitch = up ? LEAP_PITCH : (float) Mth.clamp((RUN_UP_DEPTH - depth) * DOWN, -STEEPEST, STEEPEST);
        dinosaur.diving().swim(new Course(turn.yaw(), pitch, dinosaur.diving().motion().sprintSpeed(), false), 0.0);
    }
}
