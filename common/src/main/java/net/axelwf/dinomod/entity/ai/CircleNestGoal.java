package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * For wild fish with a nest on the bottom of the sea. The parent whose turn it is circles close above it, and whoever got too far away comes back. When
 * somebody comes near, the parents turn towards him and stay between him and the eggs, while {@link GuardNestGoal} warns him.
 */
public final class CircleNestGoal extends Goal {
    private static final int LOOK_INTERVAL = 10;
    /** From this far around the nest on they watch somebody, in blocks. That is a bit more than where they warn him. */
    private static final double NOTICED = 18.0;
    /** How far from the nest they stand in his way, and how far from there is close enough. */
    private static final double IN_FRONT = 4.5;
    private static final double CLOSE_ENOUGH = 3.0;
    /** Up to this many degrees off it faces him. It only swims to its place when that is about where he is, too. */
    private static final float FACING = 50.0F;
    /** The circle, and the room between the ground and the middle of its body, in blocks. */
    private static final double RADIUS = 6.5;
    private static final double HEIGHT = 4.0;
    private static final float CIRCLE_STEP = 50.0F * Mth.DEG_TO_RAD;
    /** Share of its normal speed. */
    private static final float CALM = 0.55F;

    private final DinosaurEntity dinosaur;
    private @Nullable Player intruder;
    private int nextLook;
    private boolean clockwise;

    public CircleNestGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        BlockPos nest = dinosaur.nesting().home();
        if (nest == null || dinosaur.isTame() || !dinosaur.isDiving() || dinosaur.getTarget() != null) {
            return false;
        }
        look(nest);
        return intruder != null || dinosaur.nesting().isGuard() || dinosaur.nesting().distance() > dinosaur.nesting().range();
    }

    private void look(BlockPos nest) {
        if (dinosaur.tickCount < nextLook) {
            return;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        intruder = !dinosaur.nesting().isParent() ? null : dinosaur.level().getNearestPlayer(nest.getX() + 0.5, nest.getY(), nest.getZ() + 0.5, NOTICED,
            other -> other instanceof Player player && player.canBeSeenAsEnemy() && player.isInWater());
    }

    @Override
    public void start() {
        clockwise = dinosaur.getRandom().nextBoolean();
    }

    @Override
    public void stop() {
        intruder = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        BlockPos home = dinosaur.nesting().home();
        if (home == null) {
            return;
        }
        Vec3 above = Vec3.atBottomCenterOf(home).add(0.0, HEIGHT, 0.0);
        if (intruder != null) {
            block(above, intruder);
        } else if (dinosaur.nesting().distance() > dinosaur.nesting().range()) {
            dinosaur.diving().swimThrough(above, dinosaur.diving().motion().speed());
        } else {
            Vec3 out = dinosaur.diving().center().subtract(above).multiply(1.0, 0.0, 1.0);
            out = (out.lengthSqr() < 1.0 ? dinosaur.forward() : out.normalize()).yRot(clockwise ? -CIRCLE_STEP : CIRCLE_STEP).scale(RADIUS);
            dinosaur.diving().swimThrough(above.add(out), dinosaur.diving().motion().speed() * CALM);
        }
    }

    /** Faces him from the edge of the nest. */
    private void block(Vec3 above, Player enemy) {
        dinosaur.getLookControl().setLookAt(enemy, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        Vec3 center = dinosaur.diving().center();
        Vec3 way = enemy.position().subtract(above).multiply(1.0, 0.0, 1.0);
        Vec3 place = above.add(way.normalize().scale(Math.min(IN_FRONT, way.length() / 2.0)));
        float yaw = FreeSteering.yawOf(enemy.position().subtract(center));
        if (Mth.degreesDifferenceAbs(dinosaur.getYRot(), yaw) > FACING) {
            dinosaur.nesting().turn();
        }
        if (dinosaur.action() != DinosaurAction.ROAR && place.distanceTo(center) > CLOSE_ENOUGH && Mth.degreesDifferenceAbs(FreeSteering.yawOf(place.subtract(center)), yaw) < FACING) {
            dinosaur.diving().swimTowards(place, dinosaur.diving().motion().speed());
        } else {
            dinosaur.diving().swim(new Course(yaw, 0.0F, 0.0F, true), place.y - center.y);
        }
    }
}
