package net.axelwf.dinomod.entity;

import java.util.Comparator;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Taking something into the claws in the air, and flying off with it. Whatever it carries rides along like a passenger, so every side
 * knows about it. A rider carries animals home unharmed, but without one it kills what it caught.
 */
public final class Grasping {
    /** Ticks into {@link DinosaurAction#GRAB} in which the claws are open in front of it. */
    private static final int FIRST_TICK = 5;
    private static final int LAST_TICK = 10;
    /** Ticks into {@link DinosaurAction#DROP} at which they spring open. */
    private static final int RELEASE_TICK = 3;
    private static final int SQUEEZE_INTERVAL = 20;
    /** How far around the claws something may be, and how far below them, in blocks at scale 1. */
    private static final double MARGIN = 1.2;
    private static final double DEPTH = 1.6;
    /** How much of its own height prey hangs below the claws. */
    private static final double HANGING = 0.85;
    private static final double LIFT_STEP = 0.25;
    /** Share of the speed something keeps when it is let go. */
    private static final double MOMENTUM = 0.6;

    private final DinosaurEntity dinosaur;
    /** Null for species that cannot do this. */
    private final @Nullable Flight.Grasp grasp;
    private int heldTicks;

    Grasping(DinosaurEntity dinosaur, @Nullable Flight flight) {
        this.dinosaur = dinosaur;
        this.grasp = flight == null ? null : flight.grasp();
    }

    /** What it has in its claws. */
    public @Nullable LivingEntity prey() {
        for (Entity passenger : dinosaur.getPassengers()) {
            if (holds(passenger)) {
                return (LivingEntity) passenger;
            }
        }
        return null;
    }

    /** Whether this passenger hangs in its claws, instead of sitting on its back. */
    boolean holds(Entity passenger) {
        return grasp != null && passenger instanceof LivingEntity && !(passenger instanceof Player);
    }

    /** Reaches for whatever is in front of its feet, or lets go of what it has. */
    void toggle() {
        if (grasp != null && dinosaur.isAirborne()) {
            dinosaur.perform(prey() == null ? DinosaurAction.GRAB : DinosaurAction.DROP);
        }
    }

    /** Whether it could carry this one, wherever that is now. */
    public boolean canHold(LivingEntity target) {
        return grasp != null && target instanceof Mob && !(target instanceof DinosaurEntity) && target.isAlive() && !target.isPassenger() && !target.isVehicle()
            && target.getBbWidth() <= grasp.preyWidth() * dinosaur.getScale() && target.getBbHeight() <= grasp.preyHeight() * dinosaur.getScale();
    }

    /** Where it has to be itself, for its claws to close around this target when it comes from this direction. */
    public Vec3 placeToGrab(LivingEntity target, Vec3 way) {
        Vec3 ahead = way.multiply(1.0, 0.0, 1.0).normalize();
        return target.position().add(0.0, target.getBbHeight() * HANGING + grasp.depth() * dinosaur.getScale(), 0.0).subtract(ahead.scale(grasp.reach() * dinosaur.getScale()));
    }

    /** Runs on the server, after everything has moved. */
    void tick() {
        if (grasp == null) {
            return;
        }
        LivingEntity prey = prey();
        int tick = dinosaur.actionTicks();
        if (prey == null) {
            if (dinosaur.action() == DinosaurAction.GRAB && tick >= FIRST_TICK && tick <= LAST_TICK) {
                grab();
            }
            return;
        }
        prey.resetFallDistance();
        if (!prey.isAlive() || !dinosaur.isAirborne() || dinosaur.action() == DinosaurAction.DROP && tick >= RELEASE_TICK) {
            release(prey);
        } else if (dinosaur.riding().rider() == null && ++heldTicks % SQUEEZE_INTERVAL == 0) {
            prey.hurt(dinosaur.damageSources().mobAttack(dinosaur), grasp.squeeze() * dinosaur.might().damage());
        }
    }

    private void grab() {
        double scale = dinosaur.getScale();
        Vec3 claws = dinosaur.claws();
        AABB area = new AABB(claws, claws).inflate(MARGIN * scale).expandTowards(0.0, -DEPTH * scale, 0.0).expandTowards(dinosaur.moved());
        boolean ridden = dinosaur.riding().rider() != null;
        dinosaur.level().getEntitiesOfClass(LivingEntity.class, area, target -> canHold(target) && (ridden || dinosaur.canBite(target))).stream()
            .min(Comparator.comparingDouble(target -> target == dinosaur.getTarget() ? -1.0 : target.distanceToSqr(claws)))
            .ifPresent(target -> {
                if (target.startRiding(dinosaur, true)) {
                    heldTicks = 0;
                    dinosaur.playBiteSound();
                    if (!ridden) {
                        target.hurt(dinosaur.damageSources().mobAttack(dinosaur), grasp.squeeze() * dinosaur.might().damage());
                    }
                }
            });
    }

    private void release(LivingEntity prey) {
        prey.stopRiding();
        prey.setDeltaMovement(dinosaur.moved().scale(MOMENTUM));
        prey.hasImpulse = true;
    }

    /** Where something in its claws hangs. Close to the ground it is pulled up instead of being dragged through. */
    Vec3 hangingPlace(Entity prey) {
        Vec3 place = dinosaur.claws().subtract(0.0, prey.getBbHeight() * HANGING, 0.0);
        AABB box = prey.getDimensions(prey.getPose()).makeBoundingBox(place);
        for (double lift = 0.0; lift < prey.getBbHeight(); lift += LIFT_STEP) {
            if (dinosaur.level().noBlockCollision(prey, box.move(0.0, lift, 0.0))) {
                return place.add(0.0, lift, 0.0);
            }
        }
        return place.add(0.0, prey.getBbHeight(), 0.0);
    }
}
