package net.axelwf.dinomod.entity;

import java.util.List;
import java.util.Set;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * Seizing prey under water, shaking it to pieces and flinging it away. For species with jaws in their {@link Grasp} that have no death roll. What it
 * holds stays between the jaws like with anybody else, see {@link Grasping}, and gets free when somebody hurts it enough. With a rider his key does it.
 */
public final class Mauling {
    /** Ticks into {@link DinosaurAction#MAUL}: the jaws shut, and wait that much longer for prey. */
    private static final int CLOSING_TICK = 10;
    private static final int LAST_TICK = 13;
    /** When each shake hurts, and when it opens them. */
    private static final Set<Integer> SHAKES = Set.of(19, 27, 35, 42);
    private static final int LETTING_GO_TICK = 51;
    private static final int COOLDOWN = 240;
    private static final int RIDER_COOLDOWN = 80;

    private final DinosaurEntity dinosaur;
    private int readyAt;

    Mauling(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Whether its species does this. */
    public boolean isAble() {
        Grasp.Jaws jaws = dinosaur.grasping().jaws();
        return jaws != null && jaws.roll() == null;
    }

    /** Whether it could do this to somebody right now, if he is in front of its jaws. */
    public boolean isReadyFor(LivingEntity target) {
        return isAble() && dinosaur.tickCount >= readyAt && dinosaur.grasping().prey() == null && dinosaur.grasping().canHold(target);
    }

    public boolean start() {
        return start(COOLDOWN);
    }

    void startWithRider() {
        if (dinosaur.grasping().prey() == null) {
            start(RIDER_COOLDOWN);
        } else {
            dinosaur.grasping().spitOut();
        }
    }

    private boolean start(int pause) {
        if (dinosaur.tickCount < readyAt || !dinosaur.isDiving() || !dinosaur.perform(DinosaurAction.MAUL)) {
            return false;
        }
        readyAt = dinosaur.tickCount + pause;
        return true;
    }

    /** Runs on the server, after everything has moved. */
    void tick() {
        if (!isAble()) {
            return;
        }
        LivingEntity prey = dinosaur.grasping().prey();
        if (dinosaur.action() != DinosaurAction.MAUL) {
            if (prey != null) {
                dinosaur.grasping().spitOut();
            }
            return;
        }
        int tick = dinosaur.actionTicks();
        if (prey == null) {
            if (tick >= CLOSING_TICK && tick <= LAST_TICK) {
                close(tick == CLOSING_TICK);
            }
        } else if (SHAKES.contains(tick) && prey.isAlive()) {
            dinosaur.playBiteSound();
            prey.hurt(dinosaur.damageSources().mobAttack(dinosaur), dinosaur.grasping().squeeze());
        } else if (tick >= LETTING_GO_TICK) {
            dinosaur.grasping().spitOut();
        }
    }

    /** Takes whoever is closest to its jaws. Whoever is too big for them gets a bite. */
    private void close(boolean first) {
        DamageSource source = dinosaur.damageSources().mobAttack(dinosaur);
        Player rider = dinosaur.riding().rider();
        List<LivingEntity> inside = dinosaur.riding().targetsAhead(dinosaur.grasping().jaws().area()).stream().filter(prey -> !(rider != null && prey instanceof Player other && !rider.canHarmPlayer(other))).toList();
        LivingEntity prey = Victims.pick(dinosaur, inside, near -> near.distanceToSqr(dinosaur.grasping().mouth()));
        if (prey != null && !(dinosaur.grasping().canHold(prey) && !prey.isDamageSourceBlocked(source) && dinosaur.grasping().take(prey, true))) {
            dinosaur.biteOnce(prey);
        }
        if (first) {
            dinosaur.playBiteSound();
        }
    }
}
