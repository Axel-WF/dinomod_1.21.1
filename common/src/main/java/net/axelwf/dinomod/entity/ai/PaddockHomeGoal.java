package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.axelwf.dinomod.zoo.Pen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.level.pathfinder.Path;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Walks back into the pen it lives in, however far it is around the fence to an open gate, and waits there while others are in the way.
 * Only whoever has no way in turns up inside.
 */
public final class PaddockHomeGoal extends Goal {
    private static final double SPEED = 1.2;
    private static final int LOOK_INTERVAL = 20;
    /** So long after it has stopped it looks for a way again, in ticks. */
    private static final int PATH_INTERVAL = 20;
    /** So often it has to find no way before it gives up. The first place in the pen may have been a bad one. */
    private static final int LOOKS = 2;
    /** It goes on this long once it is in, to get away from the gate, in ticks. */
    private static final int SETTLE_TICKS = 100;
    /** With a way in it only gives up when it has not moved this many blocks in that many ticks, like when it is too big for the gate. */
    private static final double PROGRESS = 2.0;
    private static final int STUCK_TICKS = 600;
    private static final int TRIES = 60;
    /** Ground that it wants around it where it turns up, and how far apart two of them stand, as a share of their size. */
    private static final double ROOM = 0.6;
    private static final int SIDES = 8;

    private final DinosaurEntity dinosaur;
    private @Nullable Vec3 place;
    private int nextLook;
    private int nextPath;
    private int inside;
    private int noWay;
    private Vec3 lastPlace = Vec3.ZERO;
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
        ((DinosaurNavigation) dinosaur.getNavigation()).setMaySwim(true);
        place = null;
        // Not all of them in the same tick.
        nextPath = dinosaur.tickCount + dinosaur.getRandom().nextInt(PATH_INTERVAL);
        inside = 0;
        noWay = 0;
        lastPlace = dinosaur.position();
        lastProgress = dinosaur.tickCount;
    }

    @Override
    public void stop() {
        dinosaur.getNavigation().stop();
        ((DinosaurNavigation) dinosaur.getNavigation()).setMaySwim(false);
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
        if (pen.contains(dinosaur.position())) {
            inside++;
        } else if (dinosaur.position().distanceTo(lastPlace) > PROGRESS) {
            lastPlace = dinosaur.position();
            lastProgress = dinosaur.tickCount;
        } else if (dinosaur.tickCount - lastProgress > STUCK_TICKS) {
            turnUp(pen);
            return;
        }
        if (dinosaur.tickCount >= nextPath && (place == null || dinosaur.getNavigation().isDone())) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            walkIn(pen);
        }
    }

    private void walkIn(Pen pen) {
        place = findRoom(pen);
        boolean open = !pen.isClosed() || inside > 0 || !pen.entrances(dinosaur.level()).isEmpty();
        Path way = open ? ((DinosaurNavigation) dinosaur.getNavigation()).findLongWay(BlockPos.containing(place)) : null;
        if (way != null) {
            noWay = 0;
            dinosaur.getNavigation().moveTo(way, SPEED);
        } else if (inside == 0 && (!open || ++noWay >= LOOKS)) {
            turnUp(pen);
        }
    }

    private void turnUp(Pen pen) {
        dinosaur.appearAt(findRoom(pen));
        inside = SETTLE_TICKS;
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
