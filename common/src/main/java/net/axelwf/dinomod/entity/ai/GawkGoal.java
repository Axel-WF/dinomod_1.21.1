package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

/** Has never seen anything that eats it, so it stops in front of a big hunter and stares at it instead of running away. Needs the animation {@code stare}. */
public final class GawkGoal extends Goal {
    private static final double DISTANCE = 16.0;
    /** Once it stares, the hunter has to get this far away until it loses interest. */
    private static final double LOST_DISTANCE = 20.0;
    /** On average, in ticks. */
    private static final int LOOK_INTERVAL = 20;
    /** Even this gets boring, unless the hunter comes for it. */
    private static final int BORED_AFTER = 800;
    private static final int BORED_FOR = 600;
    /** From when it sees the hunter until it has turned to it, and between two stares. */
    private static final int TURNING = 24;
    private static final int LONGEST_REST = 60;

    private final DinosaurEntity dinosaur;
    private @Nullable DinosaurEntity hunter;
    private int startedAt;
    private int nextStare;
    private int nextLook;

    public GawkGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.getRandom().nextInt(reducedTickDelay(LOOK_INTERVAL)) != 0 || !PauseGoal.isCalm(dinosaur)) {
            return false;
        }
        boolean bored = dinosaur.tickCount < nextLook;
        hunter = ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream()
            .filter(other -> other.isScary() && !dinosaur.hasSameOwner(other) && other.distanceToSqr(dinosaur) < DISTANCE * DISTANCE && (!bored || other.getTarget() == dinosaur)
                && dinosaur.getSensing().hasLineOfSight(other))
            .min(Comparator.comparingDouble(dinosaur::distanceToSqr)).orElse(null);
        return hunter != null;
    }

    @Override
    public boolean canContinueToUse() {
        return hunter != null && hunter.isScary() && !hunter.isRemoved() && hunter.distanceToSqr(dinosaur) < LOST_DISTANCE * LOST_DISTANCE && PauseGoal.isCalm(dinosaur)
            && (dinosaur.tickCount - startedAt < BORED_AFTER || hunter.getTarget() == dinosaur);
    }

    @Override
    public void start() {
        dinosaur.stopIdling();
        dinosaur.getNavigation().stop();
        startedAt = dinosaur.tickCount;
        nextStare = dinosaur.tickCount + TURNING;
    }

    @Override
    public void tick() {
        if (hunter == null) {
            return;
        }
        // The body follows the head after a moment.
        dinosaur.getLookControl().setLookAt(hunter, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        if (dinosaur.tickCount >= nextStare && dinosaur.perform(DinosaurAction.STARE)) {
            nextStare = dinosaur.tickCount + dinosaur.actionLength() + dinosaur.getRandom().nextInt(LONGEST_REST);
        }
    }

    @Override
    public void stop() {
        dinosaur.stopIdling();
        nextLook = dinosaur.tickCount + BORED_FOR;
        hunter = null;
    }
}
