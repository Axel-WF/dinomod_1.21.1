package net.axelwf.dinomod.entity;

import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.FluidTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Leaping at prey. What it hits is held down if its species can do that, see {@link Holding}. The leap is flown by whichever side moves
 * the dinosaur, so by the rider's game when there is a rider. Everything else is up to the server.
 */
public final class Pouncing {
    /** The crouch before the leap. The feet leave the ground right after. */
    public static final int WINDUP_TICKS = 8;
    private static final int COOLDOWN = 120;
    /** How long the server waits for the rider's game to leave the ground. */
    private static final int LAUNCH_PATIENCE = 10;
    /** Without anything to aim at, it leaps this far. In blocks at scale 1. */
    private static final double DEFAULT_DISTANCE = 10.0;
    /** Deepest it aims below itself. */
    private static final double MAX_DROP = 6.0;
    /** Lands this much short of its prey, to come down in front of it and not on its far side. In blocks at scale 1. */
    private static final double SHORTFALL = 1.0;
    /** Most degrees between where the body faces and where it leaps. */
    private static final float MAX_ANGLE = 30.0F;
    private static final double EYES_ABOVE_SEAT = 1.0;
    /** A body this high, in blocks, whooshes as loud and deep as any. */
    private static final double LOUD_HEIGHT = 2.1;

    private final DinosaurEntity dinosaur;
    /** Null for species that cannot do this. They have no animation for it either, so they never start. */
    private final @Nullable Pounce pounce;
    private @Nullable Vec3 preyPosition;
    private Vec3 preyVelocity = Vec3.ZERO;
    private boolean airborne;
    private double launchHeight;
    private int readyAt;

    Pouncing(DinosaurEntity dinosaur, @Nullable Pounce pounce) {
        this.dinosaur = dinosaur;
        this.pounce = pounce;
    }

    /** Whether its species ever leaps. */
    boolean canLeap() {
        return pounce != null;
    }

    /** Leaps, unless it did so a moment ago or stands somewhere it cannot leap from. */
    public boolean start() {
        if (!isReady() || !dinosaur.perform(DinosaurAction.POUNCE)) {
            return false;
        }
        readyAt = dinosaur.tickCount + COOLDOWN;
        return true;
    }

    private boolean isReady() {
        return pounce != null && dinosaur.growth().hasReached(DinosaurAction.POUNCE.from()) && dinosaur.tickCount >= readyAt && dinosaur.onGround() && !dinosaur.isInDeepWater();
    }

    /** Tells it where its prey is and how fast that moves, in blocks per tick. The leap goes to where the prey will be. Only counts while it crouches. */
    public void aim(Vec3 position, Vec3 velocity) {
        preyPosition = position;
        preyVelocity = velocity;
    }

    /** Whether it could leap at its prey right now: close enough, roughly in front of it, not in deep water, and with nothing in between. */
    public boolean canReach(LivingEntity prey, Vec3 velocity) {
        if (!isReady()) {
            return false;
        }
        Vec3 way = wayToPrey(prey.position().add(velocity.scale(WINDUP_TICKS)), velocity);
        double distance = way.horizontalDistance() / dinosaur.getScale();
        return distance >= pounce.minDistance() - SHORTFALL && distance <= pounce.maxDistance()
            && way.y <= pounce.maxRise() * dinosaur.getScale() && way.y >= -MAX_DROP
            && Mth.degreesDifferenceAbs(dinosaur.yBodyRot, yaw(way)) <= MAX_ANGLE
            && prey.getFluidHeight(FluidTags.WATER) <= dinosaur.paddleDepth()
            && dinosaur.cover().isExposed(prey)
            && Leap.arcs(way, dinosaur.getGravity()).stream().anyMatch(this::isClear);
    }

    /** Whether it has not leapt for a while, and this prey would go down. */
    public boolean isPromising(LivingEntity prey) {
        return isReady() && dinosaur.holding().canHold(prey);
    }

    /** Runs on the server, after everything has moved. */
    void tick() {
        if (dinosaur.action() == DinosaurAction.POUNCE) {
            tickLeap();
            return;
        }
        preyPosition = null;
    }

    /** The smaller the body, the quieter, higher and shorter. */
    private void whoosh() {
        double size = Math.min(dinosaur.getBbHeight() / LOUD_HEIGHT, 1.0);
        dinosaur.playSound(SoundEvents.PHANTOM_SWOOP, (float) (1.5 * Math.pow(size, 1.5)), (float) Math.min(0.8 * Math.pow(size, -0.7), 2.0));
    }

    private void tickLeap() {
        int tick = dinosaur.actionTicks();
        if (tick <= WINDUP_TICKS) {
            airborne = false;
            launchHeight = dinosaur.getY();
        }
        // Its own leap never hurts it, but leaping off a cliff does.
        if (dinosaur.getY() >= launchHeight - MAX_DROP) {
            dinosaur.resetFallDistance();
        }
        if (tick <= WINDUP_TICKS) {
            return;
        }
        if (!airborne && !dinosaur.onGround()) {
            airborne = true;
            whoosh();
        }
        if (airborne) {
            strike();
        }
        boolean landed = airborne ? dinosaur.onGround() || dinosaur.isInDeepWater() : tick > WINDUP_TICKS + LAUNCH_PATIENCE;
        if (landed && dinosaur.action() == DinosaurAction.POUNCE) {
            dinosaur.start(DinosaurAction.LAND);
        }
    }

    /** Hits the first thing in the way. What is small enough goes down with it, and it drops down in front of anything else. */
    private void strike() {
        LivingEntity prey = dinosaur.holding().findInFront(pounce.reach());
        if (prey == null) {
            return;
        }
        DamageSource source = dinosaur.damageSources().mobAttack(dinosaur);
        boolean held = dinosaur.holding().take(prey, source, 0);
        dinosaur.start(held ? DinosaurAction.PIN : DinosaurAction.LAND);
        if (!dinosaur.stealing().snatch(prey, source) && prey.hurt(source, pounce.damage() * dinosaur.might().damage()) && !held) {
            // What it holds gets more than that later.
            dinosaur.afterStrike(prey);
        }
    }

    /** Moves the dinosaur during the leap, on the side that is in charge of that. */
    void fly() {
        int tick = dinosaur.actionTicks();
        if (tick == WINDUP_TICKS) {
            launch();
        } else if (tick < WINDUP_TICKS || dinosaur.onGround() || dinosaur.isInDeepWater()) {
            dinosaur.coast();
            return;
        }
        // Without air drag, so it lands where it aimed.
        dinosaur.move(MoverType.SELF, dinosaur.getDeltaMovement());
        dinosaur.setDeltaMovement(dinosaur.getDeltaMovement().subtract(0.0, dinosaur.getGravity(), 0.0));
    }

    private void launch() {
        Player rider = dinosaur.riding().rider();
        Vec3 way = rider != null ? wayToLook(rider) : preyPosition != null ? wayToPrey(preyPosition, preyVelocity) : dinosaur.forward().scale(DEFAULT_DISTANCE * dinosaur.getScale());
        double wanted = Mth.clamp(way.horizontalDistance(), 1.0, pounce.maxDistance() * dinosaur.getScale());
        float yaw = Mth.approachDegrees(dinosaur.yBodyRot, yaw(way), MAX_ANGLE);
        dinosaur.setYRot(yaw);
        dinosaur.yBodyRot = dinosaur.getYRot();
        Vec3 landing = dinosaur.forward().scale(wanted).add(0.0, Mth.clamp(way.y, -MAX_DROP, pounce.maxRise() * dinosaur.getScale()), 0.0);
        List<Leap> arcs = Leap.arcs(landing, dinosaur.getGravity());
        dinosaur.setDeltaMovement(arcs.stream().filter(this::isClear).findFirst().orElse(arcs.getFirst()).velocity());
    }

    /** From here to just in front of where the prey will be when it gets there. */
    private Vec3 wayToPrey(Vec3 position, Vec3 velocity) {
        Vec3 way = position.subtract(dinosaur.position());
        Vec3 there = way.add(velocity.scale(Leap.ticks(way)));
        there = way.add(velocity.scale(Leap.ticks(there)));
        double distance = there.horizontalDistance();
        double share = distance < 1.0E-3 ? 0.0 : Math.max(distance - SHORTFALL * dinosaur.getScale(), 0.0) / distance;
        return there.multiply(share, 1.0, share);
    }

    /** From here to whatever ground its rider looks at. */
    private Vec3 wayToLook(Player rider) {
        double range = pounce.maxDistance() * dinosaur.getScale();
        // From where the rider sits at rest, because the crouch moves the saddle up and down.
        double height = dinosaur.riding().mount().seats().getFirst().y() * dinosaur.getScale() / 16.0 + EYES_ABOVE_SEAT;
        Vec3 eyes = new Vec3(rider.getX(), dinosaur.getY() + height, rider.getZ());
        BlockHitResult hit = dinosaur.level().clip(new ClipContext(eyes, eyes.add(rider.getLookAngle().scale(range * 2.0)),
            ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dinosaur));
        Vec3 way = hit.getLocation().subtract(dinosaur.position());
        // Looking at a wall means getting on top of that block.
        double rise = hit.getType() == HitResult.Type.MISS ? 0.0 : hit.getDirection() == Direction.UP ? way.y : hit.getBlockPos().getY() + 1.0 - dinosaur.getY();
        Vec3 ahead = Vec3.directionFromRotation(0.0F, rider.getYRot());
        return ahead.scale(Mth.clamp(way.horizontalDistance(), pounce.minDistance() * dinosaur.getScale(), range)).add(0.0, rise, 0.0);
    }

    private static float yaw(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
    }

    /** Whether it can fly along this arc without hitting a block. */
    private boolean isClear(Leap leap) {
        AABB body = dinosaur.getBoundingBox().deflate(0.1);
        for (int tick = 2; tick <= leap.ticks(); tick += 2) {
            if (!dinosaur.level().noBlockCollision(dinosaur, body.move(leap.at(tick, dinosaur.getGravity())))) {
                return false;
            }
        }
        return true;
    }

    /** A jump without air drag. */
    private record Leap(Vec3 velocity, int ticks) {
        private static final double MIN_TICKS = 8.0;
        private static final double TICKS_PER_BLOCK = 0.8;
        /** Higher places need a higher arc to clear their edge. */
        private static final double TICKS_PER_RISE = 2.0;
        /** Tried when something is in the way of the normal arc. */
        private static final int EXTRA_TICKS = 6;

        /** The ways to jump by this offset, the flattest first. */
        private static List<Leap> arcs(Vec3 offset, double gravity) {
            int ticks = ticks(offset);
            return List.of(over(offset, ticks, gravity), over(offset, ticks + EXTRA_TICKS, gravity));
        }

        private static int ticks(Vec3 offset) {
            return Mth.ceil(MIN_TICKS + offset.horizontalDistance() * TICKS_PER_BLOCK + Math.max(offset.y, 0.0) * TICKS_PER_RISE);
        }

        private static Leap over(Vec3 offset, int ticks, double gravity) {
            return new Leap(new Vec3(offset.x / ticks, offset.y / ticks + gravity * (ticks - 1) / 2.0, offset.z / ticks), ticks);
        }

        /** How far it has got after this many ticks. */
        private Vec3 at(int tick, double gravity) {
            return velocity.scale(tick).subtract(0.0, gravity * tick * (tick - 1) / 2.0, 0.0);
        }
    }
}
