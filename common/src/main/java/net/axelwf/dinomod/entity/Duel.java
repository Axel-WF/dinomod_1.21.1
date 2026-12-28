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
    private static final double RAM_DISTANCE = 29.6;
    /** Whoever gets bitten waits that much further away until the jaws are open, and even further until both have turned, so nobody turns through the other. */
    private static final double OPEN = 2.5;
    private static final double TURNING = 8.0;
    private static final int OPEN_TICK = 4;
    private static final int THERE_TICK = 10;
    /** Degrees around the circle in a tick. */
    private static final float CIRCLING = 2.25F;
    /** How long they take at most to come together, and how long they circle: before the first round, and between two. */
    private static final int COMING_TICKS = 1200;
    private static final int FIRST_CIRCLE = 180;
    private static final int CIRCLE = 70;
    private static final int MORE_CIRCLE = 60;
    /** How long they take to get to their places for a round, how long that may take, and until when the bitten one is held in the jaws. */
    private static final int LEAST_PLACING = 16;
    private static final int MOST_PLACING = 110;
    private static final int LETTING_GO_TICK = 38;
    /** How long they swim apart after a round at most, how fast, and how fast the circle gets as small as it should be then. In ticks, and blocks a tick. */
    private static final int MOST_PARTING = 50;
    private static final double PARTING_STEP = 0.3;
    private static final double CLOSING_IN = 0.08;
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
    private static final float TURNED = 30.0F;
    private static final double TOO_FAR = 70.0;
    /** The same while they come together: they have noticed each other from far away. */
    private static final double TOO_FAR_COMING = 160.0;

    private enum Phase {
        COMING,
        CIRCLING,
        PLACING_RAM,
        RAM,
        PLACING_BITE,
        BITE,
        PARTING
    }

    private final DinosaurEntity one;
    private final DinosaurEntity other;
    private final boolean merciless;
    private Vec3 middle;
    /** Where the first one is on the circle, in degrees. */
    private float angle;
    /** How far each of them is from the middle at scale 1. At first and after a round that is more, so there is room to turn. */
    private double radius = RADIUS * 1.5;
    private Phase phase = Phase.COMING;
    private int ticks;
    private int circling = FIRST_CIRCLE;
    /** Whoever bites in this round. */
    private DinosaurEntity biter;
    /** Where it looks then, in degrees. */
    private float biteFacing;
    private boolean over;
    private boolean fought;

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
        return over || !isAble(one) || !isAble(other) || !one.closerThan(other, phase == Phase.COMING ? TOO_FAR_COMING : TOO_FAR);
    }

    private boolean isAble(DinosaurEntity dinosaur) {
        LivingEntity target = dinosaur.getTarget();
        return dinosaur.isAlive() && !dinosaur.isRemoved() && !dinosaur.isKnockedOut() && dinosaur.isDiving() && dinosaur.threat() == null && dinosaur.riding().rider() == null && (target == null || target == rivalOf(dinosaur));
    }

    /** Whether it has come to the first blow. */
    public boolean hasFought() {
        return fought;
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
                    move(dinosaur, bitePlace(OPEN * (1.0 - Mth.clamp((ticks - OPEN_TICK) / (double) (THERE_TICK - OPEN_TICK), 0.0, 1.0))), biteYaw());
                } else {
                    stay(dinosaur, dinosaur.getYRot());
                }
            }
            case PARTING -> {
                stay(dinosaur, dinosaur.getYRot());
                dinosaur.diving().push(out(dinosaur).scale(PARTING_STEP));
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
                    biteFacing = yawToBitten();
                    both(DinosaurAction.NONE, DinosaurAction.NONE);
                }
            }
            case PLACING_RAM -> {
                if (ticks > LEAST_PLACING && isReady(one, ramPlace(one), FreeSteering.yawOf(facing(one))) && isReady(other, ramPlace(other), FreeSteering.yawOf(facing(other)))) {
                    enter(Phase.RAM);
                    both(DinosaurAction.DUEL_RAM, DinosaurAction.DUEL_RAM);
                } else if (ticks > MOST_PLACING) {
                    part();
                }
            }
            case PLACING_BITE -> {
                DinosaurEntity bitten = rivalOf(biter);
                if (ticks > LEAST_PLACING && hasTurned() && isReady(bitten, bitePlace(OPEN), biteYaw())) {
                    enter(Phase.BITE);
                    both(DinosaurAction.DUEL_BITE, DinosaurAction.DUEL_HIT);
                } else if (ticks > MOST_PLACING) {
                    part();
                }
            }
            case RAM -> {
                if (ticks == RAM_TICK) {
                    fought = true;
                    hurt(one, other, RAM_DAMAGE);
                    hurt(other, one, RAM_DAMAGE);
                    one.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 3.0F, 0.4F);
                }
                endRound(DinosaurAction.DUEL_RAM);
            }
            case PARTING -> {
                if (ticks > MOST_PARTING || one.diving().center().distanceTo(other.diving().center()) >= 2.0 * RADIUS * one.getScale()) {
                    radius = one.diving().center().subtract(middle).horizontalDistance() / one.getScale();
                    enter(Phase.CIRCLING);
                    both(DinosaurAction.DUEL_CIRCLE, DinosaurAction.DUEL_CIRCLE);
                }
            }
            case BITE -> {
                if (ticks == BITE_TICK) {
                    fought = true;
                    biter.playBiteSound();
                    hurt(biter, rivalOf(biter), BITE_DAMAGE);
                } else if (SHAKES.contains(ticks)) {
                    hurt(biter, rivalOf(biter), SHAKE_DAMAGE);
                }
                endRound(DinosaurAction.DUEL_BITE);
            }
        }
    }

    private void endRound(DinosaurAction action) {
        if (ticks > THERE_TICK && biter.action() != action) {
            part();
        }
    }

    /** They swim apart, and circle around the place between them after that. */
    private void part() {
        middle = one.diving().center().add(other.diving().center()).scale(0.5);
        Vec3 way = one.position().subtract(middle);
        angle = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG);
        enter(Phase.PARTING);
        both(DinosaurAction.NONE, DinosaurAction.NONE);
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
        return middle.add(out(dinosaur).scale(radius * dinosaur.getScale()));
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
            radius = Math.max(radius - CLOSING_IN, RADIUS);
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

    /** @param away how much further away from the jaws, in blocks */
    private Vec3 bitePlace(double away) {
        Vec3 ahead = biter.forward();
        Vec3 prey = biter.duelStyle().prey().scale(biter.getScale());
        return biter.diving().center().add(ahead.scale(prey.z + away)).add(new Vec3(-ahead.z, 0.0, ahead.x).scale(prey.x)).add(0.0, prey.y, 0.0);
    }

    private float biteYaw() {
        return biter.getYRot() + biter.duelStyle().turn();
    }

    private float yawToBitten() {
        return FreeSteering.yawOf(rivalOf(biter).diving().center().subtract(biter.diving().center()));
    }

    private boolean hasTurned() {
        return Mth.degreesDifferenceAbs(biter.getYRot(), biteFacing) < FACING && Mth.degreesDifferenceAbs(rivalOf(biter).getYRot(), biteYaw()) < TURNED;
    }

    private void placeForBite(DinosaurEntity dinosaur) {
        if (dinosaur == biter) {
            stay(dinosaur, biteFacing);
        } else {
            move(dinosaur, bitePlace(hasTurned() ? OPEN : TURNING), biteYaw());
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
