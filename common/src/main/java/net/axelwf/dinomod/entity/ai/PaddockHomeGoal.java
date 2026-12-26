package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.zoo.Pen;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Walks back into the pen it lives in. Whoever cannot get in turns up inside, because somebody may have closed the gate. */
public final class PaddockHomeGoal extends Goal {
    private static final double SPEED = 1.2;
    private static final int LOOK_INTERVAL = 20;
    private static final int PATH_INTERVAL = 20;
    /** It goes on this long once it is in, to get away from the gate, in ticks. */
    private static final int SETTLE_TICKS = 60;
    /** It is stuck when it does not get this many blocks closer in that many ticks. */
    private static final double PROGRESS = 2.0;
    private static final int STUCK_TICKS = 200;
    private static final int TRIES = 60;
    /** Ground that it wants around it where it turns up, and how far apart two of them stand, as a share of their size. */
    private static final double ROOM = 0.6;
    private static final int SIDES = 8;

    private final DinosaurEntity dinosaur;
    private @Nullable Vec3 place;
    private int nextLook;
    private int nextPath;
    private int inside;
    private double closest;
    private int lastProgress;

    public PaddockHomeGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (!dinosaur.residing().isResident() || dinosaur.tickCount < nextLook) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        Pen pen = dinosaur.residing().pen();
        return pen != null && !pen.contains(dinosaur.position()) && mayGo();
    }

    private boolean mayGo() {
        return !dinosaur.isOrderedToSit() && !dinosaur.isVehicle() && !dinosaur.isPassenger() && !dinosaur.isLeashed() && !dinosaur.isFree() && dinosaur.getTarget() == null;
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.residing().isResident() && inside < SETTLE_TICKS && mayGo();
    }

    @Override
    public void start() {
        place = null;
        nextPath = 0;
        inside = 0;
        closest = Double.POSITIVE_INFINITY;
        lastProgress = dinosaur.tickCount;
    }

    @Override
    public void stop() {
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        Pen pen = dinosaur.residing().pen();
        if (pen == null) {
            return;
        }
        if (place == null) {
            place = findRoom(pen);
        }
        double distance = place.subtract(dinosaur.position()).horizontalDistance();
        if (distance < closest - PROGRESS) {
            closest = distance;
            lastProgress = dinosaur.tickCount;
        }
        if (pen.contains(dinosaur.position())) {
            inside++;
        } else if (dinosaur.tickCount - lastProgress > STUCK_TICKS) {
            dinosaur.appearAt(place);
            inside = SETTLE_TICKS;
            return;
        }
        if (dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            dinosaur.getNavigation().moveTo(place.x, place.y, place.z, SPEED);
        }
    }

    /** Somewhere in the pen where its body fits, or at least its feet. */
    private Vec3 findRoom(Pen pen) {
        List<DinosaurEntity> others = ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream().filter(other -> other != dinosaur && other.isAlive()).toList();
        Vec3 tight = null;
        for (int i = 0; i < TRIES; i++) {
            Vec3 spot = pen.randomPlace(dinosaur.getRandom());
            if (dinosaur.level().noCollision(dinosaur, dinosaur.getBoundingBox().move(spot.subtract(dinosaur.position())))) {
                if (hasRoom(pen, spot, others)) {
                    return spot;
                }
                tight = spot;
            }
        }
        return tight == null ? pen.randomPlace(dinosaur.getRandom()) : tight;
    }

    private boolean hasRoom(Pen pen, Vec3 spot, List<DinosaurEntity> others) {
        for (int i = 0; i < SIDES; i++) {
            if (!pen.contains(spot.add(Vec3.directionFromRotation(0.0F, i * 360.0F / SIDES).scale(dinosaur.bodyRadius() * ROOM)))) {
                return false;
            }
        }
        return others.stream().noneMatch(other -> other.position().closerThan(spot, (other.bodyRadius() + dinosaur.bodyRadius()) * ROOM));
    }
}
