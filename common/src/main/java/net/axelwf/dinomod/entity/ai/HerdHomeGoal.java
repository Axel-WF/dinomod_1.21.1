package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Walks to the station of its herd, and stays there. Whoever gets stuck on the way turns up there. */
public final class HerdHomeGoal extends Goal {
    private static final double SPEED = 1.4;
    private static final int PATH_INTERVAL = 20;
    /** Room between the station and its body, in blocks. */
    private static final double ROOM = 3.0;
    /** It goes on this long to find a place of its own once it is there, in ticks. */
    private static final int SETTLE_TICKS = 60;
    private static final double SETTLE_DISTANCE = 6.0;
    /** It is stuck when it does not get this many blocks closer in that many ticks. */
    private static final double PROGRESS = 2.0;
    private static final int STUCK_TICKS = 200;

    private final DinosaurEntity dinosaur;
    private final Company company;
    private int nextPath;
    private int near;
    private double closest;
    private int lastProgress;

    public HerdHomeGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        this.company = new Company(dinosaur);
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        return dinosaur.herding().isHomeBound() && dinosaur.herding().home() != null && !dinosaur.isFree() && dinosaur.getTarget() == null;
    }

    @Override
    public void start() {
        ((DinosaurNavigation) dinosaur.getNavigation()).setMaySwim(true);
        nextPath = 0;
        near = 0;
        closest = Double.POSITIVE_INFINITY;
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
        BlockPos home = dinosaur.herding().home();
        if (home == null) {
            return;
        }
        Vec3 place = Vec3.atBottomCenterOf(home);
        double distance = place.subtract(dinosaur.position()).horizontalDistance() - dinosaur.bodyRadius();
        if (distance < closest - PROGRESS) {
            closest = distance;
            lastProgress = dinosaur.tickCount;
        }
        if (distance < ROOM + SETTLE_DISTANCE && (near++ > SETTLE_TICKS || distance < ROOM && !company.isCrowding())) {
            dinosaur.herding().stay();
        } else if (dinosaur.tickCount - lastProgress > STUCK_TICKS) {
            Vec3 free = company.placeToAppear(place, dinosaur.bodyRadius() + ROOM, 0.0F);
            if (free != null) {
                dinosaur.appearAt(free);
            }
            // Without any room there it waits where it is.
            dinosaur.herding().stay();
        } else if (dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + PATH_INTERVAL;
            dinosaur.getNavigation().moveTo(place.x, place.y, place.z, SPEED);
        }
    }
}
