package net.axelwf.dinomod.entity;

import java.util.Set;
import net.axelwf.dinomod.entity.ai.Course;
import net.axelwf.dinomod.entity.ai.FreeSteering;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Two giants of the sea who want the same water: they circle around each other, ram each other and bite, round after round, until one of them has had
 * enough and swims away. Only seldom one of them dies. Both animations of a round start in the same tick, and both are moved to where these fit
 * together. {@link net.axelwf.dinomod.entity.ai.DuelGoal} decides when there is one, and {@link DuelStyle} has the numbers of a species.
 */
public final class Duel {
    /** From the middle to each of them while they circle, and between their middles when they ram each other, in blocks at scale 1. */
    private static final double RADIUS = 9.4;
    private static final double RAM_DISTANCE = 30.0;
    /** Degrees around the circle in a tick. */
    private static final float CIRCLING = 2.25F;
    /** How long they take at most to come together, and how long they circle: before the first round, and between two. */
    private static final int COMING_TICKS = 500;
    private static final int FIRST_CIRCLE = 180;
    private static final int CIRCLE = 70;
    private static final int MORE_CIRCLE = 60;
    /** How long they take to get to their places for a round, how long that may take, and until when the bitten one is moved into the jaws. */
    private static final int LEAST_PLACING = 16;
    private static final int MOST_PLACING = 90;
    private static final int CLOSED_TICK = 11;
    private static final int LETTING_GO_TICK = 38;
    /** When they meet, when the jaws shut, and when each shake hurts. */
    private static final int RAM_TICK = 22;
    private static final int BITE_TICK = 12;
    private static final Set<Integer> SHAKES = Set.of(20, 28, 36);
    /** Shares of its attack damage. */
    private static final float RAM_DAMAGE = 0.6F;
    private static final float BITE_DAMAGE = 1.0F;
    private static final float SHAKE_DAMAGE = 0.25F;
    private static final float RAM_CHANCE = 0.4F;
    /** Share of its health with which a wild one has had enough, and how often nobody gives up. */
    private static final float BEATEN = 0.35F;
    private static final float TO_THE_DEATH = 0.08F;
    /** Blocks a tick they are moved at most, and how exactly they have to be there, in blocks and degrees. */
    private static final double STEP = 0.75;
    private static final double SETTLED = 1.0;
    private static final float FACING = 12.0F;
    private static final double TOO_FAR = 70.0;

    private enum Phase {
        COMING,
        CIRCLING,
        PLACING_RAM,
        RAM,
        PLACING_BITE,
        BITE
    }

    private final DinosaurEntity one;
    private final DinosaurEntity other;
    private final boolean merciless;
    private Vec3 middle;
    /** Where the first one is on the circle, in degrees. */
    private float angle;
    private Phase phase = Phase.COMING;
    private int ticks;
    private int circling = FIRST_CIRCLE;
    /** Whoever bites in this round. */
    private DinosaurEntity biter;
    private boolean over;

    public Duel(DinosaurEntity one, DinosaurEntity other) {
        this.one = one;
        this.other = other;
        this.biter = one;
        this.middle = one.diving().center().add(other.diving().center()).scale(0.5);
        this.merciless = one.getRandom().nextFloat() < TO_THE_DEATH;
        Vec3 way = one.position().subtract(middle);
        this.angle = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG);
    }

    public DinosaurEntity rivalOf(DinosaurEntity dinosaur) {
        return dinosaur == one ? other : one;
    }

    public boolean isOver() {
        return over || !isAble(one) || !isAble(other) || !one.closerThan(other, TOO_FAR);
    }

    private boolean isAble(DinosaurEntity dinosaur) {
        LivingEntity target = dinosaur.getTarget();
        return dinosaur.isAlive() && !dinosaur.isRemoved() && !dinosaur.isKnockedOut() && dinosaur.isDiving() && dinosaur.threat() == null && dinosaur.riding().rider() == null && (target == null || target == rivalOf(dinosaur));
    }

    /** Whether this one does not want to go on. */
    public boolean isBeaten(DinosaurEntity dinosaur) {
        return dinosaur.getHealth() < dinosaur.getMaxHealth() * BEATEN && (!merciless || dinosaur.isTame());
    }

    /** Runs for each of them in every tick. The first one keeps the time. */
    public void tick(DinosaurEntity dinosaur) {
        if (dinosaur == one) {
            ticks++;
            advance();
        }
        dinosaur.getLookControl().setLookAt(rivalOf(dinosaur));
        switch (phase) {
            case COMING -> come(dinosaur);
            case CIRCLING -> circle(dinosaur);
            case PLACING_RAM -> move(dinosaur, ramPlace(dinosaur), FreeSteering.yawOf(facing(dinosaur)));
            case RAM -> stay(dinosaur, FreeSteering.yawOf(facing(dinosaur)));
            case PLACING_BITE -> placeForBite(dinosaur);
            case BITE -> {
                if (dinosaur != biter && ticks < LETTING_GO_TICK) {
                    placeForBite(dinosaur);
                } else {
                    stay(dinosaur, dinosaur.getYRot());
                }
            }
        }
    }

    private void enter(Phase next) {
        phase = next;
        ticks = 0;
    }

    private void both(DinosaurAction first, DinosaurAction second) {
        one.start(biter == one ? first : second);
        other.start(biter == one ? second : first);
    }

    private void advance() {
        switch (phase) {
            case COMING -> {
                if (isAt(one, circlePlace(one)) && isAt(other, circlePlace(other))) {
                    enter(Phase.CIRCLING);
                    both(DinosaurAction.DUEL_CIRCLE, DinosaurAction.DUEL_CIRCLE);
                } else if (ticks > COMING_TICKS) {
                    over = true;
                }
            }
            case CIRCLING -> {
                if (isBeaten(one) || isBeaten(other)) {
                    over = true;
                } else if (ticks >= circling) {
                    circling = CIRCLE + one.getRandom().nextInt(MORE_CIRCLE);
                    // The stronger one gets there first more often.
                    biter = one.getRandom().nextFloat() < one.getHealth() / (one.getHealth() + other.getHealth()) ? one : other;
                    enter(one.getRandom().nextFloat() < RAM_CHANCE ? Phase.PLACING_RAM : Phase.PLACING_BITE);
                    both(DinosaurAction.NONE, DinosaurAction.NONE);
                }
            }
            case PLACING_RAM -> {
                if (ticks > MOST_PLACING || ticks > LEAST_PLACING && isReady(one, ramPlace(one), FreeSteering.yawOf(facing(one))) && isReady(other, ramPlace(other), FreeSteering.yawOf(facing(other)))) {
                    enter(Phase.RAM);
                    both(DinosaurAction.DUEL_RAM, DinosaurAction.DUEL_RAM);
                }
            }
            case PLACING_BITE -> {
                DinosaurEntity bitten = rivalOf(biter);
                if (ticks > MOST_PLACING || ticks > LEAST_PLACING && isReady(bitten, bitePlace(), biteYaw())) {
                    enter(Phase.BITE);
                    both(DinosaurAction.DUEL_BITE, DinosaurAction.DUEL_HIT);
                }
            }
            case RAM -> {
                if (ticks == RAM_TICK) {
                    hurt(one, other, RAM_DAMAGE);
                    hurt(other, one, RAM_DAMAGE);
                    one.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 3.0F, 0.4F);
                }
                endRound(DinosaurAction.DUEL_RAM);
            }
            case BITE -> {
                if (ticks == BITE_TICK) {
                    biter.playBiteSound();
                    hurt(biter, rivalOf(biter), BITE_DAMAGE);
                } else if (SHAKES.contains(ticks)) {
                    hurt(biter, rivalOf(biter), SHAKE_DAMAGE);
                }
                endRound(DinosaurAction.DUEL_BITE);
            }
        }
    }

    /** Back to the circle, from where they are now. */
    private void endRound(DinosaurAction action) {
        if (ticks > CLOSED_TICK && biter.action() != action) {
            middle = one.diving().center().add(other.diving().center()).scale(0.5);
            Vec3 way = one.position().subtract(middle);
            angle = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG);
            enter(Phase.CIRCLING);
            both(DinosaurAction.DUEL_CIRCLE, DinosaurAction.DUEL_CIRCLE);
        }
    }

    private static void hurt(DinosaurEntity attacker, DinosaurEntity victim, float share) {
        victim.invulnerableTime = 0;
        victim.hurt(attacker.damageSources().mobAttack(attacker), (float) attacker.getAttributeValue(Attributes.ATTACK_DAMAGE) * share);
        // Or it would go on hunting him after the duel.
        victim.setLastHurtByMob(null);
    }

    // ---- places

    private Vec3 out(DinosaurEntity dinosaur) {
        double around = (angle + (dinosaur == one ? 0.0F : 180.0F)) * Mth.DEG_TO_RAD;
        return new Vec3(Math.cos(around), 0.0, Math.sin(around));
    }

    private Vec3 circlePlace(DinosaurEntity dinosaur) {
        return middle.add(out(dinosaur).scale(RADIUS * dinosaur.getScale()));
    }

    private void come(DinosaurEntity dinosaur) {
        Vec3 place = circlePlace(dinosaur);
        if (isAt(dinosaur, place)) {
            Vec3 out = out(dinosaur);
            move(dinosaur, place, FreeSteering.yawOf(new Vec3(out.z, 0.0, -out.x)));
        } else {
            dinosaur.diving().swimTowards(place, dinosaur.diving().motion().sprintSpeed());
        }
    }

    /** Each of them always turns to its own left. */
    private void circle(DinosaurEntity dinosaur) {
        if (dinosaur == one) {
            angle -= CIRCLING;
        }
        Vec3 out = out(dinosaur);
        move(dinosaur, circlePlace(dinosaur), FreeSteering.yawOf(new Vec3(out.z, 0.0, -out.x)));
    }

    private Vec3 facing(DinosaurEntity dinosaur) {
        return out(dinosaur).reverse();
    }

    private Vec3 ramPlace(DinosaurEntity dinosaur) {
        return middle.add(out(dinosaur).scale(RAM_DISTANCE / 2.0 * dinosaur.getScale()));
    }

    private Vec3 bitePlace() {
        Vec3 ahead = biter.forward();
        Vec3 prey = biter.duelStyle().prey().scale(biter.getScale());
        return biter.diving().center().add(ahead.scale(prey.z)).add(new Vec3(-ahead.z, 0.0, ahead.x).scale(prey.x)).add(0.0, prey.y, 0.0);
    }

    private float biteYaw() {
        return biter.getYRot() + biter.duelStyle().turn();
    }

    private void placeForBite(DinosaurEntity dinosaur) {
        if (dinosaur == biter) {
            // It turns towards the other one, who comes closer meanwhile.
            stay(dinosaur, ticks < LEAST_PLACING ? FreeSteering.yawOf(rivalOf(dinosaur).diving().center().subtract(dinosaur.diving().center())) : dinosaur.getYRot());
        } else {
            move(dinosaur, bitePlace(), biteYaw());
        }
    }

    private static boolean isAt(DinosaurEntity dinosaur, Vec3 place) {
        return dinosaur.diving().center().distanceTo(place) < RADIUS * 0.6;
    }

    private static boolean isReady(DinosaurEntity dinosaur, Vec3 place, float yaw) {
        return dinosaur.diving().center().distanceTo(place) < SETTLED && Mth.degreesDifferenceAbs(dinosaur.getYRot(), yaw) < FACING;
    }

    private static void stay(DinosaurEntity dinosaur, float yaw) {
        dinosaur.diving().swim(new Course(yaw, 0.0F, 0.0F, true), 0.0);
    }

    private static void move(DinosaurEntity dinosaur, Vec3 place, float yaw) {
        stay(dinosaur, yaw);
        Vec3 way = place.subtract(dinosaur.diving().center());
        dinosaur.diving().push(way.scale(Math.min(STEP / Math.max(way.length(), STEP), 1.0)));
    }
}
