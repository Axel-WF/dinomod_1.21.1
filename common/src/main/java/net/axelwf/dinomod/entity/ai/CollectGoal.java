package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;

/** In a herd: picks up what lies around its owner, and keeps it in its own inventory. See {@link Collecting}. */
public final class CollectGoal extends Goal {
    private static final double SPEED = 1.7;
    private static final int LOOK_INTERVAL = 20;
    private static final int GIVE_UP_TICKS = 200;
    /** Around its owner, in blocks. Beyond the other one it leaves everything and follows. */
    private static final double DISTANCE = 10.0;
    private static final double TOO_FAR = 18.0;

    private final DinosaurEntity dinosaur;
    private final Collecting collecting;
    private int nextLook;
    private int giveUpAt;

    public CollectGoal(DinosaurEntity dinosaur, double reach) {
        this.dinosaur = dinosaur;
        this.collecting = new Collecting(dinosaur, reach, SPEED, stack -> dinosaur.inventory().canAddItem(stack), stack -> dinosaur.inventory().addItem(stack));
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook || !isFree() || dinosaur.isActing() || !dinosaur.onGround()) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        return collecting.find(dinosaur.getOwner().position(), DISTANCE);
    }

    /** Only next to its owner, and while there is nothing more important. */
    private boolean isFree() {
        LivingEntity owner = dinosaur.herding().isMember() && dinosaur.followsOwner() ? dinosaur.getOwner() : null;
        return owner != null && dinosaur.getTarget() == null && dinosaur.threat() == null && dinosaur.closerThan(owner, TOO_FAR);
    }

    @Override
    public boolean canContinueToUse() {
        return isFree() && collecting.isActive() && (dinosaur.isPickingUp() || dinosaur.tickCount < giveUpAt);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void start() {
        giveUpAt = dinosaur.tickCount + GIVE_UP_TICKS;
        collecting.start();
    }

    @Override
    public void tick() {
        if (collecting.isActive()) {
            collecting.tick();
        }
    }

    @Override
    public void stop() {
        if (collecting.stop()) {
            // There may be more.
            nextLook = dinosaur.tickCount;
        }
    }
}
