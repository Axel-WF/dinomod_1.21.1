package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Flit;
import net.axelwf.dinomod.entity.Flitting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * The whole life of something small that flies, see {@link Flit}: from place to place, resting, sleeping, coming for food and getting away. Those
 * that live on the ground only do the last one, and now and then the whole flock sits in a tree for a while. It looks for the next place when it
 * has reached the last one, and does next to nothing in between.
 */
public final class FlitGoal extends Goal {
    private static final int TRIES = 6;
    private static final int SPOT_TRIES = 16;
    /** How far down it looks for the ground, in blocks. */
    private static final int LOOK_DOWN = 14;
    private static final int LOOK_UP = 3;
    private static final double SPOT_DISTANCE = 9.0;
    private static final double ARRIVAL_DISTANCE = 0.7;
    private static final double SEAT_DISTANCE = 0.45;
    /** Gives up getting somewhere after this. */
    private static final int PATIENCE = 160;
    private static final int LOOK_INTERVAL = 10;
    /** How close it lets somebody come who does not sneak, in blocks, and how far it gets away. */
    private static final double SHY = 2.5;
    private static final double SAFE_DISTANCE = 20.0;
    private static final double AWAY = 9.0;
    private static final double UP = 5.0;
    private static final int LONGEST_FLIGHT = 400;
    /** From how far away it comes for food, and how far from his eyes it stops, in blocks. */
    private static final double TEMPTED = 9.0;
    private static final double IN_FRONT = 1.3;
    /** Swarms and flocks stay about this close together, in blocks. */
    private static final double SIGHT = 24.0;
    private static final double TOGETHER = 6.0;
    /** Seconds until one of them takes off without a reason, on average. The rest of the flock comes along. */
    private static final int WALK = 600;

    private final DinosaurEntity dinosaur;
    private @Nullable Vec3 place;
    private @Nullable Seat seat;
    private @Nullable LivingEntity danger;
    private @Nullable Player feeder;
    private int until;
    private int nextLook;
    private int restAt;
    private int landAt;
    private int fleeUntil;
    /** Whether it has sat in a tree for long enough, and goes back to the ground. */
    private boolean descends;

    public FlitGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    private Flitting flitting() {
        return dinosaur.flitting();
    }

    private Flit flit() {
        return flitting().flit();
    }

    @Override
    public boolean canUse() {
        if (!flit().walks()) {
            return true;
        }
        return dinosaur.isAirborne() || flitting().isPerched() || dinosaur.threat() != null || !dinosaur.isTame() && isTimeToFly();
    }

    /** The first one of a flock decides, and the others see it. */
    private boolean isTimeToFly() {
        if (dinosaur.getRandom().nextInt(reducedTickDelay(LOOK_INTERVAL * 2)) != 0 || !dinosaur.onGround()) {
            return false;
        }
        return dinosaur.pack().mates(SIGHT).stream().anyMatch(mate -> mate.flitting().hasJustTakenOff()) || dinosaur.getRandom().nextInt(WALK) == 0;
    }

    /** Whoever lives on the ground is done as soon as it stands there again. */
    @Override
    public boolean canContinueToUse() {
        return !flit().walks() || dinosaur.isAirborne() || flitting().isPerched();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        dinosaur.getNavigation().stop();
        place = null;
        seat = null;
        descends = false;
        restAt = flit().walks() ? 0 : dinosaur.tickCount + seconds(flit().air());
        if (flit().walks()) {
            landAt = dinosaur.tickCount + seconds(flit().air());
            flitting().takeOff();
        }
    }

    @Override
    public void stop() {
        seat = null;
        place = null;
        dinosaur.stopIdling();
    }

    private int seconds(int average) {
        return 20 * (average / 2 + dinosaur.getRandom().nextInt(average + 1));
    }

    @Override
    public void tick() {
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            lookAround();
        }
        if (flitting().isPerched()) {
            if (danger == null && feeder == null && (dinosaur.tickCount < until || !flit().isAwake(dinosaur.level())) && seat != null && seat.isStillThere(dinosaur.level())) {
                return;
            }
            seat = null;
            restAt = flit().walks() ? 0 : dinosaur.tickCount + seconds(flit().air());
            place = null;
            flitting().takeOff();
        } else if (!flit().walks()) {
            flitting().takeOff();
        } else if (!dinosaur.isAirborne()) {
            return;
        }
        if (danger != null) {
            flee();
        } else if (feeder != null) {
            Vec3 there = feeder.getEyePosition().add(feeder.getLookAngle().multiply(1.0, 0.0, 1.0).normalize().scale(IN_FRONT)).subtract(0.0, 0.3, 0.0);
            flitting().flyTo(there, flitting().motion().speed());
        } else if (dinosaur.tickCount >= restAt || !flit().isAwake(dinosaur.level())) {
            rest();
        } else {
            roam();
        }
    }

    private void lookAround() {
        Level level = dinosaur.level();
        LivingEntity threat = dinosaur.threat();
        if (threat != null && (!threat.isAlive() || !dinosaur.closerThan(threat, SAFE_DISTANCE) || danger != null && dinosaur.tickCount >= fleeUntil)) {
            dinosaur.calmDown();
            threat = null;
        }
        Player player = level.getNearestPlayer(dinosaur, TEMPTED);
        boolean tempts = threat == null && player != null && (dinosaur.food().isFavorite(player.getMainHandItem()) || dinosaur.food().isFavorite(player.getOffhandItem()));
        feeder = tempts && !flit().walks() ? player : null;
        boolean scares = !tempts && player != null && !dinosaur.isTame() && !player.isCreative() && !player.isSpectator() && dinosaur.closerThan(player, player.isShiftKeyDown() ? SHY * 0.4 : SHY);
        LivingEntity now = threat != null ? threat : scares ? player : null;
        if (now != null && danger == null) {
            fleeUntil = dinosaur.tickCount + LONGEST_FLIGHT;
            place = null;
            seat = null;
        }
        danger = now;
    }

    private void flee() {
        landAt = dinosaur.tickCount + seconds(flit().air());
        if (place == null || flitting().wasBlocked() || hasArrived()) {
            Vec3 away = dinosaur.position().subtract(danger.position()).multiply(1.0, 0.0, 1.0);
            away = away.lengthSqr() < 0.01 ? dinosaur.forward() : away.normalize();
            place = null;
            for (int i = 0; i < TRIES && place == null; i++) {
                Vec3 there = dinosaur.position().add(away.yRot((dinosaur.getRandom().nextFloat() - 0.5F) * i * 0.8F).scale(AWAY)).add(0.0, UP - i, 0.0);
                place = isFree(there) ? there : null;
            }
            if (place == null) {
                place = dinosaur.position().add(0.0, 1.0, 0.0);
            }
        }
        flitting().flyTo(place, flitting().motion().sprintSpeed());
    }

    private boolean hasArrived() {
        return place.distanceToSqr(dinosaur.position()) < ARRIVAL_DISTANCE * ARRIVAL_DISTANCE;
    }

    private void roam() {
        if (place == null || dinosaur.tickCount >= until || flitting().wasBlocked()) {
            next();
        } else if (hasArrived() && until > dinosaur.tickCount + flit().hover() * 2) {
            // It only moves on after a while.
            until = dinosaur.tickCount + (flit().hover() == 0 ? 0 : dinosaur.getRandom().nextInt(flit().hover() * 2));
        }
        if (place != null) {
            flitting().flyTo(place, flitting().motion().speed());
        }
    }

    private void next() {
        until = dinosaur.tickCount + PATIENCE;
        Vec3 middle = middle();
        RandomSource random = dinosaur.getRandom();
        place = null;
        for (int i = 0; i < TRIES; i++) {
            Vec3 there = middle.add((random.nextDouble() - 0.5) * 2.0 * flit().reach(), 0.0, (random.nextDouble() - 0.5) * 2.0 * flit().reach());
            BlockPos below = below(there);
            if (below == null) {
                continue;
            }
            there = new Vec3(there.x, below.getY() + 1.0 + Mth.nextDouble(random, flit().low(), flit().high()), there.z);
            if (isFree(there)) {
                place = there;
                if (flit().likes() == null || dinosaur.level().getBlockState(below).is(flit().likes())) {
                    return;
                }
            }
        }
    }

    /** Around here, unless the others or its home are too far away. */
    private Vec3 middle() {
        if (dinosaur.hasRestriction() && !dinosaur.isWithinRestriction()) {
            return dinosaur.position().lerp(Vec3.atBottomCenterOf(dinosaur.getRestrictCenter()), 0.5);
        }
        DinosaurEntity first = dinosaur;
        List<DinosaurEntity> mates = dinosaur.pack().mates(SIGHT);
        for (DinosaurEntity mate : mates) {
            first = mate.getId() < first.getId() ? mate : first;
        }
        return first.closerThan(dinosaur, TOGETHER) ? dinosaur.position() : dinosaur.position().lerp(first.position(), 0.6);
    }

    /** The first block below this place, also a plant or water, or null if there is none in sight. */
    private @Nullable BlockPos below(Vec3 there) {
        Level level = dinosaur.level();
        BlockPos.MutableBlockPos pos = BlockPos.containing(there).above(LOOK_UP).mutable();
        if (!level.isLoaded(pos)) {
            return null;
        }
        boolean open = false;
        for (int i = 0; i < LOOK_DOWN + LOOK_UP; i++, pos.move(Direction.DOWN)) {
            if (level.getBlockState(pos).isAir()) {
                open = true;
            } else if (open) {
                return pos.immutable();
            }
        }
        return null;
    }

    /** Whether it gets there straight, and has room. */
    private boolean isFree(Vec3 there) {
        Level level = dinosaur.level();
        BlockPos pos = BlockPos.containing(there);
        return level.isLoaded(pos) && level.getFluidState(pos).isEmpty() && level.noBlockCollision(dinosaur, dinosaur.getBoundingBox().move(there.subtract(dinosaur.position())))
            && level.clip(new ClipContext(dinosaur.position().add(0.0, dinosaur.getBbHeight() * 0.5, 0.0), there.add(0.0, dinosaur.getBbHeight() * 0.5, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dinosaur)).getType() == HitResult.Type.MISS;
    }

    /** Heads for a seat, or goes on flying until it finds one. Without a tree around, a bird goes back to the ground. */
    private void rest() {
        descends |= flit().walks() && dinosaur.tickCount >= landAt;
        if (seat != null && (dinosaur.tickCount >= until || flitting().wasBlocked() && dinosaur.position().distanceToSqr(seat.place) > 1.0)) {
            seat = null;
        }
        if (seat == null && dinosaur.tickCount % LOOK_INTERVAL == 0) {
            seat = findSeat(descends ? Set.of(Flit.Spot.GROUND) : flit().spots());
            until = seat == null ? until : dinosaur.tickCount + PATIENCE;
        }
        if (seat == null) {
            roam();
            return;
        }
        if (dinosaur.position().distanceToSqr(seat.place) > SEAT_DISTANCE * SEAT_DISTANCE) {
            flitting().flyTo(seat.place, flitting().motion().speed());
            return;
        }
        if (flit().walks() && seat.spot == Flit.Spot.GROUND) {
            // Without a place to go to it comes down.
            return;
        }
        flitting().sitDown(seat.place, seat.yaw);
        until = dinosaur.tickCount + seconds(flit().rest());
        descends = flit().walks();
    }

    private @Nullable Seat findSeat(Set<Flit.Spot> wanted) {
        RandomSource random = dinosaur.getRandom();
        for (int i = 0; i < SPOT_TRIES; i++) {
            Vec3 near = dinosaur.position().add((random.nextDouble() - 0.5) * 2.0 * SPOT_DISTANCE, 0.0, (random.nextDouble() - 0.5) * 2.0 * SPOT_DISTANCE);
            Seat found = wanted.contains(Flit.Spot.TRUNK) ? onTrunk(near, random) : null;
            if (found == null) {
                found = onTop(near, wanted);
            }
            if (found != null && isInSight(found.place)) {
                return found;
            }
        }
        return null;
    }

    private boolean isInSight(Vec3 there) {
        Vec3 eye = dinosaur.position().add(0.0, dinosaur.getBbHeight() * 0.5, 0.0);
        return dinosaur.level().clip(new ClipContext(eye, there.add(0.0, 0.1, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, dinosaur)).getType() == HitResult.Type.MISS;
    }

    private @Nullable Seat onTop(Vec3 near, Set<Flit.Spot> wanted) {
        BlockPos pos = below(near);
        if (pos == null) {
            return null;
        }
        Level level = dinosaur.level();
        BlockState state = level.getBlockState(pos);
        if (!state.getFluidState().isEmpty()) {
            return null;
        }
        VoxelShape solid = state.getCollisionShape(level, pos);
        Flit.Spot spot = state.is(BlockTags.LEAVES) ? Flit.Spot.LEAVES : solid.isEmpty() ? Flit.Spot.PLANT : Flit.Spot.GROUND;
        VoxelShape shape = solid.isEmpty() ? state.getShape(level, pos) : solid;
        if (!wanted.contains(spot) || shape.isEmpty()) {
            return null;
        }
        Vec3 middle = shape.bounds().getCenter();
        double top = shape.max(Direction.Axis.Y) - (spot == Flit.Spot.PLANT ? 0.1 : 0.0);
        return new Seat(new Vec3(pos.getX() + middle.x, pos.getY() + top, pos.getZ() + middle.z), dinosaur.getRandom().nextFloat() * 360.0F, spot, pos, state);
    }

    private @Nullable Seat onTrunk(Vec3 near, RandomSource random) {
        Level level = dinosaur.level();
        BlockPos pos = BlockPos.containing(near.x, near.y + Mth.nextInt(random, -LOOK_UP, LOOK_UP), near.z);
        // A trunk is thin, so it looks along a line and not only at one block.
        Direction way = Direction.Plane.HORIZONTAL.getRandomDirection(random);
        for (int i = 0; i < SPOT_DISTANCE; i++) {
            BlockPos next = pos.relative(way);
            if (!level.isLoaded(next) || !level.getBlockState(pos).isAir()) {
                return null;
            }
            BlockState state = level.getBlockState(next);
            if (state.is(BlockTags.LOGS)) {
                Vec3 place = Vec3.atBottomCenterOf(pos).add(Vec3.atLowerCornerOf(way.getNormal()).scale(0.5 - dinosaur.getBbWidth() / 2.0 - 0.01)).add(0.0, 0.2, 0.0);
                // It hangs there with its belly to the bark and its head down.
                return new Seat(place, way.getOpposite().toYRot(), Flit.Spot.TRUNK, next, state);
            }
            pos = next;
        }
        return null;
    }

    /** @param on what holds it */
    private record Seat(Vec3 place, float yaw, Flit.Spot spot, BlockPos on, BlockState state) {
        private boolean isStillThere(Level level) {
            return level.getBlockState(on).is(state.getBlock());
        }
    }
}
