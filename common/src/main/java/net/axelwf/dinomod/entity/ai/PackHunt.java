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
    /** Where they aim while circling, in blocks at scale 1. They cut the corners, so they end up at about five sixths of it. */
    private static final double RING_DISTANCE = 12.0;
    /** How far around the ring they look ahead while circling, in radians. */
    private static final double LEAD = 0.6;
    /** The farthest they head around the ring in one go, so nobody cuts across the middle. In radians. */
    private static final double MAX_LEAD = 1.0;

    private final LivingEntity target;
    /** Whoever attacked last is at the end. */
    private final List<DinosaurEntity> members = new ArrayList<>();
    private final Map<DinosaurEntity, Turn> turns = new HashMap<>();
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

    /** Whether one of them is in the middle of a leap. Two at once would land on top of each other. */
    boolean isLeaping() {
        return members.stream().anyMatch(member -> member.action() == DinosaurAction.POUNCE);
    }

    private void update(long now) {
        members.removeIf(member -> !member.isAlive() || member.isKnockedOut() || member.getTarget() != target);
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
     * @param back whether to go the other way than the rest, because something is in the way
     */
    Vec3 placeAround(DinosaurEntity dinosaur, boolean back) {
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
        double distance = RING_DISTANCE * dinosaur.getScale();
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
