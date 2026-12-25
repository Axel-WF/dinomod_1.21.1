package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Grasping;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** Attacks like everybody else, but now and then it lifts up whoever is small enough and throws him away. Warns before it starts. */
public final class GrabGoal extends HuntGoal {
    private static final float MAX_ANGLE = 12.0F;

    private final Reach grab;
    private final int interval;
    private final boolean gentle;
    private int nextGrab;
    private boolean held;

    /**
     * @param grab where the middle of its target has to be when it closes
     * @param interval ticks between two grabs: at least, and at most twice as many
     */
    public GrabGoal(DinosaurEntity dinosaur, double speed, Reach lunge, Reach snap, float lowBiteHeight, float maxBiteHeight, Reach grab, int interval) {
        this(dinosaur, speed, lunge, snap, lowBiteHeight, maxBiteHeight, grab, interval, false);
    }

    /** @param gentle whether it does nothing else to whoever it can lift, and is content once it has thrown him away */
    public GrabGoal(DinosaurEntity dinosaur, double speed, Reach lunge, Reach snap, float lowBiteHeight, float maxBiteHeight, Reach grab, int interval, boolean gentle) {
        super(dinosaur, speed, lunge, snap, lowBiteHeight, maxBiteHeight);
        this.grab = grab;
        this.interval = interval;
        this.gentle = gentle;
    }

    @Override
    public void start() {
        super.start();
        held = false;
        if (gentle) {
            return;
        }
        dinosaur.perform(DinosaurAction.WARN);
        nextGrab = Math.max(nextGrab, dinosaur.tickCount + interval / 2);
    }

    @Override
    protected boolean savesItself(LivingEntity target) {
        return wantsToGrab(target);
    }

    @Override
    protected boolean canBite() {
        return !(gentle && dinosaur.getTarget() != null && dinosaur.grasping().canHold(dinosaur.getTarget())) && super.canBite();
    }

    private boolean wantsToGrab(LivingEntity target) {
        return dinosaur.tickCount >= nextGrab && dinosaur.grasping().isReady() && dinosaur.grasping().canHold(target);
    }

    @Override
    protected void attack(LivingEntity target, Vec3 point) {
        if (dinosaur.grasping().prey() != null || dinosaur.action() == DinosaurAction.GRAB) {
            held |= dinosaur.grasping().prey() != null;
            navigation().stop();
            return;
        }
        if (gentle && held) {
            held = false;
            dinosaur.setTarget(null);
            return;
        }
        if (dinosaur.isActing() || !wantsToGrab(target) || isTooHigh(target)) {
            super.attack(target, point);
            return;
        }
        Vec3 place = target.position().add(targetVelocity().scale(Grasping.CLOSING_TICK));
        double distance = distance(place);
        if (distance > grab.max()) {
            charge(target, point);
        } else if (distance < grab.min()) {
            // Whoever does not bite him has to step back until it can reach him, however wide he is.
            corner(target, gentle ? place : point);
        } else {
            navigation().stop();
            if (dinosaur.turnTowards(place) <= MAX_ANGLE && dinosaur.grasping().reachOut()) {
                nextGrab = dinosaur.tickCount + interval + dinosaur.getRandom().nextInt(interval);
            }
        }
    }
}
