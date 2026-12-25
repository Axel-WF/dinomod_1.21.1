package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/**
 * Creeps up on a target through the water with nothing but its eyes out, or below somebody who swims, and throws itself at it as soon as its
 * jaws can get there. It never leaves the deep water for that, and waits when that ends. When it is over, whatever goal attacks openly takes
 * its place, so that one needs a lower priority. Whether it is still hidden is up to {@link net.axelwf.dinomod.entity.Hiding}.
 */
public final class AmbushGoal extends Goal {
    /** After that it has had enough. */
    private static final int PATIENCE = 900;
    private static final int LOOK_INTERVAL = 5;
    /** Blocks per tick far away and close by, and what counts as close in blocks. */
    private static final double FAST = 0.13;
    private static final double SLOW = 0.055;
    private static final double CLOSE = 24.0;
    /** How far ahead it looks whether the water stays deep, in blocks at scale 1, and in which directions. */
    private static final double LOOK_AHEAD = 4.0;
    private static final float[] DETOURS = {0.0F, 30.0F, -30.0F, 60.0F, -60.0F};
    /** Water it wants to have below it to come from below, in blocks, and how far below a swimmer it stays. */
    private static final double ROOM = 4.0;
    private static final double BELOW = 5.0;
    private static final float DIVING_SPEED = 3.5F;

    private final DinosaurEntity dinosaur;
    private final Quarry quarry = new Quarry();
    private Vec3 place = Vec3.ZERO;
    private boolean waiting;
    private int giveUpAt;
    private int nextLook;

    public AmbushGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        LivingEntity target = dinosaur.getTarget();
        return target != null && dinosaur.isWildHunter() && !dinosaur.isAggressive() && !dinosaur.isRooted() && dinosaur.lunging().isReady()
            && (dinosaur.hiding().isStalking() || dinosaur.hiding().isPossible()) && dinosaur.getLastHurtByMob() != target && dinosaur.canAttack(target);
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity target = dinosaur.getTarget();
        return target != null && (dinosaur.lunging().isActive() || dinosaur.hiding().isStalking() && dinosaur.getLastHurtByMob() != target);
    }

    @Override
    public void start() {
        quarry.start(dinosaur.getTarget());
        giveUpAt = dinosaur.tickCount + PATIENCE;
        nextLook = 0;
        dinosaur.getNavigation().stop();
        dinosaur.hiding().start();
    }

    @Override
    public void stop() {
        dinosaur.hiding().end();
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity target = dinosaur.getTarget();
        if (target == null || dinosaur.lunging().isActive()) {
            return;
        }
        quarry.watch(target);
        dinosaur.getLookControl().setLookAt(target, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        if (dinosaur.lunging().canReach(target, quarry.velocity()) && dinosaur.lunging().start(target, quarry.velocity())) {
            return;
        }
        if (dinosaur.tickCount >= giveUpAt) {
            dinosaur.hiding().giveUp();
        } else if (target.isInWater() && dinosaur.diving().isSwimming() && isDeep(dinosaur.position(), ROOM) && isDeep(target.position(), ROOM)) {
            dinosaur.diving().swimTowards(target.position().subtract(0.0, BELOW, 0.0), DIVING_SPEED);
        } else if (!dinosaur.hiding().isWatched()) {
            creep(target);
        } else {
            dinosaur.turnTowards(target.position());
        }
    }

    private void creep(LivingEntity target) {
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            findPlace(target);
        }
        if (waiting) {
            dinosaur.turnTowards(target.position());
            return;
        }
        double speed = dinosaur.closerThan(target, CLOSE) ? SLOW : FAST;
        dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, dinosaur.swimmingPace(speed) / dinosaur.getAttributeValue(Attributes.MOVEMENT_SPEED));
    }

    /** The next bit of the way to its target that is still deep enough. */
    private void findPlace(LivingEntity target) {
        Vec3 way = target.position().subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0);
        double step = LOOK_AHEAD * dinosaur.getScale();
        waiting = way.length() < step;
        for (float detour : DETOURS) {
            place = dinosaur.position().add(way.normalize().yRot(detour * (float) (Math.PI / 180.0)).scale(step));
            if (!waiting && isDeep(place, 0.0)) {
                return;
            }
        }
        waiting = true;
    }

    /** Whether it can swim there. */
    private boolean isDeep(Vec3 place, double more) {
        Haunt.Spot spot = Haunt.spotAt(dinosaur.level(), place.x, place.z);
        return spot != null && spot.depth() >= dinosaur.swimDepth() + more;
    }
}
