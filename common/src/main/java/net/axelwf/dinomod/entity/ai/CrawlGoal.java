package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Walks a short way over the ground of the water now and then, and looks for something to eat there with the animation {@code graze}, if it has that. */
public final class CrawlGoal extends Goal {
    /** On average, in ticks. */
    private static final int REST = 100;
    private static final double NEAREST = 1.5;
    private static final double FURTHER = 5.0;
    private static final int TRIES = 5;
    private static final double ARRIVAL_DISTANCE = 0.5;
    private static final int PATIENCE = 200;
    private static final float DIG_CHANCE = 0.4F;

    private final DinosaurEntity dinosaur;
    private @Nullable Vec3 place;
    private int until;

    public CrawlGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    private boolean isPossible() {
        return dinosaur.isInWater() && !dinosaur.isDiving() && dinosaur.threat() == null && dinosaur.getTarget() == null && !dinosaur.isOrderedToSit();
    }

    @Override
    public boolean canUse() {
        if (dinosaur.getRandom().nextInt(reducedTickDelay(REST)) != 0 || !isPossible() || dinosaur.isActing()) {
            return false;
        }
        place = null;
        for (int i = 0; i < TRIES && place == null; i++) {
            Vec3 there = dinosaur.position().add(Vec3.directionFromRotation(0.0F, dinosaur.getRandom().nextFloat() * 360.0F).scale(NEAREST + FURTHER * dinosaur.getRandom().nextDouble()));
            place = dinosaur.level().isWaterAt(net.minecraft.core.BlockPos.containing(there)) && dinosaur.residing().mayGoTo(there) && ((DinosaurNavigation) dinosaur.getNavigation()).canWalkStraightTo(there) ? there : null;
        }
        return place != null;
    }

    @Override
    public void start() {
        until = dinosaur.tickCount + PATIENCE;
    }

    @Override
    public boolean canContinueToUse() {
        return isPossible() && dinosaur.tickCount < until && place.subtract(dinosaur.position()).horizontalDistance() > ARRIVAL_DISTANCE;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, 1.0);
    }

    @Override
    public void stop() {
        if (isPossible() && dinosaur.getRandom().nextFloat() < DIG_CHANCE) {
            dinosaur.perform(DinosaurAction.GRAZE);
        }
    }
}
