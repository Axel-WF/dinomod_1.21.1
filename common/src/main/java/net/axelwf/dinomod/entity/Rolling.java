package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.animation.Pose;
import net.axelwf.dinomod.animation.RollCycle;
import net.axelwf.dinomod.mixin.LivingEntityAccessor;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Rolling around as a ball. It keeps its momentum: it takes a while to get fast, runs down hills, hardly gets up them, hops over ledges and
 * bounces off walls. A hard one knocks it silly. Whoever rides it stands on top and runs. Whichever side moves the dinosaur does the rolling,
 * so the rider's game when there is a rider. Everything else is up to the server, which only believes what it can see from the positions.
 */
public final class Rolling {
    private static final float TICKS_PER_SECOND = 20.0F;
    /** Blocks per tick it gains per tick along its way, to the side, and against it. */
    private static final double ACCELERATION = 0.022;
    private static final double SIDEWAYS = 0.045;
    private static final double BRAKING = 0.04;
    /** Share of its speed it has left after a tick in which nobody pushes it, and in one in which it wants to stop. */
    private static final double COASTING = 0.985;
    private static final double STOPPING = 0.88;
    private static final double IN_WATER = 0.9;
    /** What one block up costs of the square of its speed, and one down gives, in blocks per tick. */
    private static final double SLOPE = 0.08;
    /** How much faster than on level ground it gets down a hill, and how much of that it loses per tick. */
    private static final double FASTEST = 1.3;
    private static final double SLOWING_DOWN = 0.006;
    /** Slower than this it stands, in blocks per tick. */
    private static final double STANDING = 0.01;
    /** The highest ledge it hops on, in blocks, how fast it takes off for that, and how many ticks before. */
    private static final double HOP_HEIGHT = 1.25;
    private static final double HOP_SPEED = 0.42;
    private static final double HOP_TICKS = 3.0;
    private static final double HOP_DISTANCE = 0.3;
    /** Slower than this it just rolls up, in blocks per tick. */
    private static final double SLOW = 0.2;
    private static final double AIR_DRAG = 0.98;
    /** Share of its speed it bounces off a wall with. */
    private static final double BOUNCE = 0.5;
    /** Share of its top speed from which a wall knocks it silly, and how much of its speed has to be gone from one tick to the next. */
    private static final double DAZING = 0.75;
    private static final double STOPPED = 0.4;
    /** How far from it a wall can be by the time the server hears of it, in blocks. */
    private static final double WALL_DISTANCE = 1.5;
    /** Slower than this, in blocks per tick, it hurts nobody and makes no dust. */
    private static final double HARMLESS_SPEED = 0.15;
    private static final double SPEED_SMOOTHING = 0.4;
    private static final double BODY_MARGIN = 0.3;
    private static final float MEDIUM_SLOWDOWN = 0.35F;
    /** How far others fly, compared to being hit by horns. */
    private static final double FORCE = 0.6;
    /** Degrees per tick by which it turns to where it rolls. */
    private static final float TURN_SPEED = 14.0F;
    /** Ticks into rolling up until the shell is closed, and into opening until it is no ball any more. */
    private static final int CLOSED_TICK = 6;
    private static final int OPEN_TICK = 3;
    /** Ticks in which its rider gets up, and sits down again. */
    private static final int RISE_FROM = 2;
    private static final int RISE_TICKS = 7;
    /** When it wants to stop, it waits this long until it is this close to a whole turn. */
    private static final int PATIENCE = 12;
    private static final float WHOLE = 0.12F;
    private static final int DUST_INTERVAL = 2;
    /** Sounds per turn. */
    private static final int RUMBLES = 3;

    private final DinosaurEntity dinosaur;
    private final @Nullable Roll roll;
    private final @Nullable Ramming ramming;
    private final RollCycle cycle = new RollCycle();
    private final int body;
    /** Whether its rider or a goal wants it to roll. */
    private boolean wanted;
    /** Whether it still has to start, because it was busy before. */
    private boolean pending;
    private int ticks;
    private int stopping;
    /** Blocks per tick, level with the ground. Measured, because with a rider the server does not move it. */
    private Vec3 speed = Vec3.ZERO;
    /** The same, but where it is going to. Only on the side that moves it. */
    private Vec3 pace = Vec3.ZERO;
    /** Where it is pushed to, of length 1 or 0. */
    private Vec3 push = Vec3.ZERO;
    private boolean hopping;

    Rolling(DinosaurEntity dinosaur, @Nullable Roll roll, int body) {
        this.dinosaur = dinosaur;
        this.roll = roll;
        this.body = body;
        this.ramming = roll == null ? null : new Ramming(dinosaur, roll.speed(), roll.minDamage(), roll.maxDamage(), FORCE, this::reactTo);
    }

    public boolean canRoll() {
        return roll != null;
    }

    public boolean isWanted() {
        return wanted;
    }

    /** What its rider or a goal wants, on both sides. */
    public void setWanted(boolean wanted) {
        this.wanted = wanted;
        pending = wanted;
        push = Vec3.ZERO;
    }

    /** From when it starts to roll up until it starts to open again. */
    public boolean isActive() {
        return dinosaur.action() == DinosaurAction.CURL || dinosaur.action() == DinosaurAction.ROLL;
    }

    /** Whether it opens up right now, by itself or because a wall did that. */
    private boolean isOpening() {
        return roll != null && (dinosaur.action() == DinosaurAction.UNCURL || dinosaur.action() == DinosaurAction.DAZED);
    }

    /** Whether there is nothing of it to see but its shell. Known on every side. */
    public boolean isBall() {
        return dinosaur.action() == DinosaurAction.ROLL || dinosaur.action() == DinosaurAction.CURL && dinosaur.actionTicks() >= CLOSED_TICK
            || isOpening() && dinosaur.actionTicks() <= OPEN_TICK;
    }

    private boolean canGoOn() {
        return dinosaur.isAlive() && !dinosaur.isKnockedOut() && !dinosaur.isInDeepWater() && !dinosaur.isInLava() && (dinosaur.riding().rider() == null || !dinosaur.stamina().isExhausted());
    }

    // ---- on every side

    /** Called when its action has changed. */
    void actionChanged() {
        if (dinosaur.action() == DinosaurAction.CURL) {
            pace = level(dinosaur.moved());
            hopping = false;
            dinosaur.riding().control().reset();
        } else if (isOpening()) {
            wanted = false;
            push = Vec3.ZERO;
        }
    }

    /** Has to run after it has moved, and before it is posed. */
    void turnOver() {
        if (roll == null) {
            return;
        }
        boolean rolling = dinosaur.action() == DinosaurAction.ROLL;
        Vec3 moved = level(dinosaur.moved());
        float covered = (float) (moved.dot(dinosaur.forward()) < 0.0 ? -moved.length() : moved.length()) / (roll.stride() * dinosaur.getScale());
        float before = cycle.turns(1.0F);
        cycle.tick(covered, rolling);
        if (rolling && dinosaur.level().isClientSide && dinosaur.onGround() && Mth.floor(before * RUMBLES) != Mth.floor(cycle.turns(1.0F) * RUMBLES)) {
            dinosaur.playLocally(roll.rumble(), 1.0F);
        }
    }

    void turn(Pose pose, float partialTick) {
        cycle.apply(pose, body, partialTick);
    }

    /** Turns since it was born, for whoever runs on top. */
    public float turns(float partialTick) {
        return cycle.turns(partialTick);
    }

    /** How much its rider stands on top instead of sitting, from 0 to 1. */
    public float upright(float partialTick) {
        if (dinosaur.action() == DinosaurAction.ROLL) {
            return 1.0F;
        }
        float time = Mth.clamp((dinosaur.actionTicks() + partialTick - 1.0F - RISE_FROM) / RISE_TICKS, 0.0F, 1.0F);
        float risen = time * time * (3.0F - 2.0F * time);
        return dinosaur.action() == DinosaurAction.CURL ? risen : isOpening() ? 1.0F - risen : 0.0F;
    }

    /** @param sitting where he would sit, from its position */
    Vec3 balance(Vec3 sitting) {
        return sitting.lerp(new Vec3(0.0, roll.height() * dinosaur.getScale(), 0.0), upright(1.0F));
    }

    // ---- rolling, on the side that moves it

    /** Pushes it where the keys of its rider point, seen from where he looks. */
    void steer(Player rider) {
        Vec3 keys = new Vec3(Math.signum(rider.xxa), 0.0, Math.signum(rider.zza));
        push = !wanted ? Vec3.ZERO : keys.normalize().yRot(-rider.getYRot() * Mth.DEG_TO_RAD);
        hopping = wanted && ((LivingEntityAccessor) rider).dinomod$isJumping();
    }

    /** The same without a rider. Null lets it coast. */
    public void headFor(@Nullable Vec3 place) {
        push = place == null ? Vec3.ZERO : level(place.subtract(dinosaur.position())).normalize();
    }

    /** Whether it still rolls by itself, also a bit after it has opened up. */
    boolean carries() {
        return isActive() || isOpening() && pace.length() > STANDING;
    }

    void travel() {
        double top = roll.speed() / TICKS_PER_SECOND * dinosaur.vigor();
        Vec3 way = dinosaur.action() != DinosaurAction.ROLL || !wanted ? pace.scale(STOPPING) : push.lengthSqr() == 0.0 ? pace.scale(COASTING) : pushed(top);
        if (dinosaur.isInWater()) {
            way = way.scale(IN_WATER);
        }
        if (way.length() < STANDING) {
            way = Vec3.ZERO;
        }
        if (dinosaur.action() == DinosaurAction.ROLL && dinosaur.onGround() && (hopping || way.length() > SLOW && isAtLedge(way))) {
            dinosaur.setDeltaMovement(way.x, HOP_SPEED, way.z);
        }
        if (hitsHead(way)) {
            pace = way.scale(-BOUNCE);
            way = Vec3.ZERO;
        } else {
            pace = way;
        }
        Vec3 before = dinosaur.position();
        if (dinosaur.action() == DinosaurAction.ROLL) {
            // Rolls over the next step as well if it is still in the air from the last one. Vanilla only steps up from the ground.
            dinosaur.setOnGround(true);
        }
        dinosaur.setDeltaMovement(way.x, dinosaur.getDeltaMovement().y, way.z);
        dinosaur.move(MoverType.SELF, dinosaur.getDeltaMovement());
        Vec3 done = dinosaur.position().subtract(before);
        if (dinosaur.horizontalCollision) {
            pace = new Vec3(bounce(way.x, done.x), 0.0, bounce(way.z, done.z));
        }
        climb(done.y, top);
        dinosaur.setDeltaMovement(pace.x, (dinosaur.getDeltaMovement().y - dinosaur.getGravity()) * AIR_DRAG, pace.z);
        face();
    }

    /** Along its way it takes a while, to the side it goes faster, and against it brakes. */
    private Vec3 pushed(double top) {
        double now = pace.length();
        Vec3 way = now < STANDING ? push : pace.normalize();
        double along = push.dot(way);
        Vec3 changed = pace.add(way.scale(along * (along < 0.0 ? BRAKING : ACCELERATION))).add(push.subtract(way.scale(along)).scale(SIDEWAYS));
        double most = Math.max(top, now - SLOWING_DOWN);
        return changed.length() > most ? changed.normalize().scale(most) : changed;
    }

    private static double bounce(double wanted, double done) {
        return Math.abs(wanted - done) < 1.0E-5 ? wanted : -wanted * BOUNCE;
    }

    /** Height costs speed, and gives it back. */
    private void climb(double height, double top) {
        double now = pace.length();
        if (height != 0.0 && now > 0.0) {
            pace = pace.scale(Math.min(Math.sqrt(Math.max(now * now - SLOPE * height, 0.0)), Math.max(top * FASTEST, now)) / now);
        }
    }

    /** Whether something is in the way that it gets onto with a hop. */
    private boolean isAtLedge(Vec3 way) {
        double now = way.length();
        AABB there = dinosaur.getBoundingBox().move(way.scale((now * HOP_TICKS + HOP_DISTANCE) / now));
        AABB higher = dinosaur.getBoundingBox().move(0.0, HOP_HEIGHT, 0.0);
        return !isFree(there.move(0.0, 0.1, 0.0)) && isFree(there.move(0.0, HOP_HEIGHT, 0.0)) && isFree(higher);
    }

    /** Whether there is something in front of whoever stands on top. */
    private boolean hitsHead(Vec3 way) {
        Player rider = dinosaur.riding().rider();
        return rider != null && dinosaur.action() == DinosaurAction.ROLL && way.lengthSqr() > 0.0 && !isFree(rider.getBoundingBox().deflate(0.05).move(way)) && isFree(rider.getBoundingBox().deflate(0.05));
    }

    private boolean isFree(AABB box) {
        return dinosaur.level().noBlockCollision(dinosaur, box);
    }

    /** Turns to where it rolls. From behind it is the same ball, so when it comes back from a wall it rolls backwards. */
    private void face() {
        if (dinosaur.action() != DinosaurAction.ROLL || pace.length() < STANDING * 2.0) {
            return;
        }
        float yaw = (float) (Mth.atan2(pace.z, pace.x) * Mth.RAD_TO_DEG) - 90.0F;
        if (Mth.degreesDifferenceAbs(dinosaur.getYRot(), yaw) > 90.0F) {
            yaw += 180.0F;
        }
        dinosaur.setYRot(Mth.approachDegrees(dinosaur.getYRot(), yaw, TURN_SPEED));
        dinosaur.yBodyRot = dinosaur.getYRot();
    }

    /** Takes a share of its speed, on the side that moves it. All of it means that it bounces back. */
    void lose(float share) {
        pace = pace.scale(share >= 1.0F ? -BOUNCE : 1.0F - share);
    }

    private static Vec3 level(Vec3 way) {
        return way.multiply(1.0, 0.0, 1.0);
    }

    // ---- on the server

    /** Nobody steers it any more. It goes on as fast as it was. */
    void riderLeft() {
        pace = speed;
        setWanted(false);
    }

    void tick() {
        if (roll == null) {
            return;
        }
        if (pending && !isActive() && canGoOn() && dinosaur.onGround() && dinosaur.perform(DinosaurAction.CURL)) {
            pending = false;
            ticks = 0;
            stopping = 0;
            speed = level(dinosaur.moved());
            ramming.start();
        }
        if (dinosaur.action() != DinosaurAction.ROLL) {
            return;
        }
        ticks++;
        Vec3 before = speed;
        Vec3 moved = level(dinosaur.moved());
        speed = before.lerp(moved, SPEED_SMOOTHING);
        if (before.length() > HARMLESS_SPEED && moved.dot(before.normalize()) < before.length() * STOPPED && isAtWall(before.normalize())) {
            hitWall(before.length());
            if (dinosaur.action() != DinosaurAction.ROLL) {
                return;
            }
        }
        if (!wanted || !canGoOn()) {
            wanted = false;
            stop();
            return;
        }
        if (speed.length() > HARMLESS_SPEED) {
            if (ticks % DUST_INTERVAL == 0 && dinosaur.onGround()) {
                throwDust(dinosaur.position(), 3);
            }
            ramming.hitAll(dinosaur.getBoundingBox().inflate(BODY_MARGIN), ticks, speed.length(), speed.normalize());
        }
    }

    /** Opens up as soon as it has turned over completely, or nearly. In the air it waits for the ground. */
    private void stop() {
        stopping++;
        if (dinosaur.onGround() || dinosaur.isInWater()) {
            if (cycle.missing() <= WHOLE || stopping >= PATIENCE) {
                dinosaur.start(DinosaurAction.UNCURL);
            }
        }
    }

    /** Whether something is there that is too high to hop on. */
    private boolean isAtWall(Vec3 way) {
        return !isFree(dinosaur.getBoundingBox().move(way.scale(WALL_DISTANCE)).move(0.0, HOP_HEIGHT, 0.0));
    }

    private void hitWall(double before) {
        speed = Vec3.ZERO;
        boolean hard = before >= roll.speed() / TICKS_PER_SECOND * DAZING;
        dinosaur.playSound(SoundEvents.GOAT_RAM_IMPACT, hard ? 3.0F : 1.2F, hard ? 0.5F : 0.7F);
        if (hard) {
            dinosaur.start(DinosaurAction.DAZED);
            throwDust(dinosaur.position().add(0.0, dinosaur.getBbHeight() / 2.0, 0.0), 30);
        }
    }

    private boolean reactTo(Ramming.Weight weight) {
        if (weight != Ramming.Weight.SMALL) {
            byte event = weight == Ramming.Weight.HUGE ? Charging.STOPPED_EVENT : Charging.SLOWED_EVENT;
            lose(lossOf(event));
            dinosaur.level().broadcastEntityEvent(dinosaur, event);
        }
        return true;
    }

    static float lossOf(byte event) {
        return event == Charging.STOPPED_EVENT ? 1.0F : MEDIUM_SLOWDOWN;
    }

    private void throwDust(Vec3 place, int amount) {
        BlockState ground = dinosaur.getBlockStateOn();
        if (!ground.isAir() && dinosaur.level() instanceof ServerLevel level) {
            level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), place.x, place.y + 0.1, place.z, amount, 0.4, 0.1, 0.4, 0.15);
        }
    }
}
