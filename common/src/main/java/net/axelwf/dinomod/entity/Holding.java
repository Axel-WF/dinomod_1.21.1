package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.registry.ModEffects;
import net.minecraft.core.Holder;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Holding prey, so that it cannot walk away. Some leap at it first, see {@link Pouncing}, and others just reach out for it. While it holds on
 * it hurts its prey now and then, until it is over or somebody hurts it enough. {@link Hold} has the numbers of a species.
 */
public final class Holding {
    /** Ticks into reaching out at which the claws close, like the jaws in a bite. How long it takes after that until they really hold on is up to the animation. */
    public static final int CLOSING_TICK = 8;
    /** Ticks between reaching out twice. */
    private static final int COOLDOWN = 160;
    /** How long nothing can hold the same prey again after that. */
    private static final int RESPITE_TICKS = 200;
    /** Blocks per tick it moves to stand over its prey. */
    private static final double SETTLE_SPEED = 0.4;
    /** Prey that gets this far away has escaped. In blocks at scale 1. */
    private static final double ESCAPE_DISTANCE = 6.0;

    private final DinosaurEntity dinosaur;
    private int readyAt;
    private boolean closing;
    private float pain;

    Holding(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Reaches out for whatever is in front of it, unless it did so a moment ago. */
    public boolean seize() {
        if (dinosaur.tickCount < readyAt || !dinosaur.perform(DinosaurAction.SEIZE)) {
            return false;
        }
        readyAt = dinosaur.tickCount + COOLDOWN;
        return true;
    }

    /** Whether it has not reached out for a while, and could hold this prey. */
    public boolean isPromising(LivingEntity prey) {
        return dinosaur.tickCount >= readyAt && canHold(prey);
    }

    /** Whether prey this big, and in this situation, could be held. Nobody takes it away from another one, not even with a rider. */
    public boolean canHold(LivingEntity prey) {
        return fits(prey) && !ModEffects.isHeld(prey) && !prey.isPassenger() && !prey.isFallFlying() && !prey.isInWater() && !isWary(prey);
    }

    /** Whether it is small enough. */
    public boolean fits(LivingEntity prey) {
        Hold hold = dinosaur.hold();
        return hold != null && !(prey instanceof DinosaurEntity)
            && prey.getBbWidth() <= hold.preyWidth() * dinosaur.getScale() && prey.getBbHeight() <= hold.preyHeight() * dinosaur.getScale();
    }

    /** Whether it was held a moment ago, by any dinosaur. */
    public static boolean isWary(LivingEntity prey) {
        return prey.hasEffect(ModEffects.wary());
    }

    /** Whether another one is holding this prey, so the rest should keep off. Only those care that catch prey like this themselves. */
    boolean isTaken(LivingEntity prey) {
        return (dinosaur.hold() != null || dinosaur.pouncing().canLeap()) && ModEffects.isHeld(prey) && prey != dinosaur.prey();
    }

    /** Whether it stands still to hold something. */
    public boolean isActive() {
        return dinosaur.action() == DinosaurAction.PIN || dinosaur.action() == DinosaurAction.SEIZE && dinosaur.isHoldingPrey();
    }

    void hurt(float amount) {
        pain += amount;
    }

    /** What it would hit first when it throws itself forward this far, in blocks at scale 1. */
    @Nullable LivingEntity findInFront(double reach) {
        AABB area = dinosaur.getBoundingBox().expandTowards(dinosaur.forward().scale((reach + 0.5) * dinosaur.getScale()))
            .expandTowards(0.0, -0.5, 0.0).inflate(0.3, 0.0, 0.3);
        return Victims.pick(dinosaur, area, dinosaur::distanceToSqr);
    }

    /**
     * Gets hold of prey that it has just caught, if that is possible. A raised shield stops it. Call this before the hit that goes with it,
     * because it also keeps the hit from knocking the prey away.
     *
     * @param delay ticks until it holds on properly
     */
    boolean take(LivingEntity prey, DamageSource source, int delay) {
        if (!canHold(prey) || prey.isDamageSourceBlocked(source) || !prey.addEffect(new MobEffectInstance(effect(), delay + dinosaur.hold().ticks()), dinosaur)) {
            return false;
        }
        // Covers the time it is held as well, so it works even if this dinosaur is gone by then.
        prey.addEffect(new MobEffectInstance(ModEffects.wary(), delay + dinosaur.hold().ticks() + RESPITE_TICKS), dinosaur);
        pain = 0.0F;
        dinosaur.setPrey(prey);
        return true;
    }

    private Holder<MobEffect> effect() {
        return dinosaur.hold().flat() ? ModEffects.pinned() : ModEffects.seized();
    }

    /** Runs on the server, after everything has moved. */
    void tick() {
        if (dinosaur.action() == DinosaurAction.SEIZE && dinosaur.actionTicks() == CLOSING_TICK) {
            close();
        }
        if (!dinosaur.isHoldingPrey()) {
            return;
        }
        if (closing && dinosaur.action() == DinosaurAction.NONE && dinosaur.isAlive()) {
            closing = false;
            dinosaur.start(DinosaurAction.PIN);
        }
        LivingEntity prey = dinosaur.prey();
        if (prey == null || !isActive() || pain >= dinosaur.hold().grip() * dinosaur.growth().strength() || !isCaught(prey)) {
            release();
        } else if (dinosaur.action() == DinosaurAction.PIN && dinosaur.hold().strikes().contains(dinosaur.actionTicks())) {
            dinosaur.playBiteSound();
            if (prey.hurt(dinosaur.damageSources().mobAttack(dinosaur), dinosaur.hold().damage() * dinosaur.might().damage())) {
                dinosaur.afterStrike(prey);
            }
        }
    }

    private void close() {
        LivingEntity prey = findInFront(dinosaur.hold().distance());
        if (prey != null && take(prey, dinosaur.damageSources().mobAttack(dinosaur), dinosaur.actionLength() - CLOSING_TICK)) {
            closing = true;
            dinosaur.playBiteSound();
        }
    }

    private boolean isCaught(LivingEntity prey) {
        return prey.isAlive() && prey.canBeSeenAsEnemy() && !prey.isPassenger() && prey.hasEffect(effect())
            && prey.closerThan(dinosaur, ESCAPE_DISTANCE * dinosaur.getScale());
    }

    /** Lets go of its prey. If it never gets to this, the effect still ends by itself. */
    void release() {
        LivingEntity prey = dinosaur.prey();
        if (prey != null) {
            prey.removeEffect(effect());
        }
        if (isActive()) {
            dinosaur.start(DinosaurAction.NONE);
        }
        dinosaur.setPrey(null);
        closing = false;
    }

    /** The step that brings it in front of its prey, on the side that moves it. The prey itself is never moved, because that would fight its player. */
    Vec3 stepToPrey() {
        LivingEntity prey = dinosaur.prey();
        if (prey == null) {
            return Vec3.ZERO;
        }
        dinosaur.turnTowards(prey.position());
        Vec3 step = prey.position().subtract(dinosaur.forward().scale(dinosaur.hold().distance() * dinosaur.getScale())).subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        return step.length() <= SETTLE_SPEED ? step : step.normalize().scale(SETTLE_SPEED);
    }
}
