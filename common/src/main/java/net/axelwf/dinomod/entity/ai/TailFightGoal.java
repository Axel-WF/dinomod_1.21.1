package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/**
 * Fights with its tail, so it does not matter to it whether a target is in front or behind. It turns whichever end is closer,
 * and hits with a spin or a whip. After a spin the target is behind it, and the next hit is a whip.
 */
public final class TailFightGoal extends HuntGoal {
    /** How exactly one end has to point at the target, in degrees. The tail sweeps far to both sides. */
    private static final float MAX_ANGLE = 25.0F;
    private static final float STEP_SPEED = 0.6F;
    /** Ticks from one swing to the next. The club is heavy, and whoever dodged it gets a chance. */
    private static final int SWING_INTERVAL = 60;
    private static final double LOOK_DISTANCE = 16.0;

    private final Reach reach;
    private int nextSwing;
    /** Whether its last swing hit nothing. */
    private boolean missed;

    /** @param reach where a target has to be for the tail to hit it */
    public TailFightGoal(DinosaurEntity dinosaur, double speed, Reach reach, float maxHeight) {
        super(dinosaur, speed, reach, reach, maxHeight, maxHeight);
        this.reach = reach;
    }

    @Override
    public void start() {
        super.start();
        missed = false;
    }

    @Override
    public void tick() {
        super.tick();
        LivingEntity target = dinosaur.getTarget();
        if (target != null && dinosaur.action().isWhip()) {
            missed = !dinosaur.hasBitten(target);
        }
    }

    @Override
    protected void attack(LivingEntity target, Vec3 point) {
        if (distance(point) > reach.max()) {
            charge(target, point);
            return;
        }
        if (canBite() && dinosaur.tickCount >= nextSwing && dinosaur.striking().start(target)) {
            // Whoever stands beside it does not have to wait until it has turned.
            nextSwing = dinosaur.tickCount + SWING_INTERVAL;
            navigation().stop();
            return;
        }
        navigation().stop();
        // The closest point of something huge can be the tip of its tail, which is somewhere else a moment later.
        Vec3 middle = target.position();
        Vec3 gap = middle.subtract(dinosaur.position());
        boolean behind = gap.dot(dinosaur.forward()) < 0.0;
        if (behind) {
            // The body follows the head, so looking back at the target would turn the tail away from it.
            Vec3 ahead = dinosaur.getEyePosition().subtract(gap.multiply(1.0, 0.0, 1.0).normalize().scale(LOOK_DISTANCE));
            dinosaur.getLookControl().setLookAt(ahead.x, ahead.y, ahead.z, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        }
        float angle = dinosaur.turnTowards(behind ? dinosaur.position().subtract(gap) : middle);
        if (isTooHigh(target)) {
            roar();
        } else if (distance(middle) < reach.min()) {
            dinosaur.getMoveControl().strafe(behind ? STEP_SPEED : -STEP_SPEED, 0.0F);
        } else if (missed && distance(middle) > reach.max() && dinosaur.tickCount < nextSwing) {
            // It only reached for the tail of another giant, so it moves closer until the next swing.
            dinosaur.getMoveControl().strafe(behind ? -STEP_SPEED : STEP_SPEED, 0.0F);
        } else if (angle <= MAX_ANGLE && canBite() && dinosaur.tickCount >= nextSwing && dinosaur.perform(behind ? DinosaurAction.TAIL_WHIP : DinosaurAction.SPIN)) {
            nextSwing = dinosaur.tickCount + SWING_INTERVAL;
        }
    }
}
