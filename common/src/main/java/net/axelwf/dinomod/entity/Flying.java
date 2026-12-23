package net.axelwf.dinomod.entity;

import java.util.HashSet;
import java.util.List;
import java.util.Set;
import net.axelwf.dinomod.entity.ai.FreeSteering;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Taking off, flying and coming down again. Whoever moves the dinosaur steers it: the rider's own game, or the server.
 * The server alone decides whether it is in the air and what a dive hits.
 */
public final class Flying {
    /** Ticks into taking off at which the feet leave the ground. */
    static final int LIFT_OFF_TICK = 8;
    private static final float TICKS_PER_SECOND = 20.0F;
    private static final int LIFT_TICKS = 12;
    /** Blocks per tick upwards right after leaving the ground. */
    private static final double LIFT = 0.42;
    private static final double HEADROOM = 2.5;
    private static final float MAX_PITCH = 85.0F;
    /** Looking further down than this while sprinting is a dive, in degrees. */
    private static final float DIVE_PITCH = 50.0F;
    /** Its way has to be this steep, and this many times faster than normal, to count as a dive. */
    private static final float DIVE_WAY = 40.0F;
    private static final float DIVE_PACE = 1.4F;
    /** How long after pulling out of a dive it still counts as one, in ticks. */
    private static final int DIVE_MEMORY = 5;
    /** Blocks per second under which braking turns into backing up. */
    private static final float ALMOST_STILL = 1.5F;
    /** Coming down at least this steeply means landing, in degrees. Any flatter and it only brushes the ground. */
    private static final float LANDING_PITCH = 10.0F;
    /** Blocks per second it still goes forward while landing. */
    private static final float LANDING_SPEED = 5.0F;
    /** Blocks per tick it sinks while landing, right above the ground and at most, and by how much more per block of height. */
    private static final double MIN_SINK = 0.12;
    private static final double MAX_SINK = 0.5;
    private static final double SINK_PER_BLOCK = 0.03;
    private static final double SINK_LOOK = 16.0;
    /** Blocks above solid ground from which its rider's game may say that it touched it. */
    private static final double TOUCH_DISTANCE = 1.5;
    /** Water this deep ends the flight, in blocks. */
    private static final double DITCHING_DEPTH = 0.8;
    /** Faster than this many times its normal speed costs stamina. */
    private static final float SPRINT_PACE = 1.1F;
    /** How far a drugged one strays off its way, in degrees, and how fast. */
    private static final float WOBBLE = 14.0F;
    private static final float WOBBLE_SPEED = 0.13F;
    /** How far around the body a dive still hits, in blocks. */
    private static final double RAM_MARGIN = 0.4;
    private static final double RAM_KNOCKBACK = 1.2;
    private static final int LOOK_INTERVAL = 4;
    /** How far ahead it looks for obstacles: a fixed distance in blocks, plus what it covers in this many ticks. */
    private static final double LOOK_DISTANCE = 6.0;
    private static final double LOOK_TICKS = 16.0;
    private static final double SLOW_DOWN_DISTANCE = 12.0;
    /** Degrees to the side and up of ways around an obstacle, the best ones first. */
    private static final List<float[]> DETOURS = List.of(new float[] {0.0F, 0.0F}, new float[] {0.0F, -30.0F}, new float[] {45.0F, -10.0F}, new float[] {-45.0F, -10.0F},
        new float[] {0.0F, -65.0F}, new float[] {90.0F, -20.0F}, new float[] {-90.0F, -20.0F}, new float[] {150.0F, -30.0F});
    private static final String AIRBORNE_TAG = "Airborne";

    private final DinosaurEntity dinosaur;
    private final @Nullable Flight flight;
    private final @Nullable FreeSteering steering;
    private final Set<LivingEntity> struck = new HashSet<>();
    private Vec3 velocity = Vec3.ZERO;
    private boolean steered;
    private boolean landing;
    private @Nullable Touch touch;
    private @Nullable Vec3 destination;
    private float destinationSpeed;
    private float[] detour = DETOURS.getFirst();
    private int nextLook;
    private int ticksSinceDive = DIVE_MEMORY + 1;
    private float divePace;

    Flying(DinosaurEntity dinosaur, @Nullable Flight flight) {
        this.dinosaur = dinosaur;
        this.flight = flight;
        this.steering = flight == null ? null : new FreeSteering(dinosaur, flight.motion());
    }

    /** Whether its species flies at all. */
    public boolean canFly() {
        return flight != null;
    }

    /** Whether it could leave the ground right now. */
    public boolean canTakeOff() {
        return flight != null && !dinosaur.isAirborne() && !dinosaur.isActing() && !dinosaur.isKnockedOut() && dinosaur.isAlive()
            && (dinosaur.onGround() || dinosaur.isAfloat())
            && dinosaur.level().noBlockCollision(dinosaur, dinosaur.getBoundingBox().expandTowards(0.0, HEADROOM, 0.0));
    }

    /** Vaults into the air, on the server. */
    public boolean takeOff() {
        return canTakeOff() && dinosaur.perform(DinosaurAction.TAKE_OFF);
    }

    /** Starts to come down, or changes its mind. For the side that steers it. */
    public void toggleLanding() {
        landing = !landing;
    }

    public boolean isLanding() {
        return landing;
    }

    /** Heads for a place, for this tick only. Without this it comes down. For goals. */
    public void flyTowards(Vec3 place, float blocksPerSecond) {
        destination = place;
        destinationSpeed = blocksPerSecond;
    }

    /** Blocks per second without hurrying, and with. */
    public FreeMotion motion() {
        return flight.motion();
    }

    /** What its rider's game has to tell the server, once. */
    public @Nullable Touch takeTouch() {
        Touch taken = touch;
        touch = null;
        return taken;
    }

    /** Lets its rider steer: forward goes where the rider looks, up and down as well. */
    void steer(Player rider) {
        begin();
        FreeMotion motion = flight.motion();
        float ahead = Math.signum(rider.zza);
        float side = Math.signum(rider.xxa);
        float yaw = dinosaur.getYRot();
        float pitch = 0.0F;
        float speed = 0.0F;
        if (ahead < 0.0F) {
            yaw = rider.getYRot();
            speed = steering.speed() > ALMOST_STILL ? 0.0F : -motion.backSpeed();
        } else if (ahead > 0.0F || side != 0.0F) {
            yaw = rider.getYRot() - (float) Mth.atan2(side, ahead) * Mth.RAD_TO_DEG;
            pitch = ahead > 0.0F ? Mth.clamp(rider.getXRot(), -MAX_PITCH, MAX_PITCH) : 0.0F;
            boolean hurrying = ahead > 0.0F && dinosaur.riding().isSprinting();
            speed = !hurrying ? motion.speed() : pitch >= DIVE_PITCH ? flight.diveSpeed() : motion.sprintSpeed();
        }
        if (landing) {
            pitch = 0.0F;
            speed = Mth.clamp(speed, -motion.backSpeed(), LANDING_SPEED);
        }
        go(yaw, pitch, speed, ahead < 0.0F || landing);
    }

    /** Without a rider it goes where a goal sends it, or comes down. */
    private void steerAlone() {
        begin();
        landing = destination == null;
        if (landing) {
            go(dinosaur.getYRot(), 0.0F, 0.0F, true);
            return;
        }
        Vec3 way = destination.subtract(dinosaur.position());
        destination = null;
        float yaw = (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
        float pitch = Mth.clamp(FreeSteering.pitchOf(way), -DIVE_WAY, DIVE_WAY);
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            detour = findDetour(yaw, pitch, way.length());
        }
        float speed = destinationSpeed * Math.min((float) (way.length() / SLOW_DOWN_DISTANCE) + 0.2F, 1.0F);
        go(yaw + detour[0], detour[1] == 0.0F ? pitch : Math.min(pitch, 0.0F) + detour[1], speed, false);
    }

    /** The first way that nothing stands in. */
    private float[] findDetour(float yaw, float pitch, double distance) {
        double look = Math.min(LOOK_DISTANCE + velocity.length() * LOOK_TICKS, distance);
        AABB body = dinosaur.getBoundingBox();
        for (float[] turn : DETOURS) {
            Vec3 way = Vec3.directionFromRotation(Math.max((turn[1] == 0.0F ? pitch : Math.min(pitch, 0.0F)) + turn[1], -MAX_PITCH), yaw + turn[0]);
            boolean clear = true;
            for (double step = body.getXsize(); clear && step <= look; step += body.getXsize()) {
                clear = dinosaur.level().noBlockCollision(dinosaur, body.move(way.scale(step)));
            }
            if (clear) {
                return turn;
            }
        }
        return DETOURS.getLast();
    }

    /** Picks up whatever speed it has when this side starts to steer it. */
    private void begin() {
        if (!steered) {
            steered = true;
            landing = false;
            touch = null;
            steering.start(dinosaur.moved());
        }
    }

    private void go(float yaw, float pitch, float speed, boolean brake) {
        float groggy = dinosaur.grogginess();
        if (groggy > 0.0F) {
            float sway = dinosaur.tickCount * WOBBLE_SPEED;
            yaw += Mth.sin(sway) * WOBBLE * groggy;
            pitch += Mth.sin(sway * 1.7F) * WOBBLE * groggy;
        }
        velocity = steering.steer(yaw, pitch, speed * dinosaur.vigor(), brake);
        if (dinosaur.action() == DinosaurAction.TAKE_OFF) {
            velocity = velocity.add(0.0, LIFT * Math.max(1.0 - (double) (dinosaur.actionTicks() - LIFT_OFF_TICK) / LIFT_TICKS, 0.0), 0.0);
        } else if (landing) {
            velocity = new Vec3(velocity.x, Math.min(velocity.y, -Math.min(MIN_SINK + height() * SINK_PER_BLOCK, MAX_SINK)), velocity.z);
        }
    }

    /** Blocks down to the ground or the water, as far as it looks. */
    private double height() {
        Vec3 feet = dinosaur.position();
        HitResult hit = dinosaur.level().clip(new ClipContext(feet, feet.subtract(0.0, SINK_LOOK, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, dinosaur));
        return hit.getType() == HitResult.Type.MISS ? SINK_LOOK : feet.y - hit.getLocation().y;
    }

    /** Moves it in the air, on the side that is in charge of that. */
    void travel() {
        if (dinosaur.riding().rider() == null) {
            steerAlone();
        }
        Vec3 from = dinosaur.position();
        dinosaur.setDeltaMovement(velocity);
        dinosaur.move(MoverType.SELF, velocity);
        dinosaur.setDeltaMovement(velocity);
        if (dinosaur.horizontalCollision) {
            double wanted = velocity.horizontalDistance();
            steering.slow(wanted < 1.0E-3 ? 0.0F : (float) Math.min(dinosaur.position().subtract(from).horizontalDistance() / wanted, 1.0));
        }
        if (dinosaur.verticalCollision && dinosaur.action() != DinosaurAction.TAKE_OFF) {
            boolean lands = dinosaur.verticalCollisionBelow && (landing || steering.pitch() >= LANDING_PITCH);
            boolean dives = lands && isDive(velocity);
            steering.level();
            if (lands && dinosaur.level().isClientSide) {
                touch = dives ? Touch.SLAM : Touch.LAND;
            } else if (lands) {
                touchDown(dives);
            }
        }
    }

    /** Ends the flight on the ground, on the server. */
    public void touchDown(boolean dives) {
        if (!dinosaur.isAirborne() || dinosaur.level().noBlockCollision(dinosaur, dinosaur.getBoundingBox().expandTowards(0.0, -TOUCH_DISTANCE, 0.0))) {
            return;
        }
        dinosaur.setAirborne(false);
        if (dives && ticksSinceDive <= DIVE_MEMORY) {
            dinosaur.start(DinosaurAction.SLAM);
            dinosaur.hitGround();
            if (struck.isEmpty()) {
                splash(AABB.ofSize(dinosaur.position().add(dinosaur.forward()), 1.0, 1.0, 1.0));
            }
        } else {
            dinosaur.start(DinosaurAction.TOUCH_DOWN);
        }
    }

    /** Whether the dive that just ended hit something, so it is back on its feet sooner. */
    boolean hasStruck() {
        return !struck.isEmpty();
    }

    /** Runs on both sides, after everything has moved. */
    void tick(Vec3 moved) {
        if (flight == null) {
            return;
        }
        if (!dinosaur.isAirborne() || !dinosaur.isControlledByLocalInstance()) {
            steered = false;
            touch = null;
        }
        if (!dinosaur.level().isClientSide && dinosaur.isAirborne()) {
            dinosaur.resetFallDistance();
            boolean ditched = dinosaur.action() != DinosaurAction.TAKE_OFF && dinosaur.getFluidHeight(FluidTags.WATER) > DITCHING_DEPTH;
            if (!dinosaur.isAlive() || ditched) {
                fall(moved);
            }
            tickDive(moved);
        }
    }

    /** Whatever kept it up is gone. */
    void fall(Vec3 moved) {
        dinosaur.setAirborne(false);
        dinosaur.setDeltaMovement(moved);
    }

    /** Whether it flies faster than normal by its own strength, and not because it dives. */
    boolean isHurrying(Vec3 moved) {
        return moved.length() * TICKS_PER_SECOND > flight.motion().speed() * SPRINT_PACE && !isDive(moved);
    }

    boolean isHovering(Vec3 moved) {
        return moved.length() * TICKS_PER_SECOND < ALMOST_STILL;
    }

    private boolean isDive(Vec3 way) {
        return way.length() * TICKS_PER_SECOND > flight.motion().speed() * DIVE_PACE && FreeSteering.pitchOf(way) >= DIVE_WAY;
    }

    private void tickDive(Vec3 moved) {
        if (isDive(moved)) {
            ticksSinceDive = 0;
            divePace = (float) moved.length() * TICKS_PER_SECOND;
        } else if (++ticksSinceDive > DIVE_MEMORY) {
            struck.clear();
            return;
        }
        // What it passed through in this tick, not only where it is now.
        AABB passed = dinosaur.partBounds().inflate(RAM_MARGIN).expandTowards(moved.reverse());
        for (LivingEntity target : dinosaur.level().getEntitiesOfClass(LivingEntity.class, passed, this::canStrike)) {
            if (isInTheWay(target, moved)) {
                strike(target, 1.0F);
                splash(target.getBoundingBox());
            }
        }
    }

    private boolean isInTheWay(LivingEntity target, Vec3 moved) {
        for (DinosaurPart part : dinosaur.parts()) {
            if ((part.region() == HitRegion.HEAD || part.region() == HitRegion.BODY)
                && isTouching(target, part.getBoundingBox().inflate(RAM_MARGIN).expandTowards(moved.reverse()))) {
                return true;
            }
        }
        return false;
    }

    private static boolean isTouching(LivingEntity target, AABB area) {
        return target instanceof DinosaurEntity other ? other.touches(area) : target.getBoundingBox().intersects(area);
    }

    private boolean canStrike(LivingEntity target) {
        return !struck.contains(target) && dinosaur.canBite(target) && target.canBeSeenAsEnemy();
    }

    private void splash(AABB middle) {
        AABB area = middle.inflate(flight.slam().radius());
        dinosaur.level().getEntitiesOfClass(LivingEntity.class, area, this::canStrike).forEach(target -> {
            if (isTouching(target, area)) {
                strike(target, 0.5F);
            }
        });
    }

    private void strike(LivingEntity target, float share) {
        struck.add(target);
        Flight.Slam slam = flight.slam();
        float slowest = flight.motion().speed() * DIVE_PACE;
        float force = Mth.clamp((divePace - slowest) / (flight.diveSpeed() - slowest), 0.0F, 1.0F);
        DamageSource source = dinosaur.damageSources().mobAttack(dinosaur);
        if (target.hurt(source, Mth.lerp(force, slam.minDamage(), slam.maxDamage()) * share)) {
            target.knockback(RAM_KNOCKBACK * share, dinosaur.getX() - target.getX(), dinosaur.getZ() - target.getZ());
        }
        if (share == 1.0F) {
            dinosaur.playBiteSound();
        }
    }

    void save(CompoundTag tag) {
        if (flight != null) {
            tag.putBoolean(AIRBORNE_TAG, dinosaur.isAirborne());
        }
    }

    void load(CompoundTag tag) {
        if (flight != null) {
            dinosaur.setAirborne(tag.getBoolean(AIRBORNE_TAG));
        }
    }

    /** How it met the ground. */
    public enum Touch {
        LAND,
        SLAM
    }
}
