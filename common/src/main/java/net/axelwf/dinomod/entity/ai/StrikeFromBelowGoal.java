package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * For giants of the deep sea: goes down below its target, waits there until it is right under it, and comes straight up with open jaws. Never without a
 * warning: from the moment it is down there it growls, and bubbles rise to its target. Whoever swims away then is not hit. This has to come before the
 * goal for hunting, which goes on from there. The species needs the animation {@code ambush}, in which nothing moves its {@code root}.
 */
public final class StrikeFromBelowGoal extends Goal {
    /** Ticks into {@link DinosaurAction#AMBUSH}: it leaves, its jaws shut, and it stops rising. */
    private static final int LEAVING_TICK = 14;
    private static final int CLOSING_TICK = 38;
    private static final int LAST_TICK = 44;
    /** How long it warns, how long it takes at most to get there, and until it does that again. */
    private static final int WARNING_TICKS = 60;
    private static final int PATIENCE = 260;
    private static final int COOLDOWN = 700;
    private static final int GROWL_INTERVAL = 28;
    private static final int BUBBLE_INTERVAL = 3;
    /** Blocks it rises besides standing up: at least, at most, and how far to the side for each of those ticks. */
    private static final double LEAST_RISE = 1.0;
    private static final double MOST_RISE = 13.0;
    private static final double SIDESTEP = 0.12;
    /** How exactly it has to be under its target before it warns, and how far his boat may drift until it gives up, in blocks. */
    private static final double BELOW = 4.0;
    private static final double LOST = 14.0;
    /** Whoever is this close to its jaws gets bitten, and thrown up. In blocks, and blocks per tick. */
    private static final double BITE = 3.2;
    private static final double THROW = 0.9;
    /** From this distance on it glides to the right spot without turning, by this share of the way and at most so many blocks a tick. */
    private static final double GLIDE = 12.0;
    private static final double GLIDE_SHARE = 0.12;
    private static final double GLIDE_STEP = 0.4;
    /** Room between it and the ground. */
    private static final double OFF_BOTTOM = 0.5;

    private enum Phase {
        SINKING,
        WARNING,
        STRIKING
    }

    private final DinosaurEntity dinosaur;
    private final Vec3 jaws;
    private Phase phase = Phase.SINKING;
    private int since;
    private int nextTry;
    private boolean done;

    /** @param jaws where its jaws are when they shut, from its feet: ahead, up, and to its left. In blocks at scale 1 */
    public StrikeFromBelowGoal(DinosaurEntity dinosaur, Vec3 jaws) {
        this.dinosaur = dinosaur;
        this.jaws = jaws;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = dinosaur.getTarget();
        return target != null && dinosaur.tickCount >= nextTry && !dinosaur.isTame() && dinosaur.isDiving() && !dinosaur.isActing() && dinosaur.species().animations().has(DinosaurAction.AMBUSH.animation())
            && dinosaur.growth().hasReached(DinosaurAction.AMBUSH.from()) && target.getRootVehicle().isInWater() && isDeepEnough(target);
    }

    /** Whether there is enough water below him for all of it. */
    private boolean isDeepEnough(LivingEntity target) {
        BlockPos pos = target.blockPosition();
        double bottom = dinosaur.level().getHeight(Heightmap.Types.OCEAN_FLOOR, pos.getX(), pos.getZ());
        return target.getY() - bottom >= (jaws.y + LEAST_RISE) * dinosaur.getScale() - dinosaur.diving().belly() + OFF_BOTTOM;
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = dinosaur.getTarget();
        if (done || target == null || !target.isAlive() || !dinosaur.isDiving() && phase != Phase.STRIKING) {
            return false;
        }
        return phase == Phase.STRIKING || dinosaur.tickCount - since < PATIENCE && target.getRootVehicle().isInWater() && isDeepEnough(target);
    }

    @Override
    public void start() {
        done = false;
        dinosaur.pack().setLyingInWait(true);
        enter(Phase.SINKING);
    }

    private void enter(Phase next) {
        phase = next;
        since = dinosaur.tickCount;
    }

    @Override
    public void stop() {
        dinosaur.pack().setLyingInWait(false);
        nextTry = dinosaur.tickCount + COOLDOWN;
    }

    @Override
    public boolean isInterruptable() {
        return phase != Phase.STRIKING;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = dinosaur.getTarget();
        if (target == null) {
            return;
        }
        int ticks = dinosaur.tickCount - since;
        switch (phase) {
            case SINKING -> {
                Vec3 place = place(target);
                hold(place, dinosaur.diving().motion().sprintSpeed());
                if (missing(place).horizontalDistance() < BELOW && Math.abs(missing(place).y) < BELOW) {
                    enter(Phase.WARNING);
                }
            }
            case WARNING -> {
                Vec3 place = place(target);
                hold(place, dinosaur.diving().motion().speed());
                warn(target, ticks);
                if (missing(place).horizontalDistance() > LOST) {
                    enter(Phase.SINKING);
                } else if (ticks >= WARNING_TICKS && dinosaur.perform(DinosaurAction.AMBUSH)) {
                    enter(Phase.STRIKING);
                }
            }
            case STRIKING -> strike(target);
        }
    }

    private Vec3 center(LivingEntity target) {
        return target.getBoundingBox().getCenter();
    }

    /** From its feet to its jaws when they shut, the way it faces now. */
    private Vec3 reach() {
        Vec3 ahead = dinosaur.forward();
        return new Vec3(ahead.z, 0.0, -ahead.x).scale(jaws.z).add(ahead.scale(jaws.x)).add(0.0, jaws.y, 0.0).scale(dinosaur.getScale());
    }

    /** Where its feet should be while it waits: as deep as it can still make up for. */
    private Vec3 place(LivingEntity target) {
        Vec3 wanted = center(target).subtract(reach());
        double bottom = dinosaur.level().getHeight(Heightmap.Types.OCEAN_FLOOR, Mth.floor(wanted.x), Mth.floor(wanted.z)) + OFF_BOTTOM - dinosaur.diving().belly();
        return new Vec3(wanted.x, Math.min(Math.max(wanted.y - MOST_RISE, bottom), wanted.y), wanted.z);
    }

    private Vec3 missing(Vec3 place) {
        return place.subtract(dinosaur.position());
    }

    private void hold(Vec3 place, float speed) {
        Vec3 way = missing(place);
        double distance = way.horizontalDistance();
        if (distance > GLIDE) {
            dinosaur.diving().swimTowards(place.add(dinosaur.diving().center().subtract(dinosaur.position())), speed);
        } else {
            // If it turned, its jaws would be somewhere else again, and it would circle around the spot.
            dinosaur.diving().swim(new Course(dinosaur.getYRot(), 0.0F, 0.0F, true), way.y);
            dinosaur.diving().push(way.multiply(1.0, 0.0, 1.0).scale(Math.min(GLIDE_SHARE, GLIDE_STEP / Math.max(distance, GLIDE_STEP))));
        }
    }

    private void warn(LivingEntity target, int ticks) {
        if (ticks % GROWL_INTERVAL == 0) {
            dinosaur.growl();
        }
        if (ticks % BUBBLE_INTERVAL == 0 && dinosaur.level() instanceof ServerLevel level) {
            Vec3 place = target.position();
            level.sendParticles(ParticleTypes.BUBBLE_COLUMN_UP, place.x, place.y - 4.0, place.z, 14, 1.4, 2.0, 1.4, 0.02);
            level.sendParticles(ParticleTypes.BUBBLE, place.x, place.y - 1.5, place.z, 8, 1.2, 0.8, 1.2, 0.05);
        }
    }

    private void strike(LivingEntity target) {
        if (dinosaur.action() != DinosaurAction.AMBUSH) {
            done = true;
            return;
        }
        int tick = dinosaur.actionTicks();
        if (tick < LEAVING_TICK) {
            return;
        }
        if (tick <= CLOSING_TICK) {
            Vec3 way = center(target).subtract(reach()).subtract(dinosaur.position());
            double most = MOST_RISE / (CLOSING_TICK - LEAVING_TICK) * 1.3;
            Vec3 aside = way.multiply(1.0, 0.0, 1.0);
            dinosaur.diving().push(aside.scale(Math.min(SIDESTEP / Math.max(aside.length(), SIDESTEP), 1.0)).add(0.0, Mth.clamp(way.y / (CLOSING_TICK + 1 - tick), 0.0, most), 0.0));
        } else if (tick <= LAST_TICK) {
            dinosaur.diving().push(new Vec3(0.0, SIDESTEP, 0.0));
        }
        if (tick == CLOSING_TICK) {
            bite();
        }
    }

    /** Everybody who is between its jaws or right beside them. */
    private void bite() {
        Vec3 mouth = dinosaur.grasping().mouth();
        AABB area = AABB.ofSize(mouth, BITE * 2.0, BITE * 2.0, BITE * 2.0);
        dinosaur.playBiteSound();
        for (LivingEntity prey : dinosaur.level().getEntitiesOfClass(LivingEntity.class, area, prey -> prey != dinosaur && dinosaur.canBite(prey) && dinosaur.canAttack(prey))) {
            dinosaur.biteOnce(prey);
            Entity thrown = prey.getRootVehicle();
            thrown.setDeltaMovement(thrown.getDeltaMovement().add(0.0, THROW, 0.0));
            thrown.hurtMarked = true;
        }
    }
}
