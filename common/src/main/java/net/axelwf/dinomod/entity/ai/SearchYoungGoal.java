package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.registry.ModTags;
import net.axelwf.dinomod.spawning.SpawnPlaces;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * For a mother that has come to look after her young one, see {@link net.axelwf.dinomod.entity.HandFeeding#young}: swims there, circles around it and
 * looks for whoever is with it, and goes for him if she finds him. Between plants, behind rocks, on land and further away nobody is found, but right
 * beside her young one everybody is. Then she swims off, and is gone once nobody can see her. This has to come before the goal for attacking.
 */
public final class SearchYoungGoal extends Goal {
    private static final int LOOK_INTERVAL = 10;
    /** So many looks in a row somebody has to be in sight until she is sure. */
    private static final int LOOKS = 3;
    /** How long she takes at most until she is there, and how long she searches, in ticks. */
    private static final int WAY_TICKS = 700;
    private static final int SEARCH_TICKS = 600;
    /** Around her young one: where she starts to search, her circle, how far away nobody interests her, and how close to its body everybody does, in blocks. */
    private static final double THERE = 18.0;
    private static final double CIRCLE = 12.0;
    private static final double SIGHT = 24.0;
    private static final double BESIDE = 2.0;
    /** She lets go of somebody who is this far away from it, or out of the water for so many ticks. */
    private static final double SAFE = 40.0;
    /** So long after she found him, in ticks, she lets go of him anyway. Where it is too shallow for her she would wait forever. */
    private static final int FIGHT_TICKS = 1400;
    private static final int OUT_OF_REACH_TICKS = 60;
    private static final int CALL_INTERVAL = 130;
    /** Plants between her and somebody that hide him. */
    private static final int PLANTS = 2;
    /** With so many of them right around him nobody finds him from above either. */
    private static final int COVER = 4;
    /** How close together she looks for shallows on her way out, and how much water she wants to have around her there, in blocks. */
    private static final int SOUNDING = 4;
    private static final double SPARE = 1.0;
    private static final double STEP = 0.5;
    private static final float CIRCLE_STEP = 50.0F * Mth.DEG_TO_RAD;
    private static final float CALM = 0.7F;
    /** How far ahead she goes when she leaves, and from how far away on she may be gone, in blocks. */
    private static final double AWAY = 40.0;
    /** How often she picks the way out, and among how many directions. */
    private static final int WAY_OUT_INTERVAL = 40;
    /** First she goes back to where she came from, because that way is open. This close is close enough, and so long she tries, in blocks and ticks. */
    private static final double HOME = 12.0;
    private static final int HOME_TICKS = 300;
    private static final int DIRECTIONS = 16;
    private static final double GONE = 36.0;

    private enum Phase {
        COMING,
        SEARCHING,
        FIGHTING,
        LEAVING
    }

    private final DinosaurEntity dinosaur;
    private Phase phase = Phase.COMING;
    private @Nullable Player found;
    private @Nullable Vec3 home;
    private @Nullable Vec3 wayOut;
    private int nextWayOut;
    private boolean wasHome;
    private final SeaPilot pilot;
    private int since = -1;
    private int nextLook;
    private int nextCall;
    private int seen;
    private int dryUntil;
    private boolean clockwise;

    public SearchYoungGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        this.pilot = new SeaPilot(dinosaur);
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.handFeeding().young() == null || dinosaur.isTame()) {
            return false;
        }
        if (since < 0) {
            since = dinosaur.tickCount;
            home = dinosaur.position();
            clockwise = dinosaur.getRandom().nextBoolean();
        }
        if (phase == Phase.FIGHTING && isOver()) {
            dinosaur.setTarget(null);
            enter(Phase.LEAVING);
        }
        return dinosaur.getTarget() == null && dinosaur.threat() == null && dinosaur.isDiving();
    }

    /** Whether he got away, or whoever hurt her in between. */
    private boolean isOver() {
        DinosaurEntity young = dinosaur.handFeeding().young();
        if (found == null || dinosaur.getTarget() != found || !found.isAlive() || young == null || !found.closerThan(young.isAlive() ? young : dinosaur, SAFE)) {
            return true;
        }
        if (found.getRootVehicle().isInWater()) {
            dryUntil = dinosaur.tickCount + OUT_OF_REACH_TICKS;
        }
        return dinosaur.tickCount > dryUntil || dinosaur.tickCount - since > FIGHT_TICKS;
    }

    private void enter(Phase next) {
        phase = next;
        since = dinosaur.tickCount;
        seen = 0;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        DinosaurEntity young = dinosaur.handFeeding().young();
        if (young == null) {
            return;
        }
        if (phase != Phase.LEAVING && (!young.isAlive() || young.isRemoved() || young.isTame())) {
            enter(Phase.LEAVING);
        }
        int ticks = dinosaur.tickCount - since;
        double away = dinosaur.position().subtract(young.position()).horizontalDistance();
        switch (phase) {
            case COMING -> {
                Vec3 there = young.diving().center();
                if (!pilot.steer(place -> place.subtract(there).horizontalDistance(), dinosaur.diving().motion().speed())) {
                    dinosaur.diving().swimOver(there, dinosaur.diving().motion().speed());
                }
                if (away < THERE) {
                    enter(Phase.SEARCHING);
                } else if (ticks > WAY_TICKS) {
                    enter(away < SIGHT ? Phase.SEARCHING : Phase.LEAVING);
                }
            }
            case SEARCHING -> {
                circle(young.diving().center());
                call();
                look(young);
                if (phase == Phase.SEARCHING && ticks > SEARCH_TICKS) {
                    enter(Phase.LEAVING);
                }
            }
            default -> leave(young.position(), away, ticks);
        }
    }

    private void circle(Vec3 middle) {
        Vec3 out = dinosaur.diving().center().subtract(middle).multiply(1.0, 0.0, 1.0);
        out = out.lengthSqr() < 1.0 ? dinosaur.forward() : out.normalize();
        Vec3 next = middle.add(out.yRot(clockwise ? -CIRCLE_STEP : CIRCLE_STEP).scale(CIRCLE));
        if (!isDeep(next)) {
            // She turns around where it gets too shallow.
            clockwise = !clockwise;
            next = middle.add(out.yRot(clockwise ? -CIRCLE_STEP : CIRCLE_STEP).scale(CIRCLE));
            if (!isDeep(next)) {
                // Never across her young one.
                next = middle.add(out.scale(CIRCLE * 2.0));
            }
        }
        dinosaur.diving().swimOver(next, dinosaur.diving().motion().speed() * CALM);
    }

    private boolean isDeep(Vec3 place) {
        double half = dinosaur.getBbHeight() / 2.0;
        Vec3 at = new Vec3(place.x, dinosaur.diving().center().y, place.z);
        return isWater(at) && isWater(at.subtract(0.0, half, 0.0));
    }

    private boolean isWater(Vec3 place) {
        return dinosaur.level().getFluidState(BlockPos.containing(place)).is(FluidTags.WATER);
    }

    private void call() {
        if (dinosaur.tickCount >= nextCall && !dinosaur.isActing()) {
            nextCall = dinosaur.tickCount + CALL_INTERVAL;
            if (!dinosaur.perform(DinosaurAction.SEARCH)) {
                dinosaur.perform(DinosaurAction.ROAR);
            }
        }
    }

    private void look(DinosaurEntity young) {
        if (dinosaur.tickCount < nextLook) {
            return;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        Player player = dinosaur.level().getNearestPlayer(young.getX(), young.getY(), young.getZ(), SIGHT, other -> other instanceof Player some && isThere(some, young));
        seen = player == null ? 0 : seen + 1;
        if (player == null || seen < LOOKS) {
            return;
        }
        found = player;
        dryUntil = dinosaur.tickCount + OUT_OF_REACH_TICKS;
        enter(Phase.FIGHTING);
        dinosaur.setTarget(player);
    }

    private boolean isThere(Player player, DinosaurEntity young) {
        return player.canBeSeenAsEnemy() && dinosaur.canAttack(player) && player.getRootVehicle().isInWater() && dinosaur.closestPoint(player.position()).closerThan(player.position(), SIGHT)
            && (young.closestPoint(player.position()).closerThan(player.position(), BESIDE) || !isBetweenPlants(player) && (sees(player.getEyePosition()) || sees(player.position().add(0.0, 0.3, 0.0))));
    }

    private boolean isBetweenPlants(Player player) {
        BlockPos feet = player.blockPosition();
        int plants = 0;
        for (BlockPos pos : BlockPos.betweenClosed(feet.offset(-1, 0, -1), feet.offset(1, 1, 1))) {
            if (dinosaur.level().getBlockState(pos).is(ModTags.HIDES_DIVERS) && ++plants >= COVER) {
                return true;
            }
        }
        return false;
    }

    /** Whether there is neither a wall nor enough plants in between. */
    private boolean sees(Vec3 place) {
        Vec3 eye = dinosaur.getEyePosition();
        if (dinosaur.level().clip(new ClipContext(eye, place, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dinosaur)).getType() != HitResult.Type.MISS) {
            return false;
        }
        Vec3 way = place.subtract(eye);
        int steps = Mth.ceil(way.length() / STEP);
        BlockPos last = null;
        int plants = 0;
        for (int i = 1; i <= steps; i++) {
            BlockPos pos = BlockPos.containing(eye.add(way.scale((double) i / steps)));
            if (!pos.equals(last)) {
                last = pos;
                if (dinosaur.level().getBlockState(pos).is(ModTags.HIDES_DIVERS) && ++plants >= PLANTS) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Back to where she came from, and on from there wherever the sea is open and leads away from her young one. */
    private void leave(Vec3 young, double away, int ticks) {
        Vec3 center = dinosaur.diving().center();
        wasHome |= home == null || ticks > HOME_TICKS || home.subtract(center).horizontalDistance() < HOME;
        if (pilot.steer(place -> wasHome ? -place.subtract(young).horizontalDistance() : place.subtract(home).horizontalDistance(), dinosaur.diving().motion().speed())) {
            wayOut = null;
        } else if (!wasHome) {
            dinosaur.diving().swimOver(home, dinosaur.diving().motion().speed());
        } else {
            if (wayOut == null || dinosaur.tickCount >= nextWayOut && openWater(center, wayOut) < AWAY / 2.0) {
                nextWayOut = dinosaur.tickCount + WAY_OUT_INTERVAL;
                wayOut = findWayOut(young);
            }
            dinosaur.diving().swimOver(center.add(wayOut.scale(AWAY)), dinosaur.diving().motion().speed());
        }
        if (away > GONE && dinosaur.tickCount % LOOK_INTERVAL == 0 && SpawnPlaces.isAllHidden((ServerLevel) dinosaur.level(), dinosaur, SpawnPlaces.HIDDEN_NEAREST)) {
            dinosaur.discard();
        }
    }

    /** The direction with the most open water in it, and among those the one that leads furthest away. */
    private Vec3 findWayOut(Vec3 young) {
        Vec3 center = dinosaur.diving().center();
        Vec3 back = (home == null || home.subtract(young).horizontalDistanceSqr() < 1.0 ? center : home).subtract(young).multiply(1.0, 0.0, 1.0).normalize();
        Vec3 best = back;
        double most = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < DIRECTIONS; i++) {
            Vec3 way = back.yRot(Mth.TWO_PI * i / DIRECTIONS);
            double open = openWater(center, way);
            double score = open + center.add(way.scale(open)).subtract(young).horizontalDistance();
            if (score > most) {
                most = score;
                best = way;
            }
        }
        return best;
    }

    /** Blocks in a direction, at most {@link #AWAY}, with enough water for her. */
    private double openWater(Vec3 center, Vec3 way) {
        double open = 0.0;
        while (open < AWAY && isOpen(center.add(way.scale(open + SOUNDING)))) {
            open += SOUNDING;
        }
        return open;
    }

    /** Whether there is enough water for all of her in this column. Where no world is loaded she is gone as soon as she gets there. */
    private boolean isOpen(Vec3 place) {
        BlockPos pos = BlockPos.containing(place);
        ServerLevel level = (ServerLevel) dinosaur.level();
        if (!level.isLoaded(pos)) {
            return true;
        }
        int surface = level.getHeight(Heightmap.Types.WORLD_SURFACE, pos.getX(), pos.getZ());
        return isWater(new Vec3(place.x, surface - 0.5, place.z)) && surface - level.getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ()) > dinosaur.getBbHeight() + SPARE;
    }
}
