package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.entity.ai.Haunt;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Taking the prey in its jaws somewhere and doing something to it: it drags it backwards into the water, rolls over with it there, and lets
 * go. Without water it shakes it. Where it goes is up to a {@link net.axelwf.dinomod.entity.ai.DrownGoal}, or to its rider. {@link DeathRoll}
 * has the numbers of a species, and {@link Grasping} keeps hold of the prey and lets go if somebody hurts it enough.
 */
public final class Drowning {
    /** Ticks for one turn around itself, the same in all three animations. */
    private static final int TURN_TICKS = 16;
    /** Points of armor that are too hard to chew for more than a few turns. Chain mail and iron have more. */
    private static final int HARD_ARMOR = 10;
    /** Water there has to be where its prey is, in blocks. */
    private static final int MOUTH_DEPTH = 2;
    /** It moves backwards in tugs: how much faster and slower than normal, and how fast that changes. */
    private static final double TUG = 0.5;
    private static final double TUG_SPEED = 0.35;
    /** Going forward faster than this it carries its prey along instead of dragging it. In blocks per tick at scale 1. */
    private static final float FORWARD = 0.02F;
    private static final int SPLASHES = 50;

    private final DinosaurEntity dinosaur;
    private boolean rolling;
    private int turns;
    /** How often it has shaken its prey, or -1 while it does not. */
    private int shaken = -1;
    private boolean done;
    /** Blocks it goes backwards in this tick. */
    private double pull;

    Drowning(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    private @Nullable DeathRoll roll() {
        return dinosaur.grasping().jaws() == null ? null : dinosaur.grasping().jaws().roll();
    }

    /** What its rider's key does: it lunges, or rolls or shakes what it has. */
    void act() {
        if (dinosaur.grasping().prey() == null) {
            dinosaur.lunging().startWithRider();
        } else if (!isBusy()) {
            if (isDeep()) {
                rollOver();
            } else {
                shake();
            }
        }
    }

    /** Whether it does something to its prey, or has done so. Then it does not need anybody to tell it what comes next. */
    public boolean isBusy() {
        return rolling || shaken >= 0 || done || dinosaur.isActing();
    }

    /** How much of a turn it has rolled over, from 0 to 1. Both sides know. */
    public float turned(float partialTick) {
        return dinosaur.action().isRoll() ? Mth.frac(Math.max(dinosaur.actionTicks() - 1 + partialTick, 0.0F) / TURN_TICKS) : 0.0F;
    }

    /** Whether the water here is deep enough to roll. */
    public boolean isDeep() {
        return dinosaur.isDiving() || dinosaur.isInWater() && dinosaur.waterDepth() >= roll().depth() * dinosaur.getScale();
    }

    /** How far into the roll it is: 0 to 1 while it starts, 1 while it turns, and back to 0 at the end. */
    float rolled() {
        int tick = dinosaur.actionTicks();
        return switch (dinosaur.action()) {
            case DEATH_ROLL_START -> Math.min((float) tick / (TURN_TICKS / 2), 1.0F);
            case DEATH_ROLL -> 1.0F;
            case DEATH_ROLL_END -> 1.0F - Mth.clamp((float) (tick - TURN_TICKS) / (TURN_TICKS / 3), 0.0F, 1.0F);
            default -> 0.0F;
        };
    }

    /** Whether its prey is over water as well, and not over the bank it was caught on. */
    public boolean isPreyOverWater() {
        Vec3 mouth = dinosaur.grasping().mouth();
        Haunt.Spot spot = Haunt.spotAt(dinosaur.level(), mouth.x, mouth.z);
        return spot != null && spot.depth() >= MOUTH_DEPTH;
    }

    /** Water it needs to roll, in blocks. */
    public double depth() {
        return roll().depth() * dinosaur.getScale();
    }

    public void rollOver() {
        if (dinosaur.perform(DinosaurAction.DEATH_ROLL_START)) {
            rolling = true;
            turns = 0;
        }
    }

    public void shake() {
        shaken = 0;
    }

    /** Goes backwards towards a place, for this tick only. For goals. */
    public void dragTo(Vec3 place) {
        dinosaur.turnTowards(dinosaur.position().scale(2.0).subtract(place));
        dinosaur.setYHeadRot(dinosaur.yBodyRot);
        double speed = (dinosaur.isAfloat() ? roll().swimSpeed() : roll().speed()) / 20.0;
        pull = speed * (1.0 + TUG * Math.sin(dinosaur.tickCount * TUG_SPEED));
    }

    boolean isPulling() {
        return pull > 0.0;
    }

    /** Moves it, on the side that is in charge of that. */
    void pull() {
        Vec3 step = dinosaur.forward().scale(-pull);
        dinosaur.setDeltaMovement(step.with(Direction.Axis.Y, dinosaur.getDeltaMovement().y));
        dinosaur.coast();
        pull = 0.0;
    }

    /** Whether its body bends to pull its prey backwards. Both sides know. */
    boolean isDragging(float distance) {
        return roll() != null && distance < FORWARD && dinosaur.grasping().prey() != null;
    }

    /** Share of one cycle of dragging for this many blocks, at scale 1. */
    float cycle(float distance, boolean afloat) {
        return roll() == null ? 0.0F : -distance / (afloat ? roll().swimStride() : roll().stride());
    }

    /** Runs on the server, after everything has moved. */
    void tick() {
        if (roll() == null) {
            return;
        }
        LivingEntity prey = dinosaur.grasping().prey();
        if (rolling) {
            keepRolling(prey);
        } else if (prey == null) {
            shaken = -1;
            done = false;
        } else if (shaken >= 0) {
            keepShaking(prey);
        } else if (done) {
            dinosaur.perform(prey.isAlive() ? DinosaurAction.DROP : DinosaurAction.EAT);
        }
    }

    /** The three parts meet at a whole turn, so it only goes on to the next one there, whatever happens to its prey. */
    private void keepRolling(@Nullable LivingEntity prey) {
        int tick = dinosaur.actionTicks();
        switch (dinosaur.action()) {
            case NONE -> {
                if (turns == 0 && dinosaur.isAlive()) {
                    finishTurn(prey);
                    dinosaur.start(goesOn(prey) ? DinosaurAction.DEATH_ROLL : DinosaurAction.DEATH_ROLL_END);
                } else {
                    rolling = false;
                    done = true;
                }
            }
            case DEATH_ROLL_START -> splash(tick);
            case DEATH_ROLL -> {
                splash(tick);
                if (tick > 0 && tick % TURN_TICKS == 0) {
                    finishTurn(prey);
                    if (!goesOn(prey)) {
                        dinosaur.start(DinosaurAction.DEATH_ROLL_END);
                    }
                }
            }
            case DEATH_ROLL_END -> {
                splash(tick);
                if (tick == TURN_TICKS) {
                    finishTurn(prey);
                }
            }
            default -> rolling = false;
        }
    }

    /** Whether there is more than the last turn to come. */
    private boolean goesOn(@Nullable LivingEntity prey) {
        return prey != null && prey.isAlive() && turns + 1 < (prey.getArmorValue() >= HARD_ARMOR ? roll().leastTurns() : roll().mostTurns());
    }

    private void finishTurn(@Nullable LivingEntity prey) {
        turns++;
        if (prey != null) {
            hurt(prey);
        }
    }

    private void keepShaking(LivingEntity prey) {
        DinosaurAction action = dinosaur.action();
        if (action == DinosaurAction.NONE) {
            if (shaken < roll().shakes().size() && prey.isAlive()) {
                dinosaur.perform(roll().shakes().get(shaken++));
            } else {
                shaken = -1;
                done = true;
            }
        } else if (roll().shakes().contains(action) && dinosaur.actionTicks() == dinosaur.striking().lastTick()) {
            hurt(prey);
        }
    }

    private void hurt(LivingEntity prey) {
        if (prey.isAlive()) {
            dinosaur.playBiteSound();
            prey.hurt(dinosaur.damageSources().mobAttack(dinosaur), roll().damage() * dinosaur.might().damage());
        }
    }

    private void splash(int tick) {
        if (tick % (TURN_TICKS / 2) == 1 && dinosaur.isInWater() && dinosaur.level() instanceof ServerLevel level) {
            dinosaur.splash();
            Vec3 place = dinosaur.position().add(0.0, Math.min(dinosaur.waterDepth(), dinosaur.swimDepth()), 0.0);
            double length = dinosaur.bodyRadius() / 3.0 * Math.max(Math.abs(Mth.sin(dinosaur.yBodyRot * Mth.DEG_TO_RAD)), 0.4);
            double width = dinosaur.bodyRadius() / 3.0 * Math.max(Math.abs(Mth.cos(dinosaur.yBodyRot * Mth.DEG_TO_RAD)), 0.4);
            level.sendParticles(ParticleTypes.SPLASH, place.x, place.y, place.z, SPLASHES * 4, length, 0.2, width, 0.3);
            level.sendParticles(ParticleTypes.CLOUD, place.x, place.y, place.z, SPLASHES / 4, length, 0.1, width, 0.05);
        }
    }
}
