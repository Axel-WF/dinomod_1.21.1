package net.axelwf.dinomod.entity;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Predicate;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Running into others: who gets hurt, how much, and where they fly. What that does to the one who runs is up to {@link Charging} and {@link Rolling}. Runs on the server. */
final class Ramming {
    /** How long it takes until it can hit the same one again. */
    private static final int HIT_INTERVAL = 20;
    /** Width times width times height, in cubic blocks. A zombie has 0.7, a cow 1.1, a Utahraptor 2, an iron golem 5 and a Tyrannosaurus 60. */
    private static final float MEDIUM_BULK = 1.5F;
    private static final float HUGE_BULK = 20.0F;
    /** How long the ones that are too big to push stagger. */
    private static final int STAGGER_TICKS = 40;
    private static final float TICKS_PER_SECOND = 20.0F;

    private final DinosaurEntity dinosaur;
    private final float topSpeed;
    private final float minDamage;
    private final float maxDamage;
    private final double force;
    private final Predicate<Weight> reaction;
    private final Map<LivingEntity, Integer> lastHits = new HashMap<>();
    private boolean running;

    /**
     * @param topSpeed blocks per second at which it hits the hardest
     * @param minDamage what being hit costs at the lowest speed that hurts
     * @param maxDamage the same at top speed
     * @param force how far others fly, 1 for horns
     * @param reaction what it does after it has hit somebody of that weight. Returns whether it goes on
     */
    Ramming(DinosaurEntity dinosaur, float topSpeed, float minDamage, float maxDamage, double force, Predicate<Weight> reaction) {
        this.dinosaur = dinosaur;
        this.topSpeed = topSpeed;
        this.minDamage = minDamage;
        this.maxDamage = maxDamage;
        this.force = force;
        this.reaction = reaction;
    }

    /** Width times width times height, in cubic blocks. */
    static float bulk(LivingEntity target) {
        return target.getBbWidth() * target.getBbWidth() * target.getBbHeight();
    }

    /** Too big to be pushed around. */
    static boolean isHuge(LivingEntity target) {
        return bulk(target) >= HUGE_BULK;
    }

    void start() {
        lastHits.clear();
        running = true;
    }

    /**
     * Hits everybody in this area who was not hit a moment ago.
     *
     * @param ticks since it started
     * @param speed blocks per tick
     * @param ahead where it runs to
     */
    void hitAll(AABB area, int ticks, double speed, Vec3 ahead) {
        for (LivingEntity target : dinosaur.level().getEntitiesOfClass(LivingEntity.class, area, dinosaur::canBite)) {
            Integer lastHit = lastHits.get(target);
            if (running && (lastHit == null || ticks - lastHit >= HIT_INTERVAL)) {
                lastHits.put(target, ticks);
                hit(target, speed, ahead);
            }
        }
    }

    private void hit(LivingEntity target, double speed, Vec3 ahead) {
        float power = (float) Math.min(speed * TICKS_PER_SECOND / topSpeed, 1.0);
        DamageSource source = dinosaur.damageSources().mobAttack(dinosaur);
        boolean shielded = target.isDamageSourceBlocked(source);
        float damage = Mth.lerp(power, minDamage, maxDamage) * dinosaur.might().damage();
        boolean hurt = target.hurt(source, damage);
        if (!hurt && !shielded) {
            return;
        }
        dinosaur.setLastHurtMob(target);
        dinosaur.playSound(SoundEvents.GOAT_RAM_IMPACT, 1.5F + 2.0F * power, 0.55F);
        float bulk = bulk(target);
        Weight weight = isHuge(target) ? Weight.HUGE : bulk >= MEDIUM_BULK ? Weight.MEDIUM : Weight.SMALL;
        if (weight == Weight.HUGE) {
            stagger(target);
        } else {
            push(target, power, weight == Weight.MEDIUM, ahead);
        }
        if (hurt) {
            dinosaur.concuss(target, damage);
        }
        running = reaction.test(weight);
    }

    /** Out of the way, to the side it stands on. */
    private void push(LivingEntity target, float power, boolean medium, Vec3 ahead) {
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        double side = target.position().subtract(dinosaur.position()).dot(right) < 0.0 ? -1.0 : 1.0;
        Vec3 way = right.scale(side * (medium ? 0.5 : 0.9)).add(ahead.scale(medium ? 0.7 : 0.4)).scale(0.4 + 0.8 * power).add(0.0, medium ? 0.3 : 0.4 + 0.3 * power, 0.0);
        target.setDeltaMovement(target.getDeltaMovement().add(way.scale(force).scale(1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE))));
        target.hurtMarked = !(target instanceof Player player && player.getAbilities().flying);
    }

    /** Too big to move, but not to feel it. */
    private static void stagger(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STAGGER_TICKS, 3, false, false));
        if (target instanceof DinosaurEntity other) {
            other.flinch();
        }
    }

    enum Weight {
        /** Flies out of the way. */
        SMALL,
        /** The same, but it costs some speed. */
        MEDIUM,
        /** Stops whoever runs into it. */
        HUGE
    }
}
