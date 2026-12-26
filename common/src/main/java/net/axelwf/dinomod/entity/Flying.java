package net.axelwf.dinomod.entity;

import java.util.HashSet;
import java.util.Set;
import net.axelwf.dinomod.entity.ai.Course;
import net.axelwf.dinomod.entity.ai.FreeSteering;
import net.axelwf.dinomod.entity.ai.WayFinder;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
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
    private static final int PARACHUTE_TICKS = 1200;
    /** Bushes and fences do not bother its wings. In blocks at scale 1. */
    private static final float LEAST_WING_HEIGHT = 3.0F;
    /** Blocks per tick by which it sinks when it is too tired to hover. */
    private static final double TIRED_SINK = 0.15;
    /** Looking further down than this while sprinting is a dive, in degrees. */
    private static final float DIVE_PITCH = 50.0F;
    /** Its way has to be this steep, and this many times faster than normal, to count as a dive. */
    private static final float DIVE_WAY = 40.0F;
    private static final float DIVE_PACE = 1.4F;
    /** Steepest way down it takes by itself when it does not want to stop there. */
    private static final float STOOP_WAY = 45.0F;
    /** How long after pulling out of a dive it still counts as one, in ticks. */
    private static final int DIVE_MEMORY = 5;
    /** Blocks per second under which it hovers. */
    private static final float ALMOST_STILL = 1.5F;
    /** Coming down at least this steeply means landing, in degrees. Any flatter and it only brushes the ground. */
    private static final float LANDING_PITCH = 10.0F;
    /** Blocks per second it still goes forward while landing. */
    private static final float LANDING_SPEED = 5.0F;
    /** And the least while it heads for the place where it wants to come down. */
    private static final float SLOWEST_APPROACH = 2.5F;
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
    /** How far around the body a dive still hits, in blocks. */
    private static final double RAM_MARGIN = 0.4;
    private static final double RAM_KNOCKBACK = 1.2;
    private static final String AIRBORNE_TAG = "Airborne";

    private final DinosaurEntity dinosaur;
    private final @Nullable Flight flight;
    private @Nullable FreeMotion motion;
    private float diveSpeed;
    private final @Nullable FreeSteering steering;
    private final @Nullable WayFinder wayFinder;
    private final Set<LivingEntity> struck = new HashSet<>();
    private Vec3 velocity = Vec3.ZERO;
    private boolean steered;
    private boolean landing;
    private @Nullable Touch touch;
    private @Nullable Vec3 destination;
    private float destinationSpeed;
    private boolean stopsThere;
    private int ticksSinceDive = DIVE_MEMORY + 1;
    private float divePace;

    Flying(DinosaurEntity dinosaur, @Nullable Flight flight) {
        this.dinosaur = dinosaur;
        this.flight = flight;
        this.steering = flight == null ? null : new FreeSteering(dinosaur, this::motion);
        setPace(1.0F);
        this.wayFinder = flight == null ? null : new WayFinder(dinosaur, steering);
    }

    /** Whether its species flies at all. */
    public boolean canFly() {
        return flight != null;
    }

    /** Whether it could leave the ground right now. */
    public boolean canTakeOff() {
        return flight != null && dinosaur.growth().hasReached(DinosaurAction.TAKE_OFF.from()) && !dinosaur.isAirborne() && !dinosaur.isActing() && !dinosaur.isKnockedOut() && dinosaur.isAlive()
            && (dinosaur.onGround() || dinosaur.isAfloat())
            && dinosaur.level().noBlockCollision(dinosaur, dinosaur.getBoundingBox().expandTowards(0.0, HEADROOM, 0.0)) && hasRoomForWings();
    }

    private boolean hasRoomForWings() {
        if (flight.glider() == null) {
            return true;
        }
        float scale = dinosaur.getScale();
        AABB wings = dinosaur.getBoundingBox().inflate(flight.glider().around() * scale, 0.0, flight.glider().around() * scale);
        return dinosaur.level().noBlockCollision(dinosaur, wings.setMinY(dinosaur.getY() + LEAST_WING_HEIGHT * scale).setMaxY(dinosaur.getY() + flight.glider().above() * scale));
    }

    /** The same for its rider, who hears about it when there is no room. */
    public void takeOff(Player rider) {
        if (!takeOff() && flight != null && !dinosaur.isAirborne() && !dinosaur.isActing() && (dinosaur.onGround() || dinosaur.isAfloat())) {
            rider.displayClientMessage(Component.translatable("flying.dinomod.no_room", dinosaur.getName()), true);
        }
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
        stopsThere = true;
    }

    /** The same without slowing down in front of it. */
    public void flyThrough(Vec3 place, float blocksPerSecond) {
        flyTowards(place, blocksPerSecond);
        stopsThere = false;
    }

    /** Blocks per second without hurrying, and with. */
    public FreeMotion motion() {
        return motion;
    }

    /** How fast it may be to still turn onto a place this far away, in blocks per second. Small ones hardly need to slow down for that. */
    public float approachSpeed(double distance) {
        if (flight == null || flight.glider() == null) {
            return motion.speed();
        }
        return Mth.clamp((float) distance * motion.turnSpeed() * Mth.DEG_TO_RAD / 2.0F, SLOWEST_APPROACH, motion.speed());
    }

    /** It has grown. */
    void setPace(float pace) {
        if (flight != null) {
            motion = flight.motion().at(pace);
            diveSpeed = flight.diveSpeed() * pace;
        }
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
        Course course = steering.ride(rider);
        if (landing) {
            course = new Course(course.yaw(), 0.0F, Mth.clamp(course.speed(), -motion.backSpeed(), LANDING_SPEED), true);
        } else if (course.speed() == motion.sprintSpeed() && course.pitch() >= DIVE_PITCH) {
            course = course.withSpeed(diveSpeed);
        }
        go(course);
    }

    /** Without a rider it goes where a goal sends it, or comes down. */
    private void steerAlone() {
        begin();
        landing = destination == null;
        if (landing) {
            go(new Course(dinosaur.getYRot(), 0.0F, 0.0F, true));
            return;
        }
        Vec3 way = destination.subtract(dinosaur.position());
        go(stopsThere ? wayFinder.course(way, destinationSpeed, DIVE_WAY) : wayFinder.courseThrough(way, destinationSpeed, STOOP_WAY));
        destination = null;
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

    private void go(Course course) {
        velocity = steering.follow(course);
        if (dinosaur.action() == DinosaurAction.TAKE_OFF) {
            velocity = velocity.add(0.0, LIFT * Math.max(1.0 - (double) (dinosaur.actionTicks() - LIFT_OFF_TICK) / LIFT_TICKS, 0.0), 0.0);
        } else if (landing) {
            velocity = new Vec3(velocity.x, Math.min(velocity.y, -Math.min(MIN_SINK + height() * SINK_PER_BLOCK, MAX_SINK)), velocity.z);
        } else if (hoverCost() > 0.0F && dinosaur.stamina().isExhausted() && isHovering(velocity)) {
            velocity = velocity.subtract(0.0, TIRED_SINK, 0.0);
        }
    }

    /** Blocks down to the ground or the water, as far as it looks. */
    private double height() {
        Vec3 feet = dinosaur.position();
        HitResult hit = dinosaur.level().clip(new ClipContext(feet, feet.subtract(0.0, SINK_LOOK, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, dinosaur));
        return hit.getType() == HitResult.Type.MISS ? SINK_LOOK : feet.y - hit.getLocation().y;
    }

    /** Stamina a second of hovering costs, or 0 for those who rest meanwhile. */
    float hoverCost() {
        return flight == null || flight.glider() == null ? 0.0F : flight.glider().hoverCost();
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
        if (flight.glider() != null) {
            // Its wings are too big to let it drop like a stone.
            dinosaur.floatDown(PARACHUTE_TICKS);
        }
    }

    /** Whether it flies faster than normal by its own strength, and not because it dives. */
    boolean isHurrying(Vec3 moved) {
        return moved.length() * TICKS_PER_SECOND > motion.speed() * SPRINT_PACE && !isDive(moved) && !(flight.glider() != null && FreeSteering.pitchOf(moved) >= flight.glider().pitch());
    }

    boolean isHovering(Vec3 moved) {
        return moved.length() * TICKS_PER_SECOND < ALMOST_STILL;
    }

    private boolean isDive(Vec3 way) {
        return way.length() * TICKS_PER_SECOND > motion.speed() * DIVE_PACE && FreeSteering.pitchOf(way) >= DIVE_WAY;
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
        return dinosaur.action() != DinosaurAction.GRAB && !struck.contains(target) && dinosaur.canBite(target) && target.canBeSeenAsEnemy();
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
        if (!dinosaur.cover().letsHit(target)) {
            return;
        }
        struck.add(target);
        Flight.Slam slam = flight.slam();
        float slowest = motion.speed() * DIVE_PACE;
        float force = Mth.clamp((divePace - slowest) / (diveSpeed - slowest), 0.0F, 1.0F);
        DamageSource source = dinosaur.damageSources().mobAttack(dinosaur);
        if (target.hurt(source, Mth.lerp(force, slam.minDamage(), slam.maxDamage()) * share * dinosaur.might().damage())) {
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
