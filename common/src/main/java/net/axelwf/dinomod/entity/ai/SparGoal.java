package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import java.util.function.Predicate;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Two of a herd measure their strength now and then: they walk up to each other, put their heads together and push until one gives way. Nobody gets
 * hurt, and it is over at once when anything else happens. Both have this goal. One of them starts it, and the other one joins in.
 */
public final class SparGoal extends Goal {
    private static final int LOOK_INTERVAL = 100;
    /** One in this many looks it feels like it. */
    private static final int CHANCE = 90;
    private static final double SIGHT = 24.0;
    /** How far apart their centres are when the animation starts, in blocks at scale 1. */
    private static final double DISTANCE = 240.4 / 16.0;
    /** How much higher one may stand than the other, and how uneven the ground between them may be, in blocks. */
    private static final double SLOPE = 0.6;
    /** How exactly they stand before they start, in blocks and degrees. The animation takes care of the rest. */
    private static final double CLOSE_ENOUGH = 0.9;
    private static final float FACING = 6.0F;
    private static final double CORRECTION = 0.15;
    private static final int MOST_WALKING = 300;
    /** Ticks they push at least, as long as the animation, and how often at most. */
    private static final int PUSH_TICKS = 56;
    private static final int MOST_PUSHES = 3;
    /** How far the loser walks away, in blocks. */
    private static final double RETREAT = 10.0;
    private static final int RETREAT_TICKS = 100;

    private final DinosaurEntity dinosaur;
    private final Company company;
    private final double speed;
    private final double beside;
    private final Predicate<DinosaurEntity> ready;
    private @Nullable Bout bout;
    private int nextLook;

    /**
     * @param beside how far each of them stands beside their line, in blocks at scale 1. Antlers need that, or they go through each other
     * @param ready whether one of them has what it takes
     */
    public SparGoal(DinosaurEntity dinosaur, double speed, double beside, Predicate<DinosaurEntity> ready) {
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
        this.speed = speed;
        this.beside = beside;
        this.ready = ready;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.pack().bout() != null) {
            bout = dinosaur.pack().bout();
            return true;
        }
        LivingEntity owner = company.owner();
        if (owner != null) {
            company.watch(owner);
        }
        if (dinosaur.tickCount < nextLook || owner != null && company.isOwnerMoving()) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        return dinosaur.getRandom().nextInt(CHANCE) == 0 && challenge();
    }

    /** Looks for somebody to push against. Returns whether there is one, and enough level ground. */
    public boolean challenge() {
        if (!isFree(dinosaur) || isLeftBehind() || !ready.test(dinosaur)) {
            return false;
        }
        DinosaurEntity other = dinosaur.pack().mates(SIGHT).stream().filter(mate -> mate.pack().bout() == null && isFree(mate) && mate.getScale() == dinosaur.getScale() && ready.test(mate))
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
        if (other == null) {
            return false;
        }
        Vec3 line = other.position().subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).normalize();
        if (line.lengthSqr() == 0.0) {
            return false;
        }
        Vec3 middle = dinosaur.position().add(other.position()).scale(0.5);
        Bout next = new Bout(dinosaur, other, middle, line, beside);
        if (!next.isLevel()) {
            return false;
        }
        bout = next;
        dinosaur.pack().setBout(next);
        other.pack().setBout(next);
        return true;
    }

    private static boolean isFree(DinosaurEntity dinosaur) {
        return isCalm(dinosaur) && !dinosaur.isActing() && dinosaur.onGround() && !dinosaur.isOrderedToSit() && !dinosaur.isLeashed() && !dinosaur.work().isEmployed();
    }

    private static boolean isCalm(DinosaurEntity dinosaur) {
        return dinosaur.isAlive() && !dinosaur.isKnockedOut() && dinosaur.threat() == null && dinosaur.getTarget() == null && dinosaur.hurtTime == 0
            && dinosaur.riding().rider() == null && !dinosaur.isInWater();
    }

    @Override
    public boolean canContinueToUse() {
        return bout != null && !bout.over && isCalm(bout.one) && isCalm(bout.other) && !isLeftBehind();
    }

    /** Its owner may walk around and watch, but not go away. */
    private boolean isLeftBehind() {
        LivingEntity owner = company.owner();
        return owner != null && !dinosaur.closerThan(owner, SIGHT);
    }

    @Override
    public void start() {
        dinosaur.getNavigation().stop();
    }

    @Override
    public void stop() {
        if (bout != null) {
            // The other one notices as well.
            bout.over = true;
            bout.one.pack().setBout(null);
            bout.other.pack().setBout(null);
        }
        bout = null;
        if (dinosaur.action() == DinosaurAction.SPAR_START || dinosaur.action() == DinosaurAction.SPAR || dinosaur.action() == DinosaurAction.SPAR_END) {
            dinosaur.stopIdling();
        }
        dinosaur.getNavigation().stop();
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        bout.tick(this);
    }

    private void walkTo(Vec3 place, Vec3 opponent) {
        double distance = place.subtract(dinosaur.position()).horizontalDistance();
        if (distance > CLOSE_ENOUGH) {
            dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, speed);
        } else {
            dinosaur.turnTowards(opponent);
        }
    }

    /** Moves it a bit closer to where it has to be, so that their antlers meet. */
    private void correct(Vec3 place, Vec3 facing) {
        dinosaur.move(MoverType.SELF, place.subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).scale(CORRECTION));
        dinosaur.turnTowards(dinosaur.position().add(facing));
    }

    /** What two of them do together. Whoever started it keeps the time. */
    public static final class Bout {
        private final DinosaurEntity one;
        private final DinosaurEntity other;
        private final Vec3 middle;
        /** From the first one to the other, level with the ground and of length 1. */
        private final Vec3 line;
        private final double beside;
        private Phase phase = Phase.WALK;
        private int ticks;
        private int pushing;
        private boolean firstWins;
        private boolean over;

        private Bout(DinosaurEntity one, DinosaurEntity other, Vec3 middle, Vec3 line, double beside) {
            this.one = one;
            this.other = other;
            this.middle = middle;
            this.line = line;
            this.beside = beside;
        }

        private Vec3 facing(DinosaurEntity dinosaur) {
            return dinosaur == one ? line : line.reverse();
        }

        private Vec3 place(DinosaurEntity dinosaur) {
            Vec3 ahead = facing(dinosaur);
            Vec3 left = new Vec3(ahead.z, 0.0, -ahead.x);
            double scale = dinosaur.getScale();
            return middle.subtract(ahead.scale(DISTANCE / 2.0 * scale)).add(left.scale(beside * scale));
        }

        /** Whether they can reach their places, and the ground is flat enough for both animations to fit together. */
        private boolean isLevel() {
            return Math.abs(one.getY() - other.getY()) <= SLOPE && isLevel(one) && isLevel(other);
        }

        private boolean isLevel(DinosaurEntity dinosaur) {
            DinosaurNavigation navigation = (DinosaurNavigation) dinosaur.getNavigation();
            return navigation.staysLevel(place(dinosaur), SLOPE) && navigation.staysLevel(middle, SLOPE);
        }

        private boolean isReady(DinosaurEntity dinosaur) {
            Vec3 forward = dinosaur.forward();
            return place(dinosaur).subtract(dinosaur.position()).horizontalDistance() <= CLOSE_ENOUGH
                && Math.toDegrees(Math.acos(Math.clamp(forward.dot(facing(dinosaur)), -1.0, 1.0))) <= FACING;
        }

        private void next(Phase phase, DinosaurAction action) {
            this.phase = phase;
            ticks = 0;
            one.perform(action);
            other.perform(action);
        }

        private void tick(SparGoal goal) {
            DinosaurEntity dinosaur = goal.dinosaur;
            if (dinosaur == one) {
                ticks++;
                advance();
            }
            switch (phase) {
                case WALK -> goal.walkTo(place(dinosaur), dinosaur.position().add(facing(dinosaur)));
                case START -> goal.correct(place(dinosaur).add(facing(dinosaur).scale(dinosaur.actionMotion())), facing(dinosaur));
                case PUSH -> dinosaur.turnTowards(dinosaur.position().add(facing(dinosaur)));
                case END -> { }
                case PART -> {
                    if (dinosaur == (firstWins ? other : one)) {
                        Vec3 away = dinosaur.position().subtract(facing(dinosaur).scale(RETREAT)).add(new Vec3(facing(dinosaur).z, 0.0, -facing(dinosaur).x).scale(RETREAT / 2.0));
                        if (dinosaur.getNavigation().isDone()) {
                            dinosaur.getNavigation().moveTo(away.x, away.y, away.z, goal.speed);
                        }
                    }
                }
            }
        }

        private void advance() {
            switch (phase) {
                case WALK -> {
                    if (isReady(one) && isReady(other)) {
                        next(Phase.START, DinosaurAction.SPAR_START);
                    } else if (ticks > MOST_WALKING) {
                        over = true;
                    }
                }
                case START -> {
                    if (one.action() != DinosaurAction.SPAR_START || other.action() != DinosaurAction.SPAR_START) {
                        over = true;
                    } else if (one.actionTicks() >= one.actionLength() - 1) {
                        pushing = PUSH_TICKS * (1 + one.getRandom().nextInt(MOST_PUSHES));
                        firstWins = one.getRandom().nextBoolean();
                        next(Phase.PUSH, DinosaurAction.SPAR);
                    }
                }
                case PUSH -> {
                    if (one.action() != DinosaurAction.SPAR || other.action() != DinosaurAction.SPAR) {
                        over = true;
                    } else if (one.actionTicks() >= pushing) {
                        next(Phase.END, DinosaurAction.SPAR_END);
                    }
                }
                case END -> {
                    if (!one.isActing() && !other.isActing()) {
                        phase = Phase.PART;
                        ticks = 0;
                        (firstWins ? one : other).perform(DinosaurAction.ROAR);
                    }
                }
                case PART -> over = ticks > RETREAT_TICKS;
            }
        }
    }

    private enum Phase {
        WALK,
        START,
        PUSH,
        END,
        /** The winner bellows, and the other one leaves. */
        PART
    }
}
