package net.axelwf.dinomod.entity;

import java.util.HashMap;
import java.util.Map;
import net.axelwf.dinomod.entity.ai.DinosaurMoveControl;
import net.axelwf.dinomod.entity.ai.DinosaurNavigation;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Running things over. It scrapes the ground, then gets faster and faster, and can turn less and less. Small animals fly out of the way,
 * medium ones cost it some speed, huge ones stop it, and walls knock it silly. Whichever side moves the dinosaur does the running,
 * so the rider's game when there is a rider. Everything else is up to the server.
 */
public final class Charging {
    private static final float TICKS_PER_SECOND = 20.0F;
    /** When it already moves this fast, in blocks per tick, it starts without scraping the ground. */
    private static final double RUNNING_START = 0.25;
    private static final float TURN_EASING = 0.2F;
    /** Share of its turning speed it has without a rider, so others can jump out of the way. */
    private static final float BLIND_RAGE = 0.4F;
    /** Blocks per tick it loses per tick when its rider pulls back. */
    private static final float BRAKING = 0.08F;
    /** Blocks per tick by which it can be faster than it gets along, when something is in the way. */
    private static final float PUSHING = 0.05F;
    /** Slower than this, in blocks per tick, nobody gets hurt. */
    private static final double HARMLESS_SPEED = 0.15;
    /** From this speed on a wall knocks it silly. Before, it just stops. */
    private static final double DAZING_SPEED = 0.3;
    private static final double SPEED_SMOOTHING = 0.4;
    /** The rider's game moves on for a moment before it hears about a wall. */
    private static final double WALL_WARNING_TICKS = 2.0;
    /** How long it takes until it can hit the same one again. */
    private static final int HIT_INTERVAL = 20;
    /** How far around the body it hits, in blocks. */
    private static final double BODY_MARGIN = 0.5;
    /** Width times width times height, in cubic blocks. A zombie has 0.7, a cow 1.1, a Utahraptor 2, an iron golem 5 and a Tyrannosaurus 60. */
    private static final float MEDIUM_BULK = 1.5F;
    private static final float HUGE_BULK = 20.0F;
    private static final float MEDIUM_SLOWDOWN = 0.35F;
    /** How long the ones that are too big to push stagger. */
    private static final int STAGGER_TICKS = 40;
    private static final int DUST_INTERVAL = 2;
    /** Ticks into scraping at which the ground flies. */
    private static final int SCRAPE_FROM = 4;
    private static final int SCRAPE_TO = 7;
    static final byte SLOWED_EVENT = 100;
    static final byte STOPPED_EVENT = 101;

    private final DinosaurEntity dinosaur;
    private final @Nullable Charge charge;
    private final Map<LivingEntity, Integer> lastHits = new HashMap<>();
    /** Whether the rider holds the key. */
    private boolean wanted;
    /** Whether it still has to start, because it was busy when the key went down. */
    private boolean pending;
    private boolean scraping;
    private int ticks;
    /** Measured, because with a rider the server does not move it. */
    private double speed;
    /** Blocks per tick it wants to go. Only on the side that moves it. */
    private float pace;
    private float turn;
    /** Where it runs without a rider, in degrees. */
    private float heading;

    Charging(DinosaurEntity dinosaur, @Nullable Charge charge) {
        this.dinosaur = dinosaur;
        this.charge = charge;
    }

    /** Whether its species does this at all, it is old enough, and it has what it takes. */
    public boolean canCharge() {
        return charge != null && dinosaur.growth().hasReached(DinosaurAction.SCRAPE.from()) && dinosaur.dimorphism().charges();
    }

    public boolean isWanted() {
        return wanted;
    }

    /** What its rider wants, on both sides. */
    public void setWanted(boolean wanted) {
        this.wanted = wanted;
        if (!dinosaur.level().isClientSide) {
            pending = wanted;
            if (!wanted) {
                stop();
            }
        }
    }

    /** Whether it is running, after scraping the ground. */
    public boolean isActive() {
        return dinosaur.isCharging();
    }

    /** Whether it is running or about to. */
    public boolean isBusy() {
        return scraping || isActive();
    }

    /** Blocks per tick it covers. Only on the server. */
    public double speed() {
        return speed;
    }

    /** Ticks since it started to run. */
    public int ticks() {
        return ticks;
    }

    public boolean start() {
        if (!canCharge() || isBusy() || !canGoOn() || !dinosaur.onGround()) {
            return false;
        }
        if (dinosaur.moved().horizontalDistance() > RUNNING_START && !dinosaur.isRooted()) {
            run();
            return true;
        }
        scraping = dinosaur.perform(DinosaurAction.SCRAPE);
        return scraping;
    }

    private void run() {
        lastHits.clear();
        ticks = 0;
        speed = dinosaur.moved().horizontalDistance();
        heading = dinosaur.getYRot();
        dinosaur.setCharging(true);
    }

    /** Slows down like after any run. */
    public void stop() {
        scraping = false;
        pending = false;
        if (isActive()) {
            dinosaur.setCharging(false);
        }
    }

    /** Called on every side when it starts to run. */
    void begin() {
        pace = (float) dinosaur.moved().horizontalDistance();
        turn = 0.0F;
    }

    private boolean canGoOn() {
        return dinosaur.isAlive() && !dinosaur.isKnockedOut() && !dinosaur.action().isInvoluntary() && !dinosaur.isInDeepWater()
            && (dinosaur.riding().rider() == null || !dinosaur.stamina().isExhausted());
    }

    void tick() {
        if (charge == null) {
            return;
        }
        if (dinosaur.action() == DinosaurAction.SCRAPE && dinosaur.actionTicks() >= SCRAPE_FROM && dinosaur.actionTicks() <= SCRAPE_TO) {
            throwDust(6);
        }
        if (scraping && dinosaur.action() != DinosaurAction.SCRAPE) {
            scraping = false;
            if (canGoOn()) {
                run();
            }
        }
        if (pending && start()) {
            pending = false;
        }
        if (!isActive()) {
            return;
        }
        ticks++;
        speed = Mth.lerp(SPEED_SMOOTHING, speed, dinosaur.moved().horizontalDistance());
        if (!canGoOn() || dinosaur.isRooted()) {
            stop();
            return;
        }
        if (isAtWall()) {
            hitWall();
            return;
        }
        if (speed > HARMLESS_SPEED) {
            if (ticks % DUST_INTERVAL == 0) {
                throwDust(4);
            }
            hitEveryone();
        }
    }

    // ---- running, on the side that moves it

    /** Turns it a bit and speeds it up, or slows it down when its rider pulls back. */
    public void steer(float yaw, boolean braking) {
        steer(yaw, 1.0F, braking);
    }

    /** The same without a rider. */
    public void steerAhead() {
        steer(heading, BLIND_RAGE, false);
    }

    public void aimAt(Vec3 place) {
        heading = (float) (Mth.atan2(place.z - dinosaur.getZ(), place.x - dinosaur.getX()) * Mth.RAD_TO_DEG) - 90.0F;
    }

    private void steer(float yaw, float control, boolean braking) {
        Physique.Agility agility = dinosaur.physique().agility();
        float top = charge.speed() / TICKS_PER_SECOND;
        float turnSpeed = Mth.lerp(Math.min(pace / top, 1.0F), agility.turnSpeed(), charge.turnSpeed()) * control;
        float wantedTurn = Mth.clamp(Mth.wrapDegrees(yaw - dinosaur.getYRot()) * TURN_EASING, -turnSpeed, turnSpeed);
        turn = Mth.approach(turn, wantedTurn, agility.turnAcceleration());
        dinosaur.setYRot(dinosaur.getYRot() + turn);
        pace = braking ? Math.max(pace - BRAKING, 0.0F) : Math.min(pace + top / (charge.buildUp() * TICKS_PER_SECOND), top * dinosaur.vigor());
        if (dinosaur.horizontalCollision) {
            pace = Math.min(pace, (float) dinosaur.moved().horizontalDistance() + PUSHING);
        }
    }

    /** What to pass to {@code setSpeed} to run as fast as it wants. */
    public float input() {
        return (float) (dinosaur.speedModifierFor(pace) * dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED));
    }

    /** Takes a share of its speed, on the side that moves it. */
    void lose(float share) {
        pace *= 1.0F - share;
        dinosaur.setDeltaMovement(dinosaur.getDeltaMovement().multiply(1.0F - share, 1.0, 1.0F - share));
        dinosaur.riding().control().resume(input());
        ((DinosaurMoveControl) dinosaur.getMoveControl()).resume(input());
    }

    static float lossOf(byte event) {
        return event == STOPPED_EVENT ? 1.0F : MEDIUM_SLOWDOWN;
    }

    private void slowDown(byte event) {
        speed *= 1.0F - lossOf(event);
        lose(lossOf(event));
        dinosaur.level().broadcastEntityEvent(dinosaur, event);
    }

    // ---- what it runs into, on the server

    private boolean isAtWall() {
        double distance = charge.reach() * dinosaur.getScale() + speed * WALL_WARNING_TICKS;
        return ((DinosaurNavigation) dinosaur.getNavigation()).hasWall(dinosaur.position().add(dinosaur.forward().scale(distance)));
    }

    private void hitWall() {
        boolean hard = speed >= DAZING_SPEED;
        stop();
        slowDown(STOPPED_EVENT);
        if (!hard) {
            return;
        }
        dinosaur.start(DinosaurAction.DAZED);
        dinosaur.playSound(SoundEvents.GOAT_RAM_IMPACT, 4.0F, 0.4F);
        dinosaur.playSound(SoundEvents.HOSTILE_BIG_FALL, 3.0F, 0.6F);
        Vec3 horns = dinosaur.position().add(dinosaur.forward().scale((charge.reach() + 1.0) * dinosaur.getScale())).add(0.0, dinosaur.getEyeHeight() / 2.0, 0.0);
        BlockState wall = dinosaur.level().getBlockState(BlockPos.containing(horns));
        throwBits(wall.isAir() ? dinosaur.getBlockStateOn() : wall, horns, 60, 1.0);
    }

    private void hitEveryone() {
        hitAll(dinosaur.getBoundingBox().inflate(BODY_MARGIN));
        for (DinosaurPart part : dinosaur.parts()) {
            if (part.region().strikes()) {
                hitAll(part.getBoundingBox().inflate(dinosaur.physique().biteMargin() * dinosaur.getScale()));
            }
        }
    }

    private void hitAll(AABB area) {
        for (LivingEntity target : dinosaur.level().getEntitiesOfClass(LivingEntity.class, area, dinosaur::canBite)) {
            Integer lastHit = lastHits.get(target);
            if (isActive() && (lastHit == null || ticks - lastHit >= HIT_INTERVAL)) {
                lastHits.put(target, ticks);
                hit(target);
            }
        }
    }

    private void hit(LivingEntity target) {
        float power = (float) Math.min(speed * TICKS_PER_SECOND / charge.speed(), 1.0);
        DamageSource source = dinosaur.damageSources().mobAttack(dinosaur);
        boolean shielded = target.isDamageSourceBlocked(source);
        if (!target.hurt(source, Mth.lerp(power, charge.minDamage(), charge.maxDamage()) * dinosaur.might().damage()) && !shielded) {
            return;
        }
        dinosaur.setLastHurtMob(target);
        dinosaur.playSound(SoundEvents.GOAT_RAM_IMPACT, 1.5F + 2.0F * power, 0.55F);
        float bulk = target.getBbWidth() * target.getBbWidth() * target.getBbHeight();
        if (bulk >= HUGE_BULK) {
            stagger(target);
            stop();
            slowDown(STOPPED_EVENT);
            return;
        }
        boolean medium = bulk >= MEDIUM_BULK;
        push(target, power, medium);
        dinosaur.perform(DinosaurAction.TOSS);
        if (medium) {
            slowDown(SLOWED_EVENT);
        }
    }

    /** Out of the way, to the side it stands on. */
    private void push(LivingEntity target, float power, boolean medium) {
        Vec3 ahead = dinosaur.forward();
        Vec3 right = new Vec3(-ahead.z, 0.0, ahead.x);
        double side = target.position().subtract(dinosaur.position()).dot(right) < 0.0 ? -1.0 : 1.0;
        Vec3 way = right.scale(side * (medium ? 0.5 : 0.9)).add(ahead.scale(medium ? 0.7 : 0.4)).scale(0.4 + 0.8 * power).add(0.0, medium ? 0.3 : 0.4 + 0.3 * power, 0.0);
        target.setDeltaMovement(target.getDeltaMovement().add(way.scale(1.0 - target.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE))));
        target.hurtMarked = !(target instanceof Player player && player.getAbilities().flying);
    }

    /** Too big to move, but not to feel it. */
    private static void stagger(LivingEntity target) {
        target.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, STAGGER_TICKS, 3, false, false));
        if (target instanceof DinosaurEntity other && other.action().isAttack()) {
            other.start(DinosaurAction.NONE);
        }
    }

    private void throwDust(int amount) {
        throwBits(dinosaur.getBlockStateOn(), dinosaur.position().add(dinosaur.forward().scale(2.0 * dinosaur.getScale())).add(0.0, 0.2, 0.0), amount, 0.8);
    }

    private void throwBits(BlockState state, Vec3 place, int amount, double spread) {
        if (!state.isAir() && dinosaur.level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), place.x, place.y, place.z, amount, spread, spread / 4.0, spread, 0.2);
        }
    }
}
