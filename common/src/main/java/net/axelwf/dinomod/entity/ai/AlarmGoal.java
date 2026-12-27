package net.axelwf.dinomod.entity.ai;

import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.WeakHashMap;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Noticing;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * Notices danger early. A wild one calls, and its whole herd runs away. A tame one stays and warns its owner, also while it is ridden,
 * of hunting dinosaurs nearby and of whatever is after one of them. Uses no flags, because a rider and a shoulder switch those off.
 */
public final class AlarmGoal extends Goal {
    private static final int LOOK_INTERVAL = 10;
    /** How far a wild one sees a hunter, and how close it hears one it cannot see, in blocks. */
    private static final double SIGHT = 32.0;
    private static final double HEARING = 14.0;
    /** A tame one warns of hunters this far away, whether it sees them or not, and of anything else that is after its owner this far. */
    private static final double WATCH = 40.0;
    private static final double ATTACKERS = 24.0;
    /** Those that live in the water scare nobody on land who is further away than this. */
    private static final double SHORE = 12.0;
    /** How far its call carries. */
    private static final double CALL_DISTANCE = 48.0;
    /** Rearing up to call takes too long with a hunter closer than this, or one that is after somebody. Then it only hoots, which it can do while it runs. */
    private static final double NO_TIME = 20.0;
    /** Ticks between two warnings, and until it warns again of the same hunter, or of anything smaller. */
    private static final int QUIET_TICKS = 200;
    private static final int REPEAT_TICKS = 1200;

    private final DinosaurEntity dinosaur;
    private final BooleanSupplier awake;
    private final @Nullable Shyness shyness;
    private final Set<LivingEntity> warnedOf = Collections.newSetFromMap(new WeakHashMap<>());
    /** What it has just noticed, closest first. */
    private List<? extends LivingEntity> dangers = List.of();
    private int nextLook;
    private int nextWarning;
    private int nextRepeat;

    public AlarmGoal(DinosaurEntity dinosaur) {
        this(dinosaur, () -> true);
    }

    /** @param awake when it pays attention at all */
    public AlarmGoal(DinosaurEntity dinosaur, BooleanSupplier awake) {
        this(dinosaur, awake, null);
    }

    /** @param shyness how close players may come to a wild one, or null if it does not mind them */
    public AlarmGoal(DinosaurEntity dinosaur, BooleanSupplier awake, @Nullable Shyness shyness) {
        this.dinosaur = dinosaur;
        this.awake = awake;
        this.shyness = shyness;
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook || dinosaur.threat() != null || !awake.getAsBoolean()) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL + dinosaur.getRandom().nextInt(LOOK_INTERVAL);
        Stream<? extends LivingEntity> found;
        if (!dinosaur.isTame() && (dinosaur.getTarget() != null || dinosaur.isAggressive())) {
            // It has made up its mind to fight.
            return false;
        } else if (!dinosaur.isTame()) {
            found = shyness == null ? hunters(SIGHT) : Stream.concat(hunters(SIGHT), players(shyness));
            found = found.filter(this::notices);
        } else if (dinosaur.tickCount < nextWarning) {
            return false;
        } else if (dinosaur.tickCount >= nextRepeat) {
            warnedOf.clear();
            found = Stream.concat(hunters(WATCH), attackers());
        } else {
            found = hunters(WATCH).filter(hunter -> !warnedOf.contains(hunter));
        }
        dangers = found.sorted(Comparator.comparingDouble(dinosaur::distanceToSqr)).toList();
        return !dangers.isEmpty();
    }

    @Override
    public boolean canContinueToUse() {
        return false;
    }

    @Override
    public void start() {
        if (!dinosaur.isTame()) {
            LivingEntity closest = dangers.getFirst();
            boolean calm = dinosaur.distanceTo(closest) > NO_TIME && closest instanceof Mob hunter && !hunter.isAggressive();
            raise(dinosaur, closest, calm ? DinosaurAction.ROAR : DinosaurAction.WARN);
        } else if (dinosaur.perform(dinosaur.perching().isActive() ? DinosaurAction.WARN_FROM_SHOULDER : DinosaurAction.WARN)) {
            if (warnedOf.isEmpty()) {
                nextRepeat = dinosaur.tickCount + REPEAT_TICKS;
            }
            warnedOf.addAll(dangers);
            nextWarning = dinosaur.tickCount + QUIET_TICKS;
        }
    }

    /** Calls, and runs with every wild mate that hears it and is not fighting. */
    public static void raise(DinosaurEntity caller, LivingEntity danger, DinosaurAction call) {
        if (caller.threat() == null && !caller.perform(call)) {
            // A baby cannot call yet.
            caller.perform(DinosaurAction.WARN);
        }
        caller.fleeFrom(danger);
        caller.pack().mates(CALL_DISTANCE).stream().filter(mate -> mate.threat() == null && mate.getTarget() == null).forEach(mate -> mate.fleeFrom(danger));
    }

    private Stream<Player> players(Shyness shyness) {
        return dinosaur.level().players().stream().<Player>map(player -> player)
            .filter(player -> player.isAlive() && player.canBeSeenAsEnemy() && isNear(player, shyness.distance(player)));
    }

    private Stream<DinosaurEntity> hunters(double distance) {
        return ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream().filter(other -> other != dinosaur && other.isScary()
            && isNear(other, other.diving().isAquatic() && !dinosaur.diving().isAquatic() ? SHORE : distance) && !(dinosaur.isTame() && other.isTame()));
    }

    private boolean notices(LivingEntity hunter) {
        return isNear(hunter, HEARING) || dinosaur.getSensing().hasLineOfSight(hunter);
    }

    /**
     * How close a player may come, in blocks.
     *
     * @param running while he sprints, on foot or on something
     */
    public record Shyness(double running, double walking, double sneaking) {
        private double distance(Player player) {
            return player.isSprinting() ? running : player.isShiftKeyDown() ? sneaking : walking;
        }
    }

    private boolean isNear(LivingEntity hunter, double distance) {
        return hunter.closerThan(dinosaur, distance) && !Noticing.slipsPast(dinosaur, hunter, distance);
    }

    /** Whatever is after it, its owner or its rider. */
    private Stream<Mob> attackers() {
        LivingEntity owner = dinosaur.getOwner();
        return dinosaur.level().getEntitiesOfClass(Mob.class, dinosaur.getBoundingBox().inflate(ATTACKERS), mob -> mob != dinosaur && mob.isAlive()
            && mob.getTarget() != null && (mob.getTarget() == dinosaur || mob.getTarget() == owner)).stream();
    }
}
