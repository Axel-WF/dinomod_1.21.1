package net.axelwf.dinomod.entity;

import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.joml.Vector3f;

/**
 * Throwing itself at prey with open jaws, along the ground or out of the water. How far and how high is decided while it still coils, and
 * synced, because a rider's own game moves it. What it catches stays in its jaws if it is small enough, see {@link Grasping}, and gets a bite
 * otherwise. The numbers of a species are in {@link Grasp.Jaws}.
 */
public final class Lunging {
    /** Ticks into {@link DinosaurAction#LUNGE} at which the jaws shut. Until then a miss looks the same. */
    public static final int CLOSING_TICK = 11;
    /** Until this one it coils, and turns to its prey. */
    private static final int LEAVING_TICK = 4;
    private static final int COOLDOWN = 140;
    private static final int RIDER_COOLDOWN = 50;
    /** With a rider, his game moves it, and the server hears about that a bit later. That many ticks its jaws wait for prey. */
    private static final int RIDER_LAG = 4;
    /** Most degrees between where its body faces and its prey when it starts. */
    private static final float MAX_ANGLE = 25.0F;
    /** How far from the edges of what the jaws reach prey has to be, in blocks at scale 1. */
    private static final double MARGIN = 0.4;
    private static final double STEP = 0.5;
    /** Without anything in front of it, a rider's one still comes this far out of the water, in blocks. */
    private static final float EMPTY_RISE = 2.0F;
    private static final int SPLASHES = 60;

    private final DinosaurEntity dinosaur;
    private @Nullable LivingEntity target;
    private Vec3 velocity = Vec3.ZERO;
    private int readyAt;

    Lunging(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    private @Nullable Grasp.Jaws jaws() {
        return dinosaur.grasping().jaws();
    }

    public boolean isActive() {
        return dinosaur.action() == DinosaurAction.LUNGE || dinosaur.action() == DinosaurAction.LUNGE_MISS;
    }

    /** Whether it has not done this for a while, has nothing in its mouth, and either ground under its feet or water around it. */
    public boolean isReady() {
        return jaws() != null && dinosaur.tickCount >= readyAt && dinosaur.grasping().prey() == null && !dinosaur.isLyingDown()
            && dinosaur.growth().hasReached(DinosaurAction.LUNGE.from()) && (dinosaur.onGround() || dinosaur.diving().isSwimming());
    }

    /**
     * Whether its jaws would shut around this target if it started now.
     *
     * @param velocity of the target, in blocks per tick
     */
    public boolean canReach(LivingEntity target, Vec3 velocity) {
        if (!isReady() || dinosaur.isActing() && !dinosaur.action().isIdle()) {
            return false;
        }
        Grasp.Jaws jaws = jaws();
        double scale = dinosaur.getScale();
        Vec3 way = wayTo(target, velocity);
        double height = way.y / scale;
        if (Mth.degreesDifferenceAbs(dinosaur.yBodyRot, yaw(way)) > MAX_ANGLE || height < -jaws.area().depth() || height > jaws.rise() + jaws.area().height()) {
            return false;
        }
        Vector3f aim = aimAt(way);
        double gap = way.horizontalDistance() / scale - freeWay(way, aim);
        return gap >= jaws.area().near() + MARGIN && gap <= jaws.area().far() - MARGIN && isClear(target, aim);
    }

    /** From its feet to the middle of where the target will be when the jaws shut. Of a giant that is where its body begins. */
    private Vec3 wayTo(LivingEntity target, Vec3 velocity) {
        Vec3 place = target instanceof DinosaurEntity && !dinosaur.grasping().canHold(target) ? dinosaur.placeToStrike(target) : target.getBoundingBox().getCenter();
        return place.add(velocity.scale(CLOSING_TICK)).subtract(dinosaur.position());
    }

    /** How much further than in the animation it goes, and how many blocks up. */
    private Vector3f aimAt(Vec3 way) {
        Grasp.Jaws jaws = jaws();
        float scale = dinosaur.getScale();
        double ahead = way.horizontalDistance() / scale - jaws.reach();
        double up = way.y - jaws.height() * scale;
        return new Vector3f((float) Mth.clamp(ahead / naturalWay(), 0.0, jaws.stretch()), (float) Mth.clamp(up, 0.0, jaws.rise() * scale), 0.0F);
    }

    /** Blocks at scale 1 that the animation carries it until the jaws shut. */
    private double naturalWay() {
        return dinosaur.species().animations().get(DinosaurAction.LUNGE.animation()).forwardMotion(CLOSING_TICK / 20.0F) / 16.0;
    }

    /** How far it gets on that way before it runs into something, in blocks at scale 1. */
    private double freeWay(Vec3 way, Vector3f aim) {
        double wanted = aim.x * naturalWay() * dinosaur.getScale();
        Vec3 ahead = way.multiply(1.0, 0.0, 1.0).normalize();
        double step = dinosaur.onGround() ? dinosaur.climbHeight() : 0.0;
        AABB body = dinosaur.getBoundingBox().move(0.0, Math.max(aim.y, step), 0.0);
        double free = 0.0;
        while (free < wanted && dinosaur.level().noBlockCollision(dinosaur, body.move(ahead.scale(Math.min(free + STEP, wanted))))) {
            free = Math.min(free + STEP, wanted);
        }
        return free / dinosaur.getScale();
    }

    /** Whether no wall stands between its jaws and the target. */
    private boolean isClear(LivingEntity target, Vector3f aim) {
        Vec3 from = dinosaur.position().add(0.0, jaws().height() * dinosaur.getScale() + aim.y, 0.0);
        return dinosaur.level().clip(new ClipContext(from, target.getBoundingBox().getCenter(), ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, dinosaur)).getType() == HitResult.Type.MISS;
    }

    /** Throws itself at a target. For goals, which ask {@link #canReach} first. */
    public boolean start(LivingEntity target, Vec3 velocity) {
        this.target = target;
        this.velocity = velocity;
        dinosaur.setAim(aimAt(wayTo(target, velocity)));
        return begin(COOLDOWN);
    }

    /** Throws itself to where its rider looks, at whatever is closest there. */
    void startWithRider() {
        if (!isReady()) {
            return;
        }
        Grasp.Jaws jaws = jaws();
        Mount.BiteArea area = jaws.area();
        Mount.BiteArea ahead = new Mount.BiteArea(area.near(), (float) (area.far() + naturalWay() * jaws.stretch()), area.width(), area.height() + jaws.rise(), area.depth());
        target = null;
        Vector3f aim = dinosaur.riding().targetsAhead(ahead).stream().min(Comparator.comparingDouble(dinosaur::distanceToSqr)).map(prey -> aimAt(wayTo(prey, Vec3.ZERO)))
            .orElseGet(() -> new Vector3f(1.0F, dinosaur.diving().isSwimming() ? EMPTY_RISE : 0.0F, 0.0F));
        dinosaur.setAim(aim);
        begin(RIDER_COOLDOWN);
    }

    private boolean begin(int pause) {
        if (!isReady() || !dinosaur.perform(DinosaurAction.LUNGE)) {
            return false;
        }
        dinosaur.hiding().end();
        readyAt = dinosaur.tickCount + pause;
        return true;
    }

    /** Runs on the server, after everything has moved. */
    void tick() {
        if (dinosaur.action() != DinosaurAction.LUNGE) {
            target = null;
            return;
        }
        int tick = dinosaur.actionTicks();
        if (tick < LEAVING_TICK && target != null && target.isAlive()) {
            Vec3 way = wayTo(target, velocity);
            dinosaur.turnTowards(dinosaur.position().add(way));
            dinosaur.setAim(aimAt(way));
        } else if (tick == LEAVING_TICK && dinosaur.isInWater()) {
            splash();
        } else if (tick >= CLOSING_TICK && dinosaur.grasping().prey() == null) {
            close(tick >= CLOSING_TICK + (dinosaur.riding().rider() != null ? RIDER_LAG : 0));
        }
    }

    /**
     * Its jaws shut. Only one gets caught, and a raised shield keeps them off.
     *
     * @param last whether it has missed if there is nobody
     */
    private void close(boolean last) {
        DamageSource source = dinosaur.damageSources().mobAttack(dinosaur);
        Player rider = dinosaur.riding().rider();
        Vec3 mouth = dinosaur.grasping().mouth();
        List<LivingEntity> inside = dinosaur.riding().targetsAhead(jaws().area()).stream().filter(prey -> !(rider != null && prey instanceof Player other && !rider.canHarmPlayer(other))).toList();
        LivingEntity prey = Victims.pick(dinosaur, inside, near -> near.distanceToSqr(mouth));
        if (prey != null && dinosaur.grasping().canHold(prey) && !prey.isDamageSourceBlocked(source) && dinosaur.grasping().take(prey, true)) {
            return;
        }
        if (prey != null) {
            dinosaur.biteOnce(prey);
        } else if (!last) {
            return;
        }
        dinosaur.playBiteSound();
        dinosaur.start(DinosaurAction.LUNGE_MISS);
    }

    private void splash() {
        dinosaur.splash();
        if (dinosaur.level() instanceof ServerLevel level) {
            Vec3 place = dinosaur.position().add(0.0, dinosaur.waterDepth(), 0.0).add(dinosaur.forward().scale(jaws().area().near() * dinosaur.getScale()));
            level.sendParticles(ParticleTypes.SPLASH, place.x, place.y, place.z, SPLASHES * 3, 2.0, 0.3, 2.0, 0.4);
            level.sendParticles(ParticleTypes.CLOUD, place.x, place.y, place.z, SPLASHES / 3, 1.5, 0.2, 1.5, 0.05);
        }
    }

    /** Where it goes in this tick, in blocks. */
    Vec3 step() {
        Vector3f aim = dinosaur.aim();
        return dinosaur.forward().scale(dinosaur.lunge() * aim.x).add(0.0, isRising() ? aim.y / (CLOSING_TICK - LEAVING_TICK) : 0.0, 0.0);
    }

    private boolean isRising() {
        int tick = dinosaur.actionTicks();
        return dinosaur.action() == DinosaurAction.LUNGE && tick >= LEAVING_TICK && tick < CLOSING_TICK && dinosaur.aim().y > 0.0F;
    }

    /** Moves it, on the side that is in charge of that. On its way up nothing pulls it down. */
    void fly() {
        Vec3 step = step();
        boolean rising = isRising();
        dinosaur.setDeltaMovement(rising ? step : step.with(Direction.Axis.Y, dinosaur.getDeltaMovement().y));
        dinosaur.coast();
        if (rising) {
            dinosaur.setDeltaMovement(dinosaur.getDeltaMovement().with(Direction.Axis.Y, 0.0));
        }
    }

    private static float yaw(Vec3 way) {
        return (float) (Mth.atan2(way.z, way.x) * Mth.RAD_TO_DEG) - 90.0F;
    }
}
