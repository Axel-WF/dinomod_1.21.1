package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.DinoMod;
import net.axelwf.dinomod.entity.ai.Course;
import net.axelwf.dinomod.entity.ai.FreeSteering;
import net.axelwf.dinomod.entity.ai.WayFinder;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.mixin.LivingEntityAccessor;
import net.axelwf.dinomod.zoo.Tank;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * Going under water and coming up again. Whoever moves the dinosaur steers it: the rider's own game, or the server.
 * The server alone decides whether it dives. At the surface it swims like any other dinosaur.
 * An aquatic one dives all the time, also at the surface, until it is {@link Stranding stranded}.
 */
public final class Diving {
    private static final float TICKS_PER_SECOND = 20.0F;
    /** Looking further down than this while going forward takes it under, and it stays there until its rider looks up to this, in degrees. */
    private static final float GO_DOWN = 30.0F;
    private static final float STAY_DOWN = 12.0F;
    private static final float MAX_PITCH = 70.0F;
    /** Steepest way without a rider, and on its way up to breathe. */
    private static final float CHOSEN_PITCH = 50.0F;
    private static final float RISING_PITCH = -30.0F;
    /** Water it needs under its feet to go under, in blocks. */
    private static final double ROOM_BELOW = 0.5;
    /** This close to its swimming depth it is at the surface, in blocks. */
    private static final double AT_SURFACE = 0.3;
    /** From this depth it comes up by itself when nothing leads it further down, in blocks. */
    private static final double NEAR_SURFACE = 2.5;
    /** Share of the missing height it rises or sinks per tick close to the surface. */
    private static final double BUOYANCY = 0.15;
    /** Blocks per tick with the keys for up and down, and how much of that it gains per tick. */
    private static final float LIFT = 0.2F;
    private static final float LIFT_GAIN = 0.03F;
    /** Share of the missing height it makes up for per tick when a goal wants it level with something. */
    private static final double LEVELING = 0.08;
    /** Blocks per tick when it unfolds its legs because the water gets too shallow, and over ledges at the bottom. */
    private static final double STAND_UP_SPEED = 0.35;
    private static final double LEDGE_SPEED = 0.25;
    private static final double LEDGE_HEIGHT = 3.0;
    /** Room it leaves between its body and the shore when it has to stay in the water, and how high above it that is looked for, in blocks. */
    private static final double SHORE_ROOM = 0.3;
    private static final int WATER_ABOVE = 4;
    /** How far ahead a big one looks for shallows, in blocks, and how much water it wants to have below it then. */
    private static final int SHALLOWS_AHEAD = 24;
    /** Further off than this it turns on the spot first where there is little room, in degrees. */
    private static final float SHARP_TURN = 40.0F;
    private static final int SOUNDING = 4;
    private static final double SPARE = 1.0;
    /** How many times its depth the ground may reach above its feet. Above 1, so it either lies low or stands, and nothing in between. */
    private static final double TUCK = 1.5;
    /** Share of its speed it keeps per tick while it stands up. */
    private static final float WADING = 0.88F;
    private static final double GRAVITY = 0.08;
    /** Faster than this many times its normal speed costs stamina. */
    private static final float SPRINT_PACE = 1.1F;
    /** An aquatic one swims from this depth on, and strands on the ground when there is less than the other, in blocks at scale 1. A small one, whose water is never measured that deep, only has to be covered by it. */
    private static final double SWIMMING_DEPTH = 2.5;
    private static final double STRANDING_DEPTH = 2.0;
    /** Coming up faster than this while it sprints it leaps out of the water, in blocks per tick. */
    private static final double LEAP_FROM = 0.26;
    /** From so many blocks per tick on, for every block per second of its sprint, it leaps as high as it can. That is what it gets to on a steep way up. */
    private static final double FULL_LEAP = 0.0304;
    /** This much of it is already out when it takes off, measured from its swimming depth, in blocks. For a small one only this share of that depth. */
    private static final double LEAP_DEPTH = 0.8;
    private static final double SMALL_LEAP_DEPTH = 0.6;
    private static final double LEAP_GRAVITY = 0.055;
    /** Leaving the water sounds softer than falling into it. */
    private static final float LEAP_LOUDNESS = 0.5F;
    /** The same for a little jump: from how deep down, how high, and how fast ahead, in blocks and blocks per tick. */
    private static final double DEEPEST_SKIP = 1.5;
    private static final double SKIP_HEIGHT = 0.9;
    private static final double SKIP_SPEED = 0.14;
    /** With this on top of the normal use of 1, air lasts three times as long. */
    private static final AttributeModifier AIR = new AttributeModifier(DinoMod.id("riding_diver"), 2.0, AttributeModifier.Operation.ADD_VALUE);
    private static final ResourceLocation STRENGTH = DinoMod.id("in_deep_water");
    private static final String DIVING_TAG = "Diving";
    /** Only its box runs into things, and nose and tail reach far beyond that. From this radius on, in blocks, all of it is looked after. */
    private static final double LONG = 2.0;
    /** Hit boxes end a little before the tips of nose and tail, so room is left between them and the glass, as a share of its radius. */
    private static final double MARGIN = 0.16;
    /** How far it may reach into a wall before it is pushed back, and how fast that goes at most, in blocks and blocks per tick. */
    private static final double REACHING = 0.25;
    private static final double PUSH = 0.6;
    /** After a push it heads for open water for this long, in ticks. */
    private static final int TURNING_AWAY = 40;
    /** In a tank it takes its time, so that it can turn. A share of its normal speed. */
    private static final float TANK_PACE = 0.5F;
    /** It hangs when it gets no further than this in so many ticks, in blocks. */
    private static final double STUCK_WAY = 1.0;
    private static final int STUCK_TICKS = 100;

    private final DinosaurEntity dinosaur;
    private final @Nullable Dive dive;
    private @Nullable FreeMotion motion;
    private final @Nullable FreeSteering steering;
    private final @Nullable WayFinder wayFinder;
    private Vec3 velocity = Vec3.ZERO;
    private float lift;
    private boolean steered;
    private boolean sinking;
    private boolean leaping;
    /** How high a goal wants it to leap, in blocks, or 0 for as high as it can. */
    private double leapHeight;
    private @Nullable Course course;
    /** Blocks per tick straight up that go with the course. */
    private float rise;
    /** What throws it forward or up in this tick besides that, in blocks. */
    private Vec3 thrust = Vec3.ZERO;
    /** The last tick in which a goal led it through the water. */
    private int ledAt = -2;
    /** The last tick in which a goal wanted it to stay in the water. */
    private int keptAt = -2;
    /** Where it was some seconds ago, and whether it has not got away from there. */
    private Vec3 mark = Vec3.ZERO;
    private boolean stuck;
    /** Until when it heads away from a wall, and where to. */
    private int awayUntil;
    private Vec3 away = Vec3.ZERO;

    Diving(DinosaurEntity dinosaur, @Nullable Dive dive) {
        this.dinosaur = dinosaur;
        this.dive = dive;
        this.motion = dive == null ? null : dive.motion();
        this.steering = dive == null ? null : new FreeSteering(dinosaur, this::motion);
        this.wayFinder = dive == null ? null : dive.aquatic() ? WayFinder.inWater(dinosaur, steering, dive.snout()) : new WayFinder(dinosaur, steering);
    }

    /** Whether its species dives at all. */
    public boolean canDive() {
        return dive != null;
    }

    /** Whether its species lives in the water, and has no legs to leave it with. */
    public boolean isAquatic() {
        return dive != null && dive.aquatic();
    }

    /** Whether it is where its species lives: swimming in the sea, or out of the water. */
    public boolean isAtHome() {
        return isAquatic() ? dinosaur.isDiving() : !dinosaur.isInWater();
    }

    /** Whether it is in its element: in water too deep to stand in, at the surface or under it. */
    public boolean isSwimming() {
        return dive != null && dinosaur.isAfloat();
    }

    /** Blocks per second without hurrying, and with. */
    public FreeMotion motion() {
        return motion;
    }

    /** It has grown. */
    void setPace(float pace) {
        if (dive != null) {
            motion = dive.motion().at(pace);
        }
    }

    /** Height of its belly above its feet. */
    public double belly() {
        return dive.belly() * dinosaur.getScale();
    }

    float bankHeight() {
        return dive.bankHeight();
    }

    /** The middle of its body, around which it tilts. */
    public Vec3 center() {
        return dinosaur.position().add(0.0, dive.middle() * dinosaur.getScale(), 0.0);
    }

    /** Whether its rider holds the key to go down. Both sides know. */
    public boolean isSinking() {
        return sinking;
    }

    public void setSinking(boolean sinking) {
        this.sinking = sinking;
    }

    /**
     * Follows a course for this tick, and goes under for it. For goals.
     *
     * @param above how much higher it wants to be, in blocks, which it also gets without going forward
     */
    public void swim(Course course, double above) {
        this.course = course;
        rise = (float) Mth.clamp(above * LEVELING, -LIFT, LIFT);
        ledAt = dinosaur.tickCount;
        if (canGoUnder()) {
            dinosaur.setDiving(true);
        }
    }

    /** Throws it this many blocks somewhere, in this tick only, whatever else it does. For goals whose animation leaves that to them. */
    public void push(Vec3 step) {
        thrust = step;
    }

    /** In this tick it stops at the shore instead of swimming up on it. For goals of those that can also walk. */
    public void stayInWater() {
        keptAt = dinosaur.tickCount;
    }

    private boolean isKeptInWater() {
        return dinosaur.tickCount - keptAt <= 1;
    }

    /** Blocks of open water from the middle of its body in a direction, at most {@code reach}. */
    public int openWater(Vec3 way, int reach) {
        Vec3 center = center();
        int open = 0;
        while (open < reach && isWaterColumn(center.add(way.scale(open + 1.0)))) {
            open++;
        }
        return open;
    }

    /** Whether there is water at a place or above the ground there. On a shore there is air first. */
    private boolean isWaterColumn(Vec3 place) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(place.x, place.y - 0.5, place.z).mutable();
        for (int i = 0; i <= WATER_ABOVE; i++) {
            if (dinosaur.level().getFluidState(pos).is(FluidTags.WATER)) {
                return true;
            }
            if (dinosaur.level().getBlockState(pos).isAir()) {
                return false;
            }
            pos.move(Direction.UP);
        }
        return false;
    }

    /** Whether it would swim out of the water now although a goal wants it to stay there. */
    private boolean isAtShore() {
        Vec3 way = velocity.multiply(1.0, 0.0, 1.0);
        return isKeptInWater() && dinosaur.isInWater() && way.lengthSqr() > 1.0E-6
            && !isWaterColumn(center().add(way).add(way.normalize().scale(dinosaur.getBbWidth() * 0.5 + SHORE_ROOM)));
    }

    /** Heads for a place, for this tick only, with the middle of its body, and slows down when it is almost there. For goals. */
    public void swimTowards(Vec3 place, float blocksPerSecond) {
        swim(wayFinder.course(wayTo(place), blocksPerSecond, CHOSEN_PITCH), 0.0);
    }

    /** The same without slowing down. */
    public void swimThrough(Vec3 place, float blocksPerSecond) {
        swim(wayFinder.courseThrough(wayTo(place), blocksPerSecond, CHOSEN_PITCH), 0.0);
    }

    /** Straight to a place, at the height of that place if the bottom lets it. For whoever knows that nothing stands in the way. */
    public void swimStraight(Vec3 place, float blocksPerSecond) {
        double height = heightOver(place);
        Vec3 way = new Vec3(place.x, Math.max(place.y, height), place.z).subtract(center());
        float yaw = FreeSteering.yawOf(way);
        boolean turning = Mth.degreesDifferenceAbs(dinosaur.getYRot(), yaw) > SHARP_TURN;
        swim(new Course(yaw, Mth.clamp(FreeSteering.pitchOf(way), -CHOSEN_PITCH, CHOSEN_PITCH), turning ? 0.0F : blocksPerSecond, turning), Math.max(height - center().y, 0.0));
    }

    /** The same at its own depth, or higher when the bottom rises on the way. */
    public void swimOver(Vec3 place, float blocksPerSecond) {
        double height = heightOver(place);
        double middle = center().y;
        // Pushed against a slope it has no speed to climb with.
        swim(wayFinder.courseThrough(wayTo(new Vec3(place.x, Math.max(middle, height), place.z)), blocksPerSecond, CHOSEN_PITCH), Math.max(height - middle, 0.0));
    }

    /** How high the middle of its body has to be to get over the bottom on its way to a place, up to the shore. Never higher than it swims at the surface. */
    public double heightOver(Vec3 place) {
        Vec3 center = center();
        Vec3 way = new Vec3(place.x - center.x, 0.0, place.z - center.z);
        double length = way.length();
        double bottom = Double.NEGATIVE_INFINITY;
        double surface = Double.POSITIVE_INFINITY;
        for (double step = SOUNDING; step <= Math.min(length, SHALLOWS_AHEAD); step += SOUNDING) {
            int x = Mth.floor(center.x + way.x * step / length);
            int z = Mth.floor(center.z + way.z * step / length);
            int top = dinosaur.level().getHeight(Heightmap.Types.WORLD_SURFACE, x, z);
            if (!isWater(x, top - 0.5, z)) {
                break;
            }
            bottom = Math.max(bottom, dinosaur.level().getHeight(Heightmap.Types.OCEAN_FLOOR, x, z));
            surface = Math.min(surface, top);
        }
        double middle = center.y - dinosaur.getY();
        return Math.min(bottom + middle - belly() + SPARE, surface - dinosaur.swimDepth() + middle);
    }

    /** How low the middle of its body can be at a place, above the bottom there. */
    public double heightAt(Vec3 place) {
        return dinosaur.level().getHeight(Heightmap.Types.OCEAN_FLOOR, Mth.floor(place.x), Mth.floor(place.z)) + center().y - dinosaur.getY() - belly() + SPARE;
    }

    private Vec3 wayTo(Vec3 place) {
        if (dive.aquatic()) {
            // The rest of its body has to fit over the bottom there as well.
            double room = dive.middle() * dinosaur.getScale() + LEDGE_SPEED;
            place = place.add(0.0, room - roomBelow(place, room), 0.0);
        }
        return place.subtract(center());
    }

    /** Comes up on its way to a place, if no goal has other plans for this tick. */
    public void comeUp(Vec3 place, boolean hurrying) {
        if (course == null) {
            float speed = hurrying ? motion.sprintSpeed() : motion.speed();
            course = wayFinder.course(place.subtract(center()).multiply(1.0, 0.0, 1.0), speed, 0.0F).withPitch(RISING_PITCH);
        }
    }

    /** Blocks its swimming line is under water, negative above it. Only knows the water around its body, so it never gets bigger than what is above that line. */
    public double depth() {
        return dinosaur.waterDepth() - dinosaur.swimDepth();
    }

    /** From 0 at the surface to 1 as soon as it is really under. For the animation. */
    float submersion() {
        return dinosaur.isDiving() ? Mth.clamp((float) (depth() - AT_SURFACE), 0.0F, 1.0F) : 0.0F;
    }

    /** Whether the water covers its whole standing body, which is as far up as it knows. */
    private boolean isDeep() {
        return dinosaur.waterDepth() >= dinosaur.getBbHeight() - 0.05;
    }

    /** Whether it is in a real body of water, and not only touched by a waterfall. */
    boolean isInOpenWater() {
        AABB box = dinosaur.getBoundingBox();
        double height = dinosaur.getY() + dinosaur.swimDepth() - 1.0;
        int wet = 0;
        for (int corner = 0; corner < 4; corner++) {
            wet += isWater(corner % 2 == 0 ? box.minX : box.maxX, height, corner < 2 ? box.minZ : box.maxZ) ? 1 : 0;
        }
        return wet >= 3 && isWater(dinosaur.getX(), height, dinosaur.getZ());
    }

    private boolean isWater(double x, double y, double z) {
        return dinosaur.level().getFluidState(BlockPos.containing(x, y, z)).is(FluidTags.WATER);
    }

    private boolean canGoUnder() {
        return dive != null && !dinosaur.isDiving() && dinosaur.isAlive() && !dinosaur.isKnockedOut() && !dinosaur.isRooted() && (dinosaur.crawls() ? dinosaur.isInWater() : dinosaur.isAfloat()
            && dinosaur.level().noBlockCollision(dinosaur, dinosaur.getBoundingBox().move(0.0, -ROOM_BELOW, 0.0)));
    }

    /** Whether its rider or a goal wants it under water. */
    private boolean isLedDown() {
        Player rider = dinosaur.riding().rider();
        if (rider == null) {
            return dinosaur.tickCount - ledAt <= 1;
        }
        return sinking || (dinosaur.isDiving() ? rider.getXRot() > STAY_DOWN : rider.zza > 0.0F && rider.getXRot() >= GO_DOWN);
    }

    /** Lets its rider steer: forward goes where the rider looks, and the keys for up and down work at any time. */
    void steer(Player rider) {
        begin();
        if (dinosaur.isRooted()) {
            // It drifts to where its rider looks.
            go(new Course(rider.getYRot(), steering.pitch(), 0.0F, true), 0.0F);
            return;
        }
        float up = (((LivingEntityAccessor) rider).dinomod$isJumping() ? LIFT : 0.0F) - (sinking ? LIFT : 0.0F);
        go(steering.ride(rider), up);
    }

    /** Without a rider it goes where a goal sends it, waits where it was told to stay, or comes up. */
    private void steerAlone() {
        begin();
        // In a lunge it goes on the way it was going.
        Course wanted = course == null ? new Course(dinosaur.getYRot(), dinosaur.isRooted() ? steering.pitch() : 0.0F, 0.0F, true) : course;
        if (dinosaur.tickCount < awayUntil) {
            // Away from the wall, on the spot while it still faces it.
            float yaw = FreeSteering.yawOf(away);
            boolean facing = Mth.degreesDifferenceAbs(dinosaur.getYRot(), yaw) > 90.0F;
            wanted = new Course(yaw, 0.0F, facing ? 0.0F : motion.speed() * TANK_PACE, facing);
        } else if (dinosaur.residing().tank() != null && dinosaur.bodyRadius() >= LONG) {
            wanted = wanted.withSpeed(Math.min(wanted.speed(), motion.speed() * TANK_PACE));
        }
        go(wanted, course == null && !dinosaur.isOrderedToSit() && !dive.aquatic() ? LIFT : rise);
        course = null;
        rise = 0.0F;
    }

    /**
     * Keeps nose and tail of a long one inside its tank, also when it turns, follows or looks at somebody. In other water, one that hangs with
     * them in a wall gets away from it. Runs on the server, after its parts have moved.
     */
    void keepOffWalls() {
        if (dive == null || !dinosaur.isDiving() || dinosaur.riding().rider() != null || dinosaur.bodyRadius() < LONG) {
            return;
        }
        if (dinosaur.tickCount % STUCK_TICKS == 0) {
            stuck = dinosaur.position().distanceToSqr(mark) < STUCK_WAY * STUCK_WAY;
            mark = dinosaur.position();
        }
        Tank tank = dinosaur.residing().tank();
        Vec3 push;
        if (tank != null) {
            AABB all = null;
            for (DinosaurPart part : dinosaur.parts()) {
                all = all == null ? part.getBoundingBox() : all.minmax(part.getBoundingBox());
            }
            push = tank.wayInside(all, MARGIN * dinosaur.bodyRadius());
        } else if (stuck) {
            push = Vec3.ZERO;
            for (DinosaurPart part : dinosaur.parts()) {
                if (!dinosaur.level().noBlockCollision(dinosaur, part.getBoundingBox().deflate(REACHING))) {
                    push = push.add(dinosaur.position().subtract(part.position()).multiply(1.0, 0.0, 1.0));
                }
            }
        } else {
            return;
        }
        double length = push.length();
        if (length < REACHING) {
            return;
        }
        dinosaur.move(MoverType.SELF, push.scale(Math.min(length, PUSH) / length));
        // In a tank always to the middle: one side after the other would turn it to and fro in a corner.
        away = tank != null ? tank.middle().subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0) : push;
        awayUntil = dinosaur.tickCount + TURNING_AWAY;
    }

    /** Picks up whatever speed it has when this side starts to steer it. */
    private void begin() {
        if (!steered) {
            steered = true;
            lift = 0.0F;
            steering.start(dinosaur.moved());
        }
    }

    private void go(Course course, float up) {
        if (dive.aquatic() && leap()) {
            return;
        }
        float pitch = Mth.clamp(course.pitch(), -MAX_PITCH, MAX_PITCH);
        velocity = steering.follow(course.withPitch(course.speed() < 0.0F ? 0.0F : levelOut(pitch)));
        double depth = depth();
        if (up == 0.0F && !isLedDown() && (!dive.aquatic() || dinosaur.riding().rider() != null) && !isDeep() && depth > 0.0 && depth < NEAR_SURFACE) {
            up = (float) Math.min(depth * BUOYANCY, LIFT);
        }
        lift = Mth.approach(lift, up, LIFT_GAIN);
        if (!dive.aquatic() && isAtShore()) {
            steering.slow(0.0F);
            velocity = new Vec3(0.0, velocity.y, 0.0);
        }
        velocity = new Vec3(velocity.x, keepAfloat(velocity.y + lift, depth), velocity.z);
    }

    /** Blocks per second along its way, negative when backing up. */
    public float speed() {
        return steering.speed();
    }

    /** Jumps out of the water and back in, if there is nothing but air above it. For small ones, who are never fast enough for a real leap. */
    public void skip() {
        double water = roomAbove(center(), DEEPEST_SKIP + 1.0);
        // In a tank it would jump over the wall.
        if (dinosaur.isDiving() && !dinosaur.residing().isInTank() && water <= DEEPEST_SKIP && dinosaur.level().getBlockState(BlockPos.containing(center().add(0.0, water + 0.5, 0.0))).isAir()) {
            leaping = true;
            velocity = dinosaur.forward().scale(SKIP_SPEED).add(0.0, Math.sqrt(2.0 * LEAP_GRAVITY * (water + SKIP_HEIGHT)), 0.0);
        }
    }

    /** Whether it flies through the air right now, because it leaped out of the water. */
    public boolean isLeaping() {
        return leaping;
    }

    /** Its next leap takes the middle of its body about this far above the water, in blocks, unless somebody rides it. For goals. */
    public void limitLeap(double height) {
        leapHeight = height;
    }

    /** How fast it shoots out of the water when it comes up like this, in blocks per tick. */
    private double leapSpeed(double rise) {
        double fastest = speedFor(dive.leap()) * Math.min(rise / (FULL_LEAP * motion.sprintSpeed()), 1.0);
        return leapHeight == 0.0 || dinosaur.riding().rider() != null ? fastest : Math.min(fastest, speedFor(leapHeight));
    }

    private double speedFor(double height) {
        double depth = dinosaur.swimDepth() - dive.middle() * dinosaur.getScale() + leapDepth();
        return Math.sqrt(2.0 * LEAP_GRAVITY * (height + depth));
    }

    private double leapDepth() {
        return Math.min(LEAP_DEPTH, dinosaur.swimDepth() * SMALL_LEAP_DEPTH);
    }

    /** Shoots out of the water when it comes up fast enough, and flies until it falls back in. */
    private boolean leap() {
        double depth = depth();
        if (!leaping) {
            leaping = isHurrying(velocity) && velocity.y > LEAP_FROM && depth < leapDepth() && !isDeep() && dinosaur.isInWater() && dinosaur.isAlive() && !dinosaur.residing().isInTank();
            if (!leaping) {
                return false;
            }
            velocity = velocity.with(Direction.Axis.Y, leapSpeed(velocity.y));
        } else if (dinosaur.onGround() || dinosaur.verticalCollision || velocity.y < 0.0 && dinosaur.isInWater() && depth > 0.0) {
            leaping = false;
            leapHeight = 0.0;
            lift = 0.0F;
            steering.start(velocity);
            return false;
        }
        velocity = velocity.subtract(0.0, LEAP_GRAVITY, 0.0);
        return true;
    }

    /** Keeps its long body from pointing into the bottom, or out of the water. */
    private float levelOut(float pitch) {
        if (pitch == 0.0F || pitch < 0.0F && dive.aquatic() && isHurrying(velocity)) {
            return pitch;
        }
        double reach = dive.snout() * dinosaur.getScale();
        double trunk = dive.middle() * dinosaur.getScale() - belly();
        Vec3 center = center();
        double room = pitch > 0.0F
            ? Math.min(roomBelow(center, reach + trunk), roomBelow(center.add(dinosaur.forward().scale(reach * 0.7)), reach + trunk)) - trunk
            : roomAbove(center, reach) + trunk;
        float steepest = (float) Math.asin(Mth.clamp(room / reach, 0.0, 1.0)) * Mth.RAD_TO_DEG;
        return Mth.clamp(pitch, -steepest, steepest);
    }

    /** Blocks down to the bottom, at most {@code reach}. */
    private double roomBelow(Vec3 from, double reach) {
        HitResult hit = dinosaur.level().clip(new ClipContext(from, from.subtract(0.0, reach, 0.0), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dinosaur));
        return hit.getType() == HitResult.Type.MISS ? reach : from.y - hit.getLocation().y;
    }

    /** Blocks of water above a place, at most {@code reach}. */
    private double roomAbove(Vec3 from, double reach) {
        BlockPos.MutableBlockPos pos = BlockPos.containing(from).mutable();
        while (pos.getY() - from.y < reach && dinosaur.level().getFluidState(pos).is(FluidTags.WATER)) {
            pos.move(Direction.UP);
        }
        return Math.min(pos.getY() - from.y, reach);
    }

    /** What the surface, the bottom and a ceiling leave of its way up or down, in blocks per tick. */
    private double keepAfloat(double rise, double depth) {
        if (isDeep()) {
            return keepSailClear(rise);
        }
        double buried = buried();
        if (!dive.aquatic() && buried > Math.max(depth, 0.0) * TUCK) {
            steering.slow(WADING);
            return Math.max(rise, Math.min(buried, STAND_UP_SPEED));
        }
        if (!dinosaur.isInWater()) {
            // It swam out of the side of the water.
            return Math.min(dinosaur.moved().y, 0.0) - GRAVITY;
        }
        return keepSailClear(Math.min(rise, depth > 0.0 ? depth : Math.max(depth * BUOYANCY, -LIFT)));
    }

    /** How far the ground reaches above where its feet would be if it stood. */
    private double buried() {
        AABB box = dinosaur.getBoundingBox();
        double highest = dinosaur.getY();
        for (VoxelShape shape : dinosaur.level().getBlockCollisions(dinosaur, box.setMinY(dinosaur.getY()).setMaxY(box.minY))) {
            highest = Math.max(highest, shape.max(Direction.Axis.Y));
        }
        return Math.min(highest, box.minY) - dinosaur.getY();
    }

    /** Its back or sail reaches out of the box it moves with, and stays under the ice all the same. */
    private double keepSailClear(double rise) {
        AABB box = dinosaur.getBoundingBox();
        AABB sail = box.setMinY(box.maxY).setMaxY(dinosaur.getY() + dive.top() * dinosaur.getScale());
        if (!dinosaur.level().noBlockCollision(dinosaur, sail)) {
            return Math.min(rise, -LIFT / 2.0F);
        }
        return rise > 0.0 && !dinosaur.level().noBlockCollision(dinosaur, sail.move(0.0, rise, 0.0)) ? 0.0 : rise;
    }

    /** Moves it under water, on the side that is in charge of that. */
    void travel() {
        if (dinosaur.riding().rider() == null) {
            steerAlone();
        }
        Vec3 from = dinosaur.position();
        dinosaur.setDeltaMovement(velocity);
        if (!leaping && dinosaur.swimsFreely(velocity)) {
            return;
        }
        if (thrust != Vec3.ZERO) {
            dinosaur.move(MoverType.SELF, thrust);
            thrust = Vec3.ZERO;
        }
        dinosaur.move(MoverType.SELF, dinosaur.lunging().isActive() ? velocity.add(dinosaur.lunging().step()) : dinosaur.isRooted() ? velocity.add(Vec3.directionFromRotation(steering.pitch(), dinosaur.getYRot()).scale(dinosaur.lunge())) : velocity);
        dinosaur.setDeltaMovement(velocity);
        if (leaping) {
            return;
        }
        if (dinosaur.horizontalCollision) {
            double wanted = velocity.horizontalDistance();
            if (isAtLedge()) {
                dinosaur.move(MoverType.SELF, new Vec3(0.0, LEDGE_SPEED, 0.0));
            } else {
                steering.slow(wanted < 1.0E-3 ? 0.0F : (float) Math.min(dinosaur.position().subtract(from).horizontalDistance() / wanted, 1.0));
            }
        }
        if (dinosaur.verticalCollision) {
            steering.level();
        }
    }

    /** Whether it runs into something at the bottom that is low enough to swim over. One that has to stay in the water would get onto a beach that way. */
    private boolean isAtLedge() {
        if ((dive.aquatic() || isKeptInWater()) && depth() < LEDGE_SPEED) {
            return false;
        }
        AABB ahead = dinosaur.getBoundingBox().move(velocity.multiply(1.0, 0.0, 1.0).normalize().scale(0.5));
        return dinosaur.level().noBlockCollision(dinosaur, ahead.setMinY(ahead.minY + LEDGE_HEIGHT));
    }

    /** Runs on both sides, after everything has moved. */
    void tick() {
        if (dive == null) {
            return;
        }
        if (!dinosaur.isDiving() || !dinosaur.isControlledByLocalInstance()) {
            steered = false;
            leaping = false;
        }
        if (dinosaur.level().isClientSide) {
            return;
        }
        if (dinosaur.crawls()) {
            // It only swims while something leads it.
            if (dinosaur.isDiving() && !isLedDown()) {
                dinosaur.setDiving(false);
            }
        } else if (dive.aquatic()) {
            tickAquatic();
        } else if (dinosaur.isDiving()) {
            if (isAtSurface() && canStand()) {
                dinosaur.setDiving(false);
            }
        } else if (dinosaur.riding().rider() != null && isLedDown() && canGoUnder()) {
            dinosaur.setDiving(true);
        }
        updateStrength();
    }

    private void tickAquatic() {
        double water = dinosaur.waterDepth() / dinosaur.getScale();
        if (!dinosaur.isDiving()) {
            if (dinosaur.isAlive() && !dinosaur.isKnockedOut() && (water >= SWIMMING_DEPTH || isDeep())) {
                dinosaur.setDiving(true);
            }
        } else if (dinosaur.onGround() && water < STRANDING_DEPTH && !isDeep()) {
            dinosaur.setDiving(false);
        } else if (dinosaur.moved().y > LEAP_FROM && depth() < -leapDepth()) {
            if (dinosaur.perform(DinosaurAction.BREACH)) {
                dinosaur.splash(LEAP_LOUDNESS);
            }
        }
    }

    private boolean isAtSurface() {
        double depth = depth();
        return !dinosaur.isInWater() || depth < -AT_SURFACE || depth <= AT_SURFACE && !isLedDown();
    }

    /** Whether there is room for its legs. */
    private boolean canStand() {
        return dinosaur.level().noBlockCollision(dinosaur, dinosaur.getBoundingBox().setMinY(dinosaur.getY()));
    }

    /** Whatever kept it under is gone. It has to come up until there is room for its whole body. */
    void stop() {
        if (dinosaur.isDiving()) {
            double top = dinosaur.getY() + belly();
            dinosaur.setDiving(false);
            while (dinosaur.getY() < top && !dinosaur.level().noBlockCollision(dinosaur, dinosaur.getBoundingBox())) {
                dinosaur.setPos(dinosaur.getX(), Math.min(dinosaur.getY() + 0.5, top), dinosaur.getZ());
            }
        }
    }

    /** Whether it swims faster than normal. */
    boolean isHurrying(Vec3 moved) {
        return moved.length() * TICKS_PER_SECOND > motion.speed() * SPRINT_PACE;
    }

    private void updateStrength() {
        AttributeInstance damage = dinosaur.getAttribute(Attributes.ATTACK_DAMAGE);
        if (damage != null && damage.hasModifier(STRENGTH) != dinosaur.isInDeepWater()) {
            if (dinosaur.isInDeepWater()) {
                damage.addTransientModifier(new AttributeModifier(STRENGTH, dive.biteStrength() - 1.0, AttributeModifier.Operation.ADD_MULTIPLIED_BASE));
            } else {
                damage.removeModifier(STRENGTH);
            }
        }
    }

    /** Whoever sits on its back can hold their breath longer. Never saved, and gone in the moment they get off. */
    void setCarrying(Entity passenger, boolean carrying) {
        sinking = false;
        AttributeInstance air = dive != null && passenger instanceof LivingEntity rider ? rider.getAttribute(Attributes.OXYGEN_BONUS) : null;
        if (air == null || dinosaur.level().isClientSide) {
            return;
        }
        if (carrying) {
            air.addOrUpdateTransientModifier(AIR);
        } else {
            air.removeModifier(AIR);
        }
    }

    void save(CompoundTag tag) {
        if (dive != null) {
            tag.putBoolean(DIVING_TAG, dinosaur.isDiving());
        }
    }

    void load(CompoundTag tag) {
        if (dive != null) {
            dinosaur.setDiving(tag.getBoolean(DIVING_TAG));
        }
    }
}
