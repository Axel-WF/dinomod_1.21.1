package net.axelwf.dinomod.entity.ai;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Several dinosaurs after the same target. They take turns: one or two attack, while the others circle it and wait.
 * Only its members hold on to it, so it is gone when the last one gives up.
 */
final class PackHunt {
    /** From this many members on, two attack at once. */
    private static final int BIG_PACK = 4;
    /** Whoever has not got to attack by then lets another one try. */
    private static final int TURN_TICKS = 100;
    /** Breaks that wild ones take between turns, so whoever they hunt gets a chance. Longer after holding it down. */
    private static final int PAUSE_TICKS = 30;
    private static final int PAUSE_AFTER_PIN_TICKS = 55;
    /** Only those this close get a turn, unless all are farther away. In blocks. */
    private static final double READY_DISTANCE = 16.0;
    /** How far around the ring they look ahead while circling, in radians. */
    private static final double LEAD = 0.6;
    /** The farthest they head around the ring in one go, so nobody cuts across the middle. In radians. */
    private static final double MAX_LEAD = 1.0;
    /** How far from the enemy the young of a herd gather at least, in blocks. */
    private static final double SHELTER_DISTANCE = 14.0;
    /** The same as a share of the size of the biggest one, or giants could not stand in between without being too close themselves. */
    private static final double SHELTER_SHARE = 2.15;

    private final LivingEntity target;
    /** Whoever attacked last is at the end. */
    private final List<DinosaurEntity> members = new ArrayList<>();
    private final Map<DinosaurEntity, Turn> turns = new HashMap<>();
    /** For herds that shield their young, see {@link ShieldYoungGoal}: who attacks, and where the young are and which way the enemy was at first. */
    private final List<DinosaurEntity> attackers = new ArrayList<>();
    private @Nullable Vec3 refuge;
    private Vec3 front = Vec3.ZERO;
    private boolean hasYoung;
    /** 1 or -1. They all circle the same way, or they would keep passing each other. */
    private final int way;
    private long updatedAt = -1;
    private long nextTurn;

    PackHunt(LivingEntity target) {
        this.target = target;
        this.way = target.getRandom().nextBoolean() ? 1 : -1;
    }

    LivingEntity target() {
        return target;
    }

    int size() {
        return members.size();
    }

    void join(DinosaurEntity dinosaur) {
        members.add(dinosaur);
    }

    void leave(DinosaurEntity dinosaur) {
        members.remove(dinosaur);
        turns.remove(dinosaur);
    }

    /** Whether it is this member's turn. A lone hunter always has the turn, except right after holding its target down. */
    boolean mayAttack(DinosaurEntity dinosaur) {
        long now = dinosaur.level().getGameTime();
        if (now != updatedAt) {
            updatedAt = now;
            update(now);
        }
        return turns.containsKey(dinosaur);
    }

    private void prune() {
        members.removeIf(member -> !member.isAlive() || member.isKnockedOut() || member.getTarget() != target);
    }

    /**
     * Whether this member is one of the few that attack. Those were the closest ones at first, and go on until they give up.
     * With young ones around one of the others always stays with them, unless there are no others.
     */
    boolean isAttacker(DinosaurEntity dinosaur, int most) {
        prune();
        attackers.retainAll(members);
        refuge(dinosaur);
        int wanted = hasYoung ? Math.max(Math.min(most, members.size() - 1), 1) : most;
        while (attackers.size() > wanted) {
            attackers.removeLast();
        }
        while (attackers.size() < wanted) {
            DinosaurEntity next = members.stream().filter(member -> !attackers.contains(member)).min(Comparator.comparingDouble(member -> member.distanceToSqr(target))).orElse(null);
            if (next == null) {
                break;
            }
            attackers.add(next);
        }
        return attackers.contains(dinosaur);
    }

    /** The others, always in the same order. */
    List<DinosaurEntity> guards() {
        prune();
        return members.stream().filter(member -> !attackers.contains(member)).sorted(Comparator.comparingInt(DinosaurEntity::getId)).toList();
    }

    /**
     * Where the young gather, for the whole fight: in the middle of where they are now, but not too close to the enemy. Without any of them
     * it is the middle of the herd.
     *
     * @param member of the herd
     */
    Vec3 refuge(DinosaurEntity member) {
        if (refuge == null) {
            List<DinosaurEntity> herd = new ArrayList<>(member.pack().mates(Pack.CALL_DISTANCE));
            herd.add(member);
            List<DinosaurEntity> young = herd.stream().filter(DinosaurEntity::isTimid).toList();
            hasYoung = !young.isEmpty();
            List<DinosaurEntity> all = hasYoung ? young : herd;
            Vec3 middle = all.stream().map(DinosaurEntity::position).reduce(Vec3.ZERO, Vec3::add).scale(1.0 / all.size());
            Vec3 away = middle.subtract(target.position()).multiply(1.0, 0.0, 1.0);
            front = away.normalize().reverse();
            double shelter = Math.max(SHELTER_DISTANCE, herd.stream().mapToDouble(DinosaurEntity::bodyRadius).max().orElse(0.0) * SHELTER_SHARE);
            refuge = middle.add(away.normalize().scale(Math.max(shelter - away.length(), 0.0)));
        }
        return refuge;
    }

    /** The way from there to where the enemy came from, of length 1. */
    Vec3 front() {
        return front;
    }

    /** Whether one of them is in the middle of a leap. Two at once would land on top of each other. */
    boolean isLeaping() {
        return members.stream().anyMatch(member -> member.action() == DinosaurAction.POUNCE);
    }

    private void update(long now) {
        prune();
        turns.keySet().retainAll(members);
        if (members.stream().anyMatch(member -> member.action() == DinosaurAction.PIN)) {
            turns.keySet().removeIf(member -> member.action() != DinosaurAction.PIN);
            nextTurn = now + (members.getFirst().isTame() ? 0 : PAUSE_AFTER_PIN_TICKS);
            return;
        }
        for (DinosaurEntity member : List.copyOf(turns.keySet())) {
            Turn turn = turns.get(member);
            if (member.action().isAttack()) {
                turn.attacked = true;
            } else if (turn.attacked || now >= turn.endsAt) {
                turns.remove(member);
                members.remove(member);
                members.add(member);
                if (members.size() > 1 && !member.isTame()) {
                    nextTurn = Math.max(nextTurn, now + PAUSE_TICKS);
                }
            }
        }
        if (now >= nextTurn && turns.size() < (members.size() >= BIG_PACK ? 2 : 1)) {
            members.stream().filter(member -> !turns.containsKey(member) && !member.isActing())
                .min(Comparator.comparingDouble(member -> Math.max(member.distanceTo(target), READY_DISTANCE)))
                .ifPresent(member -> turns.put(member, new Turn(now + TURN_TICKS)));
        }
    }

    /**
     * Where a waiting member should head for: a place further around the ring, so that all of them end up evenly spread.
     *
     * @param distance how far from the target the ring is, in blocks
     * @param back whether to go the other way than the rest, because something is in the way
     */
    Vec3 placeAround(DinosaurEntity dinosaur, double distance, boolean back) {
        List<DinosaurEntity> waiting = members.stream().filter(member -> !turns.containsKey(member))
            .sorted(Comparator.comparingDouble(this::angle)).toList();
        double gap = Math.TAU / Math.max(waiting.size(), 1);
        double x = 0.0;
        double z = 0.0;
        for (int i = 0; i < waiting.size(); i++) {
            double start = angle(waiting.get(i)) - i * gap;
            x += Math.cos(start);
            z += Math.sin(start);
        }
        double own = angle(dinosaur);
        double fair = Mth.atan2(z, x) + waiting.indexOf(dinosaur) * gap;
        double angle = own + Mth.clamp(Math.IEEEremainder(fair - own, Math.TAU) + (back ? -way : way) * LEAD, -MAX_LEAD, MAX_LEAD);
        return target.position().add(Math.cos(angle) * distance, 0.0, Math.sin(angle) * distance);
    }

    /** Which side of the target it is on, in radians. */
    private double angle(DinosaurEntity dinosaur) {
        return Mth.atan2(dinosaur.getZ() - target.getZ(), dinosaur.getX() - target.getX());
    }

    private static final class Turn {
        private final long endsAt;
        private boolean attacked;

        private Turn(long endsAt) {
            this.endsAt = endsAt;
        }
    }
}
