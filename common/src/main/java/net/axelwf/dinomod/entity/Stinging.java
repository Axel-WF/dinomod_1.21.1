package net.axelwf.dinomod.entity;

import java.util.function.ToDoubleFunction;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Stinging, which hardly hurts but leaves {@link Venom}. On another dinosaur it counts where the needle goes in, like for a tranquilizer arrow:
 * the head takes the most, horns, frill and tail less, and plates stop it. Only a leg takes all of it. {@link Sting} has the numbers of a species.
 */
public final class Stinging {
    /** Ticks from one sting to the next. */
    private static final int INTERVAL = 40;
    /** How far from its joint the tip of the needle hits something, in blocks at scale 1. */
    private static final double REACH = 0.9;
    private static final DinosaurSounds.Sound HIT = new DinosaurSounds.Sound(SoundEvents.BEE_STING, 1.2F, 0.6F);

    private final DinosaurEntity dinosaur;
    private int readyAt;

    Stinging(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    public boolean isReady() {
        return dinosaur.sting() != null && dinosaur.tickCount >= readyAt;
    }

    /** Stings at what is in front of it, unless it did so a moment ago. */
    public boolean start() {
        if (!isReady() || !dinosaur.perform(DinosaurAction.STING)) {
            return false;
        }
        readyAt = dinosaur.tickCount + INTERVAL;
        return true;
    }

    /** Runs in every tick in which the needle comes down. Only the first one it hits gets the venom. */
    void strike() {
        Vec3 needle = dinosaur.joint(dinosaur.species().skeleton().index(dinosaur.sting().needle()));
        LivingEntity target = dinosaur.hasStruck() ? null : findTarget(needle);
        if (target == null) {
            return;
        }
        dinosaur.setStruck(target);
        dinosaur.setLastHurtMob(target);
        if (!(target instanceof DinosaurEntity other)) {
            hit(target, 1.0F);
            return;
        }
        DinosaurPart part = other.closestPart(needle);
        if (part.region().isShield()) {
            other.playDeflection();
        } else {
            other.strike(part, () -> hit(other, part.region().venomMultiplier()));
        }
    }

    /** With a rider, the closest of all that a bite would hit. */
    private @Nullable LivingEntity findTarget(Vec3 needle) {
        ToDoubleFunction<LivingEntity> distance = other -> DinosaurEntity.closestPoint(other, needle).distanceToSqr(needle);
        return dinosaur.riding().rider() != null ? Victims.pick(dinosaur, dinosaur.riding().biteTargets(), distance)
            : Victims.pick(dinosaur, AABB.ofSize(needle, 0.0, 0.0, 0.0).inflate(REACH * dinosaur.getScale()), distance);
    }

    /**
     * No venom gets in when it does not hurt, like through a raised shield.
     *
     * @param share of the venom that gets into its blood there
     */
    private boolean hit(LivingEntity target, float share) {
        if (!target.hurt(dinosaur.damageSources().sting(dinosaur), dinosaur.sting().damage() * dinosaur.might().damage())) {
            return false;
        }
        inject(target, share);
        return true;
    }

    /** Leaves its venom in somebody it has just hurt with the needle. */
    void inject(LivingEntity target, float share) {
        dinosaur.play(HIT);
        Venom.inject(target, dinosaur, dinosaur.sting().dose() * share * dinosaur.growth().strength());
    }
}
