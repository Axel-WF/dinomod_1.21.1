package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Moves calm wild ones as a group, without a leader. Each only looks at the mates around it and follows the three rules of a flock:
 * keep apart, walk the way the others walk, and stay with them. Now and then one sets off, the ones next to it join in,
 * and after a while they all stop to rest. In between it catches up when it was left behind, and steps aside when it stands in another one.
 * In a pen, or when it was told to wander, it only does the latter, because there everybody goes its own way, see {@link StrollGoal}.
 */
public final class HerdGoal extends Goal {
    /** In blocks. */
    private static final double SIGHT = 40.0;
    /** How far apart they want to walk, as a share of both their sizes. */
    private static final double SPACING = 0.65;
    /** How long the whole herd rests, on average, and how long it walks, in ticks. */
    private static final int REST_TICKS = 500;
    private static final int MIN_WALK = 300;
    private static final int MORE_WALK = 500;
    /** Nobody stops at exactly the same time. */
    private static final int STRAGGLE = 60;
    /** How long it rests at least before it joins others again. */
    private static final int BREAK_TICKS = 100;
    /** One in this many looks it joins a mate that has set off. */
    private static final int JOIN_CHANCE = 4;
    private static final int LOOK_INTERVAL = 5;
    /** Weight of each rule. The way it already goes counts as 1. */
    private static final double KEEP_APART = 2.5;
    private static final double SAME_WAY = 1.0;
    private static final double STAY_TOGETHER = 1.2;
    /** The same for the way to its nest, for every time its range beyond this share of it. */
    private static final double HOMESICK = 4.0;
    private static final double HOME = 0.5;
    /** How quickly they agree on where to go. */
    private static final double AGREEMENT = 0.15;
    /** How much its way bends by chance with every look, in degrees. */
    private static final float MEANDER = 4.0F;
    /** How far ahead it looks for walls, cliffs and water, in blocks at scale 1, and the turns it tries to get around them, in degrees. */
    private static final double LOOK_AHEAD = 12.0;
    private static final float[] TURNS = {0.0F, 25.0F, -25.0F, 50.0F, -50.0F, 80.0F, -80.0F, 120.0F, -120.0F, 180.0F};
    /** Whoever is behind walks faster, and whoever is in front slower. */
    private static final double MAX_PACE = 1.5;
    /** How far in front of or behind the middle of the others it may be without hurrying or waiting, from 0 to 1. Otherwise they walk in a line like soldiers. */
    private static final double DEPTH = 0.7;
    private static final double MIN_PACE = 0.8;
    /** Left behind when this many times further from the others than it likes to be. */
    private static final double LEFT_BEHIND = 1.6;
    private static final int CATCH_UP_TICKS = 300;
    /** How crowded it has to be to step aside, and how much better that has to get, from 0 to about 1. */
    private static final double CROWDED = 0.4;
    private static final double ROOMY = 0.1;
    private static final int STEP_ASIDE_TICKS = 80;

    private final DinosaurEntity dinosaur;
    private final double speed;
    private Vec3 way = Vec3.ZERO;
    /** Right ahead, and how fast it goes there. */
    private @Nullable Vec3 place;
    private double pace;
    private Reason reason = Reason.WALK;
    private int until;
    private int restUntil;
    private int nextLook;

    /** @param speed its pace in the middle of the herd */
    public HerdGoal(DinosaurEntity dinosaur, double speed) {
        this.dinosaur = dinosaur;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!dinosaur.residing().roams() || dinosaur.tickCount < nextLook) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL + dinosaur.getRandom().nextInt(LOOK_INTERVAL);
        List<DinosaurEntity> mates = mates();
        if (mates.isEmpty()) {
            return false;
        }
        reason = Reason.WALK;
        boolean penned = dinosaur.residing().isSettled();
        DinosaurEntity walking = penned ? null : mates.stream().filter(mate -> mate.pack().way() != null).findAny().orElse(null);
        RandomSource random = dinosaur.getRandom();
        if (walking != null) {
            if (dinosaur.tickCount < restUntil || random.nextInt(JOIN_CHANCE) != 0) {
                return false;
            }
            way = walking.pack().way();
            until = dinosaur.tickCount + walking.pack().ticksToWalk() + random.nextInt(STRAGGLE);
            return true;
        }
        if (!penned && center(mates).subtract(dinosaur.position()).horizontalDistance() > comfort(mates) * LEFT_BEHIND) {
            reason = Reason.CATCH_UP;
            until = dinosaur.tickCount + CATCH_UP_TICKS;
            return true;
        }
        if (keepApart(mates).length() > CROWDED) {
            reason = Reason.STEP_ASIDE;
            until = dinosaur.tickCount + STEP_ASIDE_TICKS;
            return true;
        }
        // Each of them may be the first, so the chance is shared.
        if (penned || dinosaur.tickCount < restUntil || random.nextInt(Math.max(REST_TICKS * (mates.size() + 1) / LOOK_INTERVAL, 1)) != 0) {
            return false;
        }
        way = Vec3.directionFromRotation(0.0F, random.nextFloat() * 360.0F);
        until = dinosaur.tickCount + MIN_WALK + random.nextInt(MORE_WALK);
        return true;
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.residing().roams() && dinosaur.tickCount < until;
    }

    @Override
    public void start() {
        nextLook = 0;
        place = null;
        dinosaur.getNavigation().stop();
    }

    @Override
    public void stop() {
        dinosaur.pack().rest();
        dinosaur.getNavigation().stop();
        if (reason == Reason.WALK) {
            restUntil = dinosaur.tickCount + BREAK_TICKS;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            look();
        }
        if (place != null) {
            dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, pace);
        }
    }

    private void look() {
        List<DinosaurEntity> mates = mates();
        if (mates.isEmpty()) {
            until = 0;
            return;
        }
        Vec3 toOthers = center(mates).subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        double comfort = comfort(mates);
        Vec3 apart = keepApart(mates);
        if (reason == Reason.STEP_ASIDE) {
            place = apart.length() < ROOMY ? null : findWay(apart.normalize());
            pace = MIN_PACE;
            until = place == null ? 0 : until;
            return;
        }
        if (reason == Reason.CATCH_UP) {
            if (toOthers.horizontalDistance() < comfort) {
                until = 0;
            } else if (dinosaur.getNavigation().isDone()) {
                Vec3 middle = dinosaur.position().add(toOthers);
                dinosaur.getNavigation().moveTo(middle.x, middle.y, middle.z, speed * MAX_PACE);
            }
            return;
        }
        Vec3 others = sameWay(mates);
        way = way.scale(1.0 - AGREEMENT).add(others.scale(AGREEMENT)).yRot((dinosaur.getRandom().nextFloat() - 0.5F) * 2.0F * MEANDER * Mth.DEG_TO_RAD).normalize();
        Vec3 pull = toOthers.normalize().scale(Mth.clamp(toOthers.length() / comfort - 1.0, 0.0, 1.5));
        Vec3 home = homewards();
        way = home.equals(Vec3.ZERO) ? way : way.add(home.scale(AGREEMENT)).normalize();
        Vec3 wish = way.add(apart.scale(KEEP_APART)).add(others.scale(SAME_WAY)).add(pull.scale(STAY_TOGETHER)).add(home).normalize();
        place = findWay(wish);
        if (place == null) {
            until = 0;
            return;
        }
        dinosaur.pack().walk(way, until);
        // Positive when the others are ahead.
        double behind = toOthers.dot(way) / comfort;
        pace = speed * Mth.clamp(1.0 + behind - Mth.clamp(behind, -DEPTH, DEPTH), MIN_PACE, MAX_PACE);
    }

    /** To the nest it lives at, the more the further away it is. Zero without one, or close to it. */
    private Vec3 homewards() {
        double beyond = dinosaur.nesting().distance() / dinosaur.nesting().range() - HOME;
        return beyond <= 0.0 || dinosaur.nesting().home() == null ? Vec3.ZERO
            : Vec3.atCenterOf(dinosaur.nesting().home()).subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).normalize().scale(beyond * HOMESICK);
    }

    /** Away from everyone closer than it likes, the more the closer they are. */
    private Vec3 keepApart(List<DinosaurEntity> mates) {
        Vec3 away = Vec3.ZERO;
        for (DinosaurEntity mate : mates) {
            Vec3 offset = dinosaur.position().subtract(mate.position()).multiply(1.0, 0.0, 1.0);
            double spacing = (dinosaur.bodyRadius() + mate.bodyRadius()) * SPACING;
            if (offset.length() < spacing) {
                away = away.add(offset.normalize().scale(1.0 - offset.length() / spacing));
            }
        }
        return away;
    }

    /** The way that those around it walk, on average. Zero if none of them does. */
    private static Vec3 sameWay(List<DinosaurEntity> mates) {
        Vec3 sum = Vec3.ZERO;
        for (DinosaurEntity mate : mates) {
            Vec3 way = mate.pack().way();
            sum = way == null ? sum : sum.add(way);
        }
        return sum.normalize();
    }

    /** A place ahead that it can walk to in a straight line, as close to its wish as possible. When it has to turn a lot, that is its new way. */
    private @Nullable Vec3 findWay(Vec3 wish) {
        DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
        // There is not that much room in a pen.
        double distance = dinosaur.residing().isSettled() ? dinosaur.bodyRadius() * 2.0 : LOOK_AHEAD * dinosaur.getScale();
        for (float turn : TURNS) {
            Vec3 direction = wish.yRot(turn * Mth.DEG_TO_RAD);
            Vec3 ahead = dinosaur.position().add(direction.scale(distance));
            if (dinosaur.residing().mayGoTo(ahead) && navigation.canWalkStraightTo(ahead)) {
                if (turn != 0.0F) {
                    way = direction;
                }
                return ahead;
            }
        }
        return null;
    }

    /** The ones around it that are not busy with something else. */
    private List<DinosaurEntity> mates() {
        return dinosaur.pack().mates(SIGHT).stream().filter(mate -> mate.getTarget() == null && mate.threat() == null && mate.residing().roams()
            && dinosaur.residing().mayGoTo(mate.position())).toList();
    }

    private static Vec3 center(List<DinosaurEntity> mates) {
        Vec3 sum = Vec3.ZERO;
        for (DinosaurEntity mate : mates) {
            sum = sum.add(mate.position());
        }
        return sum.scale(1.0 / mates.size());
    }

    /** How far from the middle of the others it likes to be. A bigger herd takes more room. */
    private double comfort(List<DinosaurEntity> mates) {
        return dinosaur.bodyRadius() * 2.0 * SPACING * Math.sqrt(mates.size() + 1.0);
    }

    /** Why it is on its feet. */
    private enum Reason {
        WALK,
        CATCH_UP,
        STEP_ASIDE
    }
}
