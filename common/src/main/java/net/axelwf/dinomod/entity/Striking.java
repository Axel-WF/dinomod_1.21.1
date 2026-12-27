package net.axelwf.dinomod.entity;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;
import net.axelwf.dinomod.entity.ai.HuntGoal;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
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

/** Blows that hit everything in their way once: whom, how hard, and where they fly. See {@link Blow}. */
public final class Striking {
    /** Looking less far to the side than this, any side will do. In degrees. */
    private static final float LOOKING_AHEAD = 5.0F;
    /** Looking this much further to the side than its head turns is out of reach for its jaws, in degrees. */
    private static final float LOOKING_ASIDE = 5.0F;
    /** Share of the push that goes away from its body, and not to the side. */
    private static final double OUTWARDS = 0.4;
    /** What is left of a ring at its edge. */
    private static final float WEAKEST = 0.33F;
    /** How far something as big as itself flies from a {@link Blow.Sweep}, compared to somebody small. Everybody else by the root of how much bigger or smaller they are. */
    private static final double EQUAL_HEFT = 0.45;
    private static final double LEAST_HEFT = 0.1;
    /** Whoever flies less far than somebody small, but at least this far, gets out of step. */
    private static final double STAGGER_HEFT = 0.3;
    /** Ticks from the first in which a sweep hurts to the whoosh. */
    private static final int WHOOSH_DELAY = 2;
    /** Parts that sweep lower than this over the ground whirl up dust, in blocks at scale 1. */
    private static final double DUST_HEIGHT = 1.5;
    private static final int DUST_RINGS = 3;
    private static final int DUST_PLACES = 14;
    private static final int DUST_PER_PLACE = 5;

    private final DinosaurEntity dinosaur;
    private final BiteReach reach;
    /** The tick from which it can do a blow with a pause again. */
    private final Map<Blow, Integer> readyAt = new HashMap<>();

    Striking(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        this.reach = new BiteReach(dinosaur);
    }

    /** Has to run when the size of its bones has changed. */
    void reshape() {
        reach.forget();
    }

    /** Whether this one is so small that an attack on land has to go for its middle. */
    public boolean isMouthful(LivingEntity target) {
        return !dinosaur.isFree() && reach.swallows(target);
    }

    /**
     * Where a target has to be on land when this attack starts, to be hit if it stays there. For a {@link #isMouthful mouthful} that is its middle, for
     * all others their closest point.
     *
     * @param wanted where this species likes it to be
     * @return null if it is too low or too high for this attack
     */
    public @Nullable HuntGoal.Reach reach(DinosaurAction attack, LivingEntity target, HuntGoal.Reach wanted) {
        // Tails and blows have areas of their own.
        return dinosaur.isFree() || attack.lastBiteTick() < 0 || attack.isWhip() || blowOf(attack) != null ? wanted : reach.narrow(attack, target, wanted);
    }

    /** The bite for whoever stands right in front of its toes, or null if it has none. */
    public @Nullable DinosaurAction nearBite() {
        return dinosaur.species().animations().has(DinosaurAction.BITE_NEAR.animation()) ? DinosaurAction.BITE_NEAR : null;
    }

    /** Whether an attack from where it stands would hit somebody who moves on like this. It turns towards him for this many ticks, or not at all. */
    public boolean willHit(DinosaurAction attack, LivingEntity target, Vec3 velocity, int aiming) {
        return reach.willHit(attack, target, velocity, aiming);
    }

    public boolean isAble() {
        return !dinosaur.blows().isEmpty();
    }

    /** How far to the side its blows go that are neither ahead nor behind, in degrees, or 0 without any. */
    public float aside() {
        for (Blow blow : dinosaur.blows()) {
            if (blow.reach() instanceof Blow.Arc arc && !arc.behind() && arc.angle() != 0.0F) {
                return Math.abs(arc.angle());
            }
        }
        return 0.0F;
    }

    private @Nullable Blow current() {
        return blowOf(dinosaur.action());
    }

    private @Nullable Blow blowOf(DinosaurAction action) {
        for (Blow blow : dinosaur.blows()) {
            if (blow.isDoneWith(action)) {
                return blow;
            }
        }
        return null;
    }

    /** Whether the ground shakes in this tick of its action. Known on every side. */
    public boolean isShakingGround() {
        return dinosaur.isActing() && isHurting(dinosaur.actionTicks()) && current() instanceof Blow blow && blow.reach() instanceof Blow.Ring;
    }

    private int firstTick() {
        return current() instanceof Blow blow && blow.ticks() != null ? blow.ticks().first() : dinosaur.action().firstBiteTick();
    }

    /** The last tick in which its current action hurts, blow or not, or -1. */
    int lastTick() {
        return current() instanceof Blow blow && blow.ticks() != null ? blow.ticks().last() : dinosaur.action().lastBiteTick();
    }

    boolean isHurting(int tick) {
        return tick >= firstTick() && tick <= lastTick();
    }

    boolean isSweeping() {
        return current() instanceof Blow blow && blow.reach() instanceof Blow.Sweep;
    }

    /** The blow that sweeps all around it, or null if it has none or has to wait before the next. */
    public @Nullable Blow sweep() {
        for (Blow blow : dinosaur.blows()) {
            if (blow.reach() instanceof Blow.Sweep && isReady(blow)) {
                return blow;
            }
        }
        return null;
    }

    private boolean isReady(Blow blow) {
        return dinosaur.tickCount >= readyAt.getOrDefault(blow, 0);
    }

    /** Whether it swings to a side without turning there. */
    public boolean isAside() {
        return current() instanceof Blow blow && blow.reach() instanceof Blow.Arc arc && arc.angle() != 0.0F;
    }

    /** Starts any blow that would hit this one if it stays where it is. */
    public boolean start(LivingEntity target) {
        return start(target, Vec3.ZERO);
    }

    /** @param drift how far it gets compared to the target until the blow lands, in blocks. Whoever swims cannot stop that fast */
    public boolean start(LivingEntity target, Vec3 drift) {
        List<Blow> fitting = dinosaur.blows().stream().filter(blow -> targets(blow, drift).contains(target)).toList();
        return !fitting.isEmpty() && perform(fitting.get(dinosaur.getRandom().nextInt(fitting.size())));
    }

    /** Starts a blow. With somebody on its back it takes more care. */
    public boolean perform(Blow blow) {
        if (!isReady(blow) || !dinosaur.perform(blow.ridden() != null && dinosaur.isVehicle() ? blow.ridden() : blow.action())) {
            return false;
        }
        if (blow.pause() > 0) {
            readyAt.put(blow, dinosaur.tickCount + blow.pause());
        }
        return true;
    }

    // ---- for its rider

    /** Swings to the side the rider looks to, or its tail when he looks back, if it uses that. Returns false if it can only bite there. */
    boolean swing(Player rider) {
        if (!isAble()) {
            return false;
        }
        float side = Mth.wrapDegrees(rider.getYRot() - dinosaur.yBodyRot);
        boolean bites = blowOf(dinosaur.attacks().high()) == null;
        if (bites && (dinosaur.riding().isSprinting() || dinosaur.isFree() || Math.abs(side) <= dinosaur.getMaxHeadYRot() + LOOKING_ASIDE)) {
            return false;
        }
        boolean toTheRight = Math.abs(side) < LOOKING_AHEAD ? dinosaur.getRandom().nextBoolean() : side > 0.0F;
        // Whoever has neither a whip nor a blow for what is behind swings to that side.
        boolean behind = dinosaur.riding().isLookingBack(rider) && (dinosaur.attacks().whip() != null || dinosaur.blows().stream().anyMatch(blow -> blow.reach() instanceof Blow.Arc arc && arc.behind()));
        Optional<Blow> fitting = dinosaur.blows().stream().filter(blow -> blow.reach() instanceof Blow.Arc arc && arc.behind() == behind && arc.toTheRight() == toTheRight).findFirst();
        fitting.ifPresent(this::perform);
        return fitting.isPresent();
    }

    void stomp() {
        dinosaur.blows().stream().filter(blow -> blow.reach() instanceof Blow.Ring).findFirst().ifPresent(this::perform);
    }

    // ---- hitting

    private List<LivingEntity> targets(Blow blow) {
        return targets(blow, Vec3.ZERO);
    }

    private List<LivingEntity> targets(Blow blow, Vec3 drift) {
        return switch (blow.reach()) {
            case Blow.Arc arc -> dinosaur.riding().targetsIn(direction(arc), arc.area(), dinosaur.getScale(), drift);
            case Blow.Ring ring -> {
                Vec3 middle = middle(ring);
                float scale = dinosaur.getScale();
                AABB area = AABB.ofSize(middle, 2.0 * ring.far() * scale, 2.0 * ring.height() * scale, 2.0 * ring.far() * scale);
                yield dinosaur.level().getEntitiesOfClass(LivingEntity.class, area, target -> dinosaur.canBite(target) && Math.abs(target.getY() - dinosaur.getY()) <= ring.height() * scale
                    && distance(target, middle) <= ring.far() * scale);
            }
            case Blow.Sweep sweep -> around(blow.action(), target -> willHit(blow.action(), target, Vec3.ZERO, 0));
        };
    }

    /** Everybody it may hit who is no farther away than this attack gets. */
    private List<LivingEntity> around(DinosaurAction attack, Predicate<LivingEntity> filter) {
        double farthest = 2.0 * reach.farthest(attack);
        AABB area = AABB.ofSize(dinosaur.position(), farthest, farthest, farthest);
        return dinosaur.level().getEntitiesOfClass(LivingEntity.class, area, target -> dinosaur.canBite(target) && filter.test(target));
    }

    private Vec3 direction(Blow.Arc arc) {
        return Vec3.directionFromRotation(0.0F, dinosaur.yBodyRot + arc.angle());
    }

    private Vec3 middle(Blow.Ring ring) {
        return dinosaur.position().add(dinosaur.forward().scale(ring.ahead() * dinosaur.getScale()));
    }

    private static double distance(LivingEntity target, Vec3 middle) {
        return DinosaurEntity.closestPoint(target, middle).subtract(middle).horizontalDistance();
    }

    /** Runs on the server in every tick in which the current action hurts. Returns whether that is a blow. */
    boolean strike() {
        Blow blow = current();
        if (blow == null) {
            return false;
        }
        if (blow.reach() instanceof Blow.Arc arc) {
            sweep(blow, arc);
        } else if (blow.reach() instanceof Blow.Ring ring) {
            shake(blow, ring);
        } else if (blow.reach() instanceof Blow.Sweep sweep) {
            whirl(blow, sweep);
        }
        return true;
    }

    private void sweep(Blow blow, Blow.Arc arc) {
        float done = (dinosaur.actionTicks() - firstTick() + 1.0F) / (lastTick() - firstTick() + 1.0F);
        Vec3 outwards = direction(arc);
        // Seen along the way to what is behind it, its right is on the left.
        Vec3 way = new Vec3(-outwards.z, 0.0, outwards.x).scale(arc.behind() == arc.toTheRight() ? -1.0 : 1.0);
        double front = Mth.lerp(done, -0.5, 0.5) * arc.area().width() * dinosaur.getScale();
        for (LivingEntity target : targets(blow)) {
            double side = target.position().subtract(dinosaur.position()).dot(way) - target.getBbWidth() / 2.0;
            // Something huge reaches all the way across, and is hit where it begins.
            if (side <= front || done >= 1.0F) {
                hit(target, blow, 1.0F, way.add(outwards.scale(OUTWARDS)).normalize());
            }
        }
    }

    /** Hits whoever it has met since the last tick, and takes him along the way it turns. */
    private void whirl(Blow blow, Blow.Sweep sweep) {
        int tick = dinosaur.actionTicks();
        for (LivingEntity target : around(blow.action(), target -> !dinosaur.hasBitten(target) && reach.meets(blow.action(), target, tick, dinosaur.actionYaw()))) {
            Vec3 outwards = target.position().subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).normalize();
            Vec3 way = new Vec3(-outwards.z, 0.0, outwards.x).scale(reach.turnsRight(blow.action()) ? 1.0 : -1.0);
            double heft = Mth.clamp(EQUAL_HEFT * Math.sqrt(Ramming.bulk(dinosaur) / Ramming.bulk(target)), LEAST_HEFT, 1.0);
            if (hit(target, blow, 1.0F, heft * dinosaur.strength(), way.add(outwards.scale(OUTWARDS)).normalize()) && heft < 1.0 && heft >= STAGGER_HEFT) {
                Ramming.stagger(target);
            }
        }
        if (tick == firstTick() + WHOOSH_DELAY) {
            dinosaur.playSound(SoundEvents.PLAYER_ATTACK_SWEEP, 3.0F * dinosaur.growth().loudness(), 0.4F);
        }
        if (dinosaur.level() instanceof ServerLevel level) {
            for (DinosaurPart part : dinosaur.parts()) {
                if (part.region() == sweep.region() && part.getY() - dinosaur.getY() < DUST_HEIGHT * dinosaur.getScale()) {
                    dust(level, new Vec3(part.getX(), dinosaur.getY(), part.getZ()));
                }
            }
        }
    }

    private static void dust(ServerLevel level, Vec3 place) {
        BlockState ground = level.getBlockState(BlockPos.containing(place).below());
        if (!ground.isAir()) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), place.x, place.y + 0.2, place.z, DUST_PER_PLACE, 0.4, 0.1, 0.4, 0.25);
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
                dust(level, middle.add(Math.cos(angle) * distance, 0.0, Math.sin(angle) * distance));
            }
        }
    }

    private void hit(LivingEntity target, Blow blow, float share, Vec3 way) {
        hit(target, blow, share, (1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE)) * share * dinosaur.strength(), way);
    }

    /**
     * @param share of the damage
     * @param weight share of the push
     * @return whether it hurt
     */
    private boolean hit(LivingEntity target, Blow blow, float share, double weight, Vec3 way) {
        if (dinosaur.hasBitten(target) || !dinosaur.cover().letsHit(target)) {
            return false;
        }
        dinosaur.setStruck(target);
        DamageSource source = dinosaur.damageSources().mobAttack(dinosaur);
        float damage = (float) dinosaur.getAttributeValue(Attributes.ATTACK_DAMAGE) * blow.damage() * share;
        if (!target.hurt(source, damage)) {
            return false;
        }
        dinosaur.setLastHurtMob(target);
        dinosaur.playSound(SoundEvents.PLAYER_ATTACK_KNOCKBACK, 2.0F, 0.5F);
        target.setDeltaMovement(target.getDeltaMovement().scale(0.5).add(way.scale(blow.push() * weight)).add(0.0, blow.lift() * weight, 0.0));
        target.hurtMarked = !(target instanceof Player player && player.getAbilities().flying);
        dinosaur.concuss(target, damage);
        dinosaur.afterStrike(target);
        return true;
    }
}
