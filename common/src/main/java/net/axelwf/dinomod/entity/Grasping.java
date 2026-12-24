package net.axelwf.dinomod.entity;

import java.util.Comparator;
import java.util.List;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Taking something into the claws in the air and flying off with it, or lifting it up from the ground and hurling it away. {@link Grasp} says
 * how. Whatever it carries rides along like a passenger, so every side knows about it. With claws a rider carries animals home unharmed, but
 * without one it kills what it caught.
 */
public final class Grasping {
    static final int NOBODY = -1;
    /** Ticks into {@link DinosaurAction#GRAB} in which the claws are open in front of it. */
    private static final int FIRST_TICK = 5;
    private static final int LAST_TICK = 10;
    /** The one at which a trunk closes. */
    public static final int CLOSING_TICK = 8;
    /** Ticks into {@link DinosaurAction#DROP} at which they spring open, and into {@link DinosaurAction#THROW} at which it lets go. */
    private static final int RELEASE_TICK = 3;
    private static final int HURL_TICK = 9;
    private static final int SQUEEZE_INTERVAL = 20;
    /** How far around the claws something may be, and how far below them, in blocks at scale 1. */
    private static final double MARGIN = 1.2;
    private static final double DEPTH = 1.6;
    /** How far around the end of a trunk. */
    private static final double TRUNK_MARGIN = 1.4;
    /** How much of its own height prey hangs below the claws. */
    private static final double HANGING = 0.85;
    private static final double LIFT_STEP = 0.25;
    /** Share of the speed something keeps when it is let go. */
    private static final double MOMENTUM = 0.6;
    /** Ticks between two grabs with a trunk. */
    private static final int COOLDOWN = 60;
    /** When it could not throw what it holds for this long, it just lets go. */
    private static final int PATIENCE = 40;
    /** Steps on the way back to its own body in which it looks for room for what it holds. */
    private static final int ROOM_STEPS = 5;

    private final DinosaurEntity dinosaur;
    /** Null for species that cannot do this. */
    private final @Nullable Grasp grasp;
    /** The feet with the claws, or the piece of the trunk. */
    private final int[] bones;
    private int heldTicks;
    private int readyAt;
    private float pain;

    Grasping(DinosaurEntity dinosaur, @Nullable Grasp grasp) {
        this.dinosaur = dinosaur;
        this.grasp = grasp;
        this.bones = (grasp == null ? List.<String>of() : grasp.trunk() != null ? List.of(grasp.trunk().bone()) : List.of("left_foot", "right_foot"))
            .stream().mapToInt(dinosaur.species().skeleton()::index).toArray();
    }

    /** What it has in its claws or its trunk. */
    public @Nullable LivingEntity prey() {
        for (Entity passenger : dinosaur.getPassengers()) {
            if (holds(passenger)) {
                return (LivingEntity) passenger;
            }
        }
        return null;
    }

    /** Whether this passenger hangs in its claws or its trunk, instead of sitting on its back. */
    public boolean holds(Entity passenger) {
        return grasp != null && passenger instanceof LivingEntity && (!(passenger instanceof Player) || passenger.getId() == dinosaur.carried());
    }

    /** Whether it holds this one upright around the middle. Then his legs dangle, and he cannot just get off. */
    public boolean holdsUpright(Entity passenger) {
        return grasp != null && grasp.trunk() != null && holds(passenger);
    }

    /** What it holds things with. */
    public int bone() {
        return bones[0];
    }

    /** The animation while it holds something. */
    String pose() {
        return grasp != null && grasp.trunk() != null ? "hold" : "carry";
    }

    /** Reaches for whatever is in front of it, or lets go of what it has. */
    void toggle() {
        if (grasp == null) {
            return;
        }
        if (grasp.trunk() != null) {
            if (prey() == null) {
                reachOut();
            } else {
                dinosaur.perform(DinosaurAction.THROW);
            }
        } else if (dinosaur.isAirborne()) {
            dinosaur.perform(prey() == null ? DinosaurAction.GRAB : DinosaurAction.DROP);
        }
    }

    /** Reaches out with its trunk, unless it did so a moment ago. */
    public boolean reachOut() {
        if (!isReady() || !dinosaur.perform(DinosaurAction.GRAB)) {
            return false;
        }
        readyAt = dinosaur.tickCount + COOLDOWN;
        return true;
    }

    /** Whether its trunk is free and it stands on the ground. */
    public boolean isReady() {
        return grasp != null && grasp.trunk() != null && prey() == null && dinosaur.tickCount >= readyAt && dinosaur.haul().isEmpty() && !dinosaur.isAfloat();
    }

    /** Whether it could carry this one, wherever that is now. */
    public boolean canHold(LivingEntity target) {
        return grasp != null && (target instanceof Mob || grasp.trunk() != null && target instanceof Player) && !(target instanceof DinosaurEntity)
            && target.isAlive() && !target.isPassenger() && !target.isVehicle()
            && target.getBbWidth() <= grasp.preyWidth() * dinosaur.getScale() && target.getBbHeight() <= grasp.preyHeight() * dinosaur.getScale();
    }

    /** Where it has to be itself, for its claws to close around this target when it comes from this direction. */
    public Vec3 placeToGrab(LivingEntity target, Vec3 way) {
        Vec3 ahead = way.multiply(1.0, 0.0, 1.0).normalize();
        return target.position().add(0.0, target.getBbHeight() * HANGING + grasp.claws().depth() * dinosaur.getScale(), 0.0).subtract(ahead.scale(grasp.claws().reach() * dinosaur.getScale()));
    }

    /** It was hurt. */
    void hurt(float amount) {
        pain += amount;
    }

    /** Runs on the server, after everything has moved. */
    void tick() {
        if (grasp == null) {
            return;
        }
        LivingEntity prey = prey();
        if (grasp.trunk() != null) {
            tickTrunk(grasp.trunk(), prey);
        } else {
            tickClaws(prey);
        }
    }

    private void tickClaws(@Nullable LivingEntity prey) {
        int tick = dinosaur.actionTicks();
        if (prey == null) {
            if (dinosaur.action() == DinosaurAction.GRAB && tick >= FIRST_TICK && tick <= LAST_TICK) {
                grab();
            }
            return;
        }
        prey.resetFallDistance();
        if (!prey.isAlive() || !dinosaur.isAirborne() || dinosaur.action() == DinosaurAction.DROP && tick >= RELEASE_TICK) {
            release(prey, dinosaur.moved().scale(MOMENTUM));
        } else if (dinosaur.riding().rider() == null && ++heldTicks % SQUEEZE_INTERVAL == 0) {
            prey.hurt(dinosaur.damageSources().mobAttack(dinosaur), grasp.squeeze() * dinosaur.might().damage());
        }
    }

    private void grab() {
        double scale = dinosaur.getScale();
        Vec3 claws = claws();
        AABB area = new AABB(claws, claws).inflate(MARGIN * scale).expandTowards(0.0, -DEPTH * scale, 0.0).expandTowards(dinosaur.moved());
        boolean ridden = dinosaur.riding().rider() != null;
        dinosaur.level().getEntitiesOfClass(LivingEntity.class, area, target -> canHold(target) && (ridden || dinosaur.canBite(target))).stream()
            .min(Comparator.comparingDouble(target -> target == dinosaur.getTarget() ? -1.0 : target.distanceToSqr(claws)))
            .ifPresent(target -> take(target, !ridden));
    }

    private void tickTrunk(Grasp.Trunk trunk, @Nullable LivingEntity prey) {
        int tick = dinosaur.actionTicks();
        if (prey == null) {
            // Not any earlier, because whoever gets off is asked where he hung.
            dinosaur.setCarried(NOBODY);
            if (dinosaur.action() == DinosaurAction.GRAB && tick == CLOSING_TICK) {
                wrap(trunk);
            }
            return;
        }
        prey.resetFallDistance();
        heldTicks++;
        int longest = dinosaur.riding().rider() == null ? trunk.ticks() : trunk.riderTicks();
        if (!prey.isAlive() || !prey.canBeSeenAsEnemy() || pain >= trunk.grip() * dinosaur.growth().strength() || dinosaur.isAfloat() || heldTicks > longest + PATIENCE) {
            release(prey, Vec3.ZERO);
        } else if (dinosaur.action() == DinosaurAction.THROW) {
            if (tick >= HURL_TICK) {
                release(prey, dinosaur.forward().scale(trunk.speed()).add(0.0, trunk.rise(), 0.0));
            }
        } else if (heldTicks >= longest) {
            dinosaur.perform(DinosaurAction.THROW);
        }
    }

    /** Whoever stands where the trunk closes. A shield keeps it off. */
    private void wrap(Grasp.Trunk trunk) {
        double scale = dinosaur.getScale();
        Vec3 end = dinosaur.position().add(dinosaur.forward().scale(trunk.reach() * scale)).add(0.0, trunk.height() * scale, 0.0);
        DamageSource source = dinosaur.damageSources().mobAttack(dinosaur);
        Player rider = dinosaur.riding().rider();
        List<LivingEntity> around = dinosaur.level().getEntitiesOfClass(LivingEntity.class, new AABB(end, end).inflate(TRUNK_MARGIN * scale),
            target -> canHold(target) && !target.isDamageSourceBlocked(source) && !(rider != null && target instanceof Player other && !rider.canHarmPlayer(other)));
        LivingEntity prey = Victims.pick(dinosaur, around, target -> target.distanceToSqr(end));
        if (prey != null) {
            take(prey, true);
        }
    }

    private void take(LivingEntity prey, boolean hurts) {
        // Whoever gets on after this would sit down on its back otherwise.
        dinosaur.setCarried(prey instanceof Player ? prey.getId() : NOBODY);
        if (!prey.startRiding(dinosaur, true)) {
            dinosaur.setCarried(NOBODY);
            return;
        }
        heldTicks = 0;
        pain = 0.0F;
        dinosaur.playBiteSound();
        if (hurts) {
            prey.hurt(dinosaur.damageSources().mobAttack(dinosaur), grasp.squeeze() * dinosaur.might().damage());
        }
    }

    private void release(LivingEntity prey, Vec3 speed) {
        prey.stopRiding();
        prey.setDeltaMovement(speed);
        prey.hasImpulse = true;
        if (prey instanceof Player) {
            // His own game moves him, so it has to hear about this.
            prey.hurtMarked = true;
        }
    }

    /** Between its feet. */
    private Vec3 claws() {
        return dinosaur.joint(bones[0]).lerp(dinosaur.joint(bones[1]), 0.5);
    }

    /** Where something it holds has its feet. */
    Vec3 hangingPlace(Entity prey) {
        return grasp.trunk() != null ? placeInTrunk(grasp.trunk(), prey) : placeInClaws(prey);
    }

    /** Close to the ground it is pulled up instead of being dragged through. */
    private Vec3 placeInClaws(Entity prey) {
        Vec3 place = claws().subtract(0.0, prey.getBbHeight() * HANGING, 0.0);
        AABB box = prey.getDimensions(prey.getPose()).makeBoundingBox(place);
        for (double lift = 0.0; lift < prey.getBbHeight(); lift += LIFT_STEP) {
            if (dinosaur.level().noBlockCollision(prey, box.move(0.0, lift, 0.0))) {
                return place.add(0.0, lift, 0.0);
            }
        }
        return place.add(0.0, prey.getBbHeight(), 0.0);
    }

    /** Never inside of a block: what is in the way pushes it back towards the place where it stands itself, where there is always room. */
    private Vec3 placeInTrunk(Grasp.Trunk trunk, Entity prey) {
        Vec3 place = dinosaur.point(bones[0], trunk.place()).subtract(0.0, prey.getBbHeight() / 2.0, 0.0);
        for (int step = 0; step < ROOM_STEPS; step++) {
            Vec3 closer = place.lerp(dinosaur.position(), (double) step / ROOM_STEPS);
            if (dinosaur.level().noBlockCollision(prey, prey.getDimensions(prey.getPose()).makeBoundingBox(closer))) {
                return closer;
            }
        }
        return dinosaur.position();
    }
}
