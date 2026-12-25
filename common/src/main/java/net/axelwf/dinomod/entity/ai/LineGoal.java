package net.axelwf.dinomod.entity.ai;

import java.util.Comparator;
import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Walks right behind the one before it, so that all of them together make a line. The first one goes where it wants to, with a {@link StrollGoal}. */
public final class LineGoal extends Goal {
    private static final double SIGHT = 12.0;
    private static final int LOOK_INTERVAL = 40;
    /** Room between the middles of two of them, in lengths of their bodies. */
    private static final double GAP = 2.4;
    /** How far behind it hurries, in the same measure, and how much. */
    private static final double BEHIND = 3.0;
    private static final double HURRY = 1.5;

    private final DinosaurEntity dinosaur;
    private @Nullable DinosaurEntity before;
    private int nextLook;

    public LineGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            before = dinosaur.pack().mates(SIGHT).stream().filter(mate -> mate.getId() < dinosaur.getId() && mate.threat() == null && mate.getTarget() == null)
                .max(Comparator.comparingInt(DinosaurEntity::getId)).orElse(null);
        }
        return before != null && before.isAlive();
    }

    @Override
    public void start() {
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        canUse();
        if (before == null) {
            return;
        }
        double gap = dinosaur.bodyRadius() * GAP;
        Vec3 place = before.position().subtract(before.forward().scale(gap));
        double distance = before.position().subtract(dinosaur.position()).horizontalDistance();
        if (distance > gap) {
            dinosaur.getMoveControl().setWantedPosition(place.x, place.y, place.z, distance > gap * BEHIND ? HURRY : 1.0);
        }
    }
}
