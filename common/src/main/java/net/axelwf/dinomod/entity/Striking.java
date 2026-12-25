package net.axelwf.dinomod.entity;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The blows of a giant, which hit everything in their way once: whom, how hard, and where they fly. See {@link Blow}. */
public final class Striking {
    /** Looking less far to the side than this, any side will do. In degrees. */
    private static final float LOOKING_AHEAD = 5.0F;
    /** Share of the push that goes away from its body, and not to the side. */
    private static final double OUTWARDS = 0.4;
    /** What is left of a ring at its edge. */
    private static final float WEAKEST = 0.33F;
    private static final int DUST_RINGS = 3;
    private static final int DUST_PLACES = 14;
    private static final int DUST_PER_PLACE = 5;

    private final DinosaurEntity dinosaur;

    Striking(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    public boolean isAble() {
        return !dinosaur.blows().isEmpty();
    }

    private @Nullable Blow current() {
        for (Blow blow : dinosaur.blows()) {
            if (blow.isDoneWith(dinosaur.action())) {
                return blow;
            }
        }
        return null;
    }

    /** Whether the ground shakes in this tick of its action. Known on every side. */
    public boolean isShakingGround() {
        return dinosaur.isActing() && dinosaur.action().bitesAt(dinosaur.actionTicks()) && current() instanceof Blow blow && blow.reach() instanceof Blow.Ring;
    }

    /** Starts a blow. With somebody on its back it takes more care. */
    public boolean perform(Blow blow) {
        return dinosaur.perform(blow.ridden() != null && dinosaur.isVehicle() ? blow.ridden() : blow.action());
    }

    // ---- for its rider

    /** Swings its neck to the side the rider looks to, or its tail when he looks back. */
    void swing(Player rider) {
        float side = Mth.wrapDegrees(rider.getYRot() - dinosaur.yBodyRot);
        boolean toTheRight = Math.abs(side) < LOOKING_AHEAD ? dinosaur.getRandom().nextBoolean() : side > 0.0F;
        boolean behind = dinosaur.riding().isLookingBack(rider);
        dinosaur.blows().stream().filter(blow -> blow.reach() instanceof Blow.Arc arc && arc.behind() == behind && arc.toTheRight() == toTheRight).findFirst().ifPresent(this::perform);
    }

    void stomp() {
        dinosaur.blows().stream().filter(blow -> blow.reach() instanceof Blow.Ring).findFirst().ifPresent(this::perform);
    }

    // ---- hitting

    /** Whether this one would be hit if it stays where it is. */
    public boolean reaches(Blow blow, LivingEntity target) {
        return targets(blow).contains(target);
    }

    private List<LivingEntity> targets(Blow blow) {
        return switch (blow.reach()) {
            case Blow.Arc arc -> dinosaur.riding().targetsIn(arc.behind() ? dinosaur.forward().reverse() : dinosaur.forward(), arc.area(), dinosaur.getScale());
            case Blow.Ring ring -> {
                Vec3 middle = middle(ring);
                float scale = dinosaur.getScale();
                AABB area = AABB.ofSize(middle, 2.0 * ring.far() * scale, 2.0 * ring.height() * scale, 2.0 * ring.far() * scale);
                yield dinosaur.level().getEntitiesOfClass(LivingEntity.class, area, target -> dinosaur.canBite(target) && Math.abs(target.getY() - dinosaur.getY()) <= ring.height() * scale
                    && distance(target, middle) <= ring.far() * scale);
            }
        };
    }

    private Vec3 middle(Blow.Ring ring) {
        return dinosaur.position().add(dinosaur.forward().scale(ring.ahead() * dinosaur.getScale()));
    }

    private static double distance(LivingEntity target, Vec3 middle) {
        return DinosaurEntity.closestPoint(target, middle).subtract(middle).horizontalDistance();
    }

    /** Runs on the server in every tick in which the current action hurts. */
    void strike() {
        Blow blow = current();
        if (blow == null) {
            return;
        }
        if (blow.reach() instanceof Blow.Arc arc) {
            sweep(blow, arc);
        } else if (blow.reach() instanceof Blow.Ring ring) {
            shake(blow, ring);
        }
    }

    private void sweep(Blow blow, Blow.Arc arc) {
        DinosaurAction action = dinosaur.action();
        float ticks = action.lastBiteTick() - action.firstBiteTick() + 1.0F;
        float done = (dinosaur.actionTicks() - action.firstBiteTick() + 1.0F) / ticks;
        Vec3 ahead = dinosaur.forward();
        Vec3 way = new Vec3(-ahead.z, 0.0, ahead.x).scale(arc.toTheRight() ? 1.0 : -1.0);
        double front = Mth.lerp(done, -0.5, 0.5) * arc.area().width() * dinosaur.getScale();
        for (LivingEntity target : targets(blow)) {
            double side = target.position().subtract(dinosaur.position()).dot(way) - target.getBbWidth() / 2.0;
            // Something huge reaches all the way across, and is hit where it begins.
            if (side <= front || done >= 1.0F) {
                hit(target, blow, 1.0F, way.add(ahead.scale(arc.behind() ? -OUTWARDS : OUTWARDS)).normalize());
            }
        }
    }

    private void shake(Blow blow, Blow.Ring ring) {
        Vec3 middle = middle(ring);
        float scale = dinosaur.getScale();
        for (LivingEntity target : targets(blow)) {
            float share = (float) Mth.clamp((distance(target, middle) / scale - ring.full()) / (ring.far() - ring.full()), 0.0, 1.0);
            Vec3 away = target.position().subtract(middle).multiply(1.0, 0.0, 1.0).normalize();
            hit(target, blow, Mth.lerp(share, 1.0F, WEAKEST), away);
        }
        dinosaur.hitGround();
        dinosaur.playSound(SoundEvents.GENERIC_EXPLODE.value(), 1.5F * dinosaur.growth().loudness(), 0.5F);
        if (dinosaur.level() instanceof ServerLevel level) {
            for (int i = 0; i < DUST_RINGS * DUST_PLACES; i++) {
                double distance = ring.far() * scale * (i / DUST_PLACES + 1.0) / DUST_RINGS;
                double angle = Math.TAU * i / DUST_PLACES;
                Vec3 place = middle.add(Math.cos(angle) * distance, 0.0, Math.sin(angle) * distance);
                BlockState ground = level.getBlockState(BlockPos.containing(place).below());
                if (!ground.isAir()) {
                    level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), place.x, place.y + 0.2, place.z, DUST_PER_PLACE, 0.4, 0.1, 0.4, 0.25);
                }
            }
        }
    }

    private void hit(LivingEntity target, Blow blow, float share, Vec3 way) {
        if (dinosaur.hasBitten(target)) {
            return;
        }
        dinosaur.setStruck(target);
        DamageSource source = dinosaur.damageSources().mobAttack(dinosaur);
        if (!target.hurt(source, blow.damage() * share * dinosaur.might().damage())) {
            return;
        }
        dinosaur.setLastHurtMob(target);
        dinosaur.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2.0F, 0.5F);
        double weight = (1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * share * dinosaur.growth().strength();
        target.setDeltaMovement(target.getDeltaMovement().scale(0.5).add(way.scale(blow.push() * weight)).add(0.0, blow.lift() * weight, 0.0));
        target.hurtMarked = !(target instanceof Player player && player.getAbilities().flying);
        dinosaur.afterStrike(target);
    }
}
