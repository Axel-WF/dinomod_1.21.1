package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.Goal;
import org.jetbrains.annotations.Nullable;

/** Keeps a calm wild pack loosely together: everyone trails after the same one, who goes wherever it likes. */
public final class StayTogetherGoal extends Goal {
    /** In blocks. */
    private static final double SIGHT = 24.0;
    /** These two are in blocks at scale 1. */
    private static final double TOO_FAR = 14.0;
    private static final double CLOSE_ENOUGH = 8.0;
    private static final int LOOK_INTERVAL = 40;

    private final DinosaurEntity dinosaur;
    private final double speed;
    private @Nullable DinosaurEntity leader;
    private int nextLook;
    private int nextPath;

    public StayTogetherGoal(DinosaurEntity dinosaur, double speed) {
        this.dinosaur = dinosaur;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    /** The leader is whoever has the lowest id, so they all agree without talking. */
    @Override
    public boolean canUse() {
        if (dinosaur.isTame() || dinosaur.tickCount < nextLook) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        leader = dinosaur.pack().mates(SIGHT).stream().min(Comparator.comparingInt(Entity::getId)).orElse(null);
        return leader != null && leader.getId() < dinosaur.getId() && !leader.closerThan(dinosaur, TOO_FAR * dinosaur.getScale());
    }

    @Override
    public boolean canContinueToUse() {
        return leader != null && leader.isAlive() && leader.closerThan(dinosaur, SIGHT * 2.0) && !leader.closerThan(dinosaur, CLOSE_ENOUGH * dinosaur.getScale());
    }

    @Override
    public void start() {
        nextPath = 0;
    }

    @Override
    public void tick() {
        if (leader != null && dinosaur.tickCount >= nextPath) {
            nextPath = dinosaur.tickCount + LOOK_INTERVAL;
            dinosaur.getNavigation().moveTo(leader, speed);
        }
    }

    @Override
    public void stop() {
        leader = null;
        dinosaur.getNavigation().stop();
    }
}
