package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.FreeMotion;
import net.axelwf.dinomod.entity.GrowthStage;
import net.axelwf.dinomod.spawning.SpawnPlaces;
import net.axelwf.dinomod.spawning.SpawnRule;
import net.axelwf.dinomod.spawning.SpawnRules;
import net.axelwf.dinomod.zoo.Tank;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Calm wild fish swim as one, see {@link Shoal}. The first one goes from place to place, at the depth its species likes, and each of the others keeps
 * its own place around it. Tame ones that were told to wander go their own ways instead.
 */
public final class ShoalGoal extends Goal {
    private static final SwimRoute ANYWHERE = new SwimRoute(6.0, 20.0, 0.6, 0.7, 0.0F);
    /** In the sea they are always on their way, like in a current. */
    private static final SwimRoute SEA = new SwimRoute(20.0, 40.0, 0.6, 0.4, 0.0F);
    /** For those that stay close to the ground. */
    private static final SwimRoute DEEP = new SwimRoute(4.0, 14.0, 0.6, 0.7, 0.0F).upTo(2.0);
    private static final int LOOK_INTERVAL = 20;
    private static final double ARRIVAL_DISTANCE = 1.5;
    /** The same for a big one, which cannot turn on the spot, in lengths of its body. */
    private static final double BIG_ARRIVAL = 1.5;
    /** Gives up getting somewhere after this. */
    private static final int PATIENCE = 400;
    /** Those close to the ground hang in the water now and then, for this many ticks. */
    private static final int SHORTEST_REST = 100;
    private static final int LONGER_REST = 200;
    /** Share of its normal speed when nothing hurries it. */
    private static final float CALM = 0.6F;
    private static final float TRAVELLING = 1.0F;
    /** How flat a shoal is, as a share of its width. */
    private static final double FLATNESS = 0.4;
    /** It heads for a point this far ahead of its place, so that it swims beside the others and not at them. In blocks, or in lengths of a big one. */
    private static final double AHEAD = 2.0;
    private static final double BIG_AHEAD = 2.5;
    /** Share of its normal speed it gains for every block it is behind, and the most it does. */
    private static final double CATCH_UP = 0.35;
    private static final float MAX_PACE = 2.4F;
    /** The first one swims no more than this many times as fast as the slowest one does without hurrying. */
    private static final float PATIENT = 1.6F;
    /** A grown one slower than this stays where it is, in blocks per second. Then the young one waits beside it. */
    private static final float STANDING = 1.0F;
    /** The first one goes back for a young one that is further away than this, until it is this close again, in blocks. */
    private static final double STRAY = 16.0;
    private static final double FETCHED = 12.0;
    /** How long it goes back at most, and how long it swims on after that before it does so again, in ticks. */
    private static final int FETCH_TICKS = 200;
    private static final int FETCH_PAUSE = 200;
    /** Share of its normal speed while it still turns towards it. Faster than that it would circle around it. */
    private static final float TURNING_BACK = 0.3F;
    private static final float ON_COURSE = 40.0F;
    /** A big one that has to turn further than this to catch up does not hurry, because it turns slower the faster it is, in degrees. */
    private static final float SHARP_TURN = 60.0F;
    /** Room between a grown one and a young one beside it, in blocks. */
    private static final double SIDE = 1.0;
    /** There a boat or a diver is the only thing to look at, so many ways lead past him. Without that hardly any shoal would ever get close enough to be seen well: how often, from how far, and how far beside him, in blocks. */
    private static final float CURIOSITY = 0.5F;
    private static final double NOTICED = 64.0;
    private static final double CLOSEST = 2.0;
    private static final double CLOSE = 14.0;
    /** One of those that do that jumps out of the water once in so many of its own ticks. */
    private static final int SKIP_PAUSE = 300;

    private final DinosaurEntity dinosaur;
    private final SwimRoute route;
    private final boolean deep;
    private final boolean skips;
    /** Its place in the shoal, seen from the first one, where 1 is the edge. */
    private final Vec3 offset;
    private @Nullable Vec3 place;
    /** The young one it goes back for. */
    private @Nullable DinosaurEntity stray;
    private int fetchUntil;
    private int nextFetch;
    private float pace = CALM;
    private int nextLook;
    private int until;
    private int restUntil;

    /**
     * @param deep whether it stays close to the ground
     * @param skips whether it jumps out of the water now and then
     */
    public ShoalGoal(DinosaurEntity dinosaur, boolean deep, boolean skips) {
        this.dinosaur = dinosaur;
        this.deep = deep;
        this.skips = skips;
        this.route = deep ? DEEP : ANYWHERE;
        RandomSource random = dinosaur.getRandom();
        Vec3 way = new Vec3(random.nextGaussian(), random.nextGaussian(), random.nextGaussian()).normalize();
        this.offset = way.scale(Math.cbrt(random.nextDouble())).multiply(1.0, FLATNESS, 1.0);
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        // One that can also walk goes down again from the surface.
        return dinosaur.residing().roamsFreely() && (dinosaur.isDiving() || !dinosaur.diving().isAquatic() && dinosaur.diving().isSwimming());
    }

    @Override
    public void start() {
        place = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL + dinosaur.getRandom().nextInt(LOOK_INTERVAL);
            dinosaur.pack().setShoal(dinosaur.isTame() ? null : Shoal.of(dinosaur));
            DinosaurEntity before = stray;
            stray = dinosaur.tickCount < nextFetch ? null : findStray();
            if (stray != null && before == null) {
                fetchUntil = dinosaur.tickCount + FETCH_TICKS;
            } else if (stray != null && dinosaur.tickCount >= fetchUntil) {
                stray = null;
                nextFetch = dinosaur.tickCount + FETCH_PAUSE;
            }
        }
        if (skips && !dinosaur.isTame() && dinosaur.getRandom().nextInt(SKIP_PAUSE) == 0) {
            dinosaur.diving().skip();
        }
        dinosaur.diving().stayInWater();
        Shoal shoal = dinosaur.pack().shoal();
        // One on the other side of the glass of a tank is not followed.
        if (shoal != null && shoal.leader() != dinosaur && shoal.leader().isAlive() && dinosaur.residing().mayGoTo(shoal.leader().diving().center())) {
            follow(shoal);
        } else {
            lead();
        }
    }

    private void follow(Shoal shoal) {
        DinosaurEntity leader = shoal.leader();
        Vec3 forward = leader.forward();
        Vec3 wanted = placeBeside(leader, shoal.spread());
        if (leader.diving().isLeaping()) {
            // Or it would follow out of the water.
            wanted = new Vec3(wanted.x, dinosaur.diving().center().y, wanted.z);
        }
        if (isWithParent(leader) && leader.diving().speed() < STANDING) {
            dinosaur.diving().swimTowards(wanted, dinosaur.diving().motion().speed());
            return;
        }
        double behind = wanted.subtract(dinosaur.diving().center()).dot(forward);
        Vec3 ahead = wanted.add(forward.scale(Math.max(AHEAD, BIG_AHEAD * dinosaur.bodyRadius())));
        boolean turning = !dinosaur.isSmallSwimmer() && Mth.degreesDifferenceAbs(dinosaur.getYRot(), FreeSteering.yawOf(ahead.subtract(dinosaur.diving().center()))) > SHARP_TURN;
        dinosaur.diving().swimThrough(ahead, dinosaur.diving().motion().speed() * (float) Math.clamp(leader.diving().speed() / dinosaur.diving().motion().speed() + behind * CATCH_UP, CALM * 0.5, turning ? 1.0F : MAX_PACE));
    }

    /** Its place in the shoal. Where that is not in the water, like in a narrow stream, it swims right behind the first one. */
    private Vec3 placeBeside(DinosaurEntity leader, double spread) {
        Vec3 middle = leader.diving().center();
        Vec3 wanted = middle.add(isWithParent(leader) ? beside(leader) : offset.scale(spread));
        if (isWater(wanted)) {
            return wanted;
        }
        Vec3 level = new Vec3(wanted.x, middle.y, wanted.z);
        return isWater(level) ? level : middle;
    }

    private boolean isWithParent(DinosaurEntity leader) {
        return !dinosaur.isSmallSwimmer() && !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT) && leader.growth().hasReached(GrowthStage.ADOLESCENT);
    }

    /** On one side of it, behind its shoulder. */
    private Vec3 beside(DinosaurEntity leader) {
        Vec3 forward = leader.forward();
        double side = Math.signum(offset.x) * (leader.getBbWidth() + dinosaur.getBbWidth() + SIDE);
        return new Vec3(-forward.z * side, 0.0, forward.x * side).add(forward.scale(-Math.abs(offset.z) * leader.getBbWidth()));
    }

    private boolean isWater(Vec3 there) {
        return dinosaur.level().isWaterAt(BlockPos.containing(there)) && dinosaur.residing().mayGoTo(there);
    }

    private @Nullable DinosaurEntity findStray() {
        Shoal shoal = dinosaur.pack().shoal();
        if (shoal == null || shoal.leader() != dinosaur || dinosaur.isSmallSwimmer() || !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT)) {
            return null;
        }
        double far = stray == null ? STRAY : FETCHED;
        return dinosaur.pack().mates(Shoal.lost(dinosaur)).stream()
            .filter(mate -> mate.pack().shoal() == shoal && !mate.isTame() && mate.isDiving() && !mate.growth().hasReached(GrowthStage.ADOLESCENT) && !mate.closerThan(dinosaur, far) && dinosaur.residing().mayGoTo(mate.diving().center()))
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
    }

    private void lead() {
        if (stray != null) {
            // It stands still by now, because it thinks that it is lost.
            restUntil = 0;
            place = null;
            Vec3 there = stray.diving().center();
            float off = Mth.degreesDifferenceAbs(dinosaur.getYRot(), FreeSteering.yawOf(there.subtract(dinosaur.diving().center())));
            dinosaur.diving().swimThrough(there, dinosaur.diving().motion().speed() * (off > ON_COURSE ? TURNING_BACK : 1.0F));
            return;
        }
        if (dinosaur.tickCount < restUntil) {
            return;
        }
        FreeMotion motion = dinosaur.diving().motion();
        if (place != null && deep && place.distanceTo(dinosaur.diving().center()) < ARRIVAL_DISTANCE && dinosaur.getRandom().nextBoolean()) {
            restUntil = dinosaur.tickCount + SHORTEST_REST + dinosaur.getRandom().nextInt(LONGER_REST);
            place = null;
            return;
        }
        if (place == null || dinosaur.tickCount >= until || place.distanceTo(dinosaur.diving().center()) < Math.max(ARRIVAL_DISTANCE, BIG_ARRIVAL * dinosaur.bodyRadius())) {
            place = next();
            until = dinosaur.tickCount + PATIENCE;
        }
        if (place != null) {
            Shoal shoal = dinosaur.pack().shoal();
            dinosaur.diving().swimThrough(place, Math.min(motion.speed() * pace, shoal == null ? Float.MAX_VALUE : shoal.slowest() * PATIENT));
        }
    }

    private @Nullable Vec3 next() {
        pace = CALM;
        Tank tank = dinosaur.residing().tank();
        if (tank != null) {
            return tank.randomPlace(dinosaur.getRandom(), Mth.ceil(dinosaur.bodyRadius()));
        }
        if (deep || dinosaur.isTame() || !SpawnPlaces.isSea((ServerLevel) dinosaur.level(), dinosaur.getBlockX(), dinosaur.getBlockZ())) {
            return route.next(dinosaur);
        }
        pace = TRAVELLING;
        SpawnRule.Depth depth = SpawnRules.depth(dinosaur.getType());
        Player visitor = dinosaur.getRandom().nextFloat() < CURIOSITY ? dinosaur.level().getNearestPlayer(dinosaur, NOTICED) : null;
        Vec3 past = visitor == null ? null : SEA.past(dinosaur, visitor.position(), CLOSEST, CLOSE, depth);
        return past == null ? SEA.next(dinosaur, depth) : past;
    }
}
