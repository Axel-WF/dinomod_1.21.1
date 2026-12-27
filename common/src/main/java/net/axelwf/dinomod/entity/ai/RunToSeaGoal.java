package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Landfall;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** A young turtle that has just dug itself out of a beach runs crosswise to the sea. Most of them swim away then, and are never seen again. */
public final class RunToSeaGoal extends Goal {
    /** How far to the side it goes, in degrees, and how long until it has done that to both sides, in ticks. */
    private static final float WEAVING = 38.0F;
    private static final float WEAVE_TICKS = 34.0F;
    /** Blocks it looks ahead. */
    private static final double AHEAD = 4.0;
    /** How fast it swims, in blocks per second, how far out, and how far over the ground, in blocks. */
    private static final float SWIM_SPEED = 2.2F;
    private static final double OUT = 40.0;
    private static final double SWIM_HEIGHT = 1.0;
    /** How long it swims until it is gone, in ticks, how far away players have to be, in blocks, and when that does not matter anymore. */
    private static final int FAREWELL = 200;
    private static final double UNSEEN = 16.0;
    private static final int LONGEST_FAREWELL = 800;
    /** It becomes an ordinary one if it does not get there, in ticks. */
    private static final int PATIENCE = 2400;

    private final DinosaurEntity dinosaur;
    private final Landfall landfall;
    private final double speed;
    private Vec3 out = Vec3.ZERO;
    private int startedAt;
    private int swum;

    /** @param speed multiple of its movement speed */
    public RunToSeaGoal(DinosaurEntity dinosaur, Landfall landfall, double speed) {
        this.dinosaur = dinosaur;
        this.landfall = landfall;
        this.speed = speed;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return landfall.sea() != null && !dinosaur.isTame() && !dinosaur.isKnockedOut();
    }

    @Override
    public void start() {
        BlockPos sea = landfall.sea();
        if (sea != null && out == Vec3.ZERO) {
            Vec3 deep = Vec3.atBottomCenterOf(sea).add(0.0, SWIM_HEIGHT, 0.0);
            out = deep.add(deep.subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).normalize().scale(OUT));
            startedAt = dinosaur.tickCount;
        }
        dinosaur.getNavigation().stop();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    /** Returns whether it is deep enough for that. */
    private boolean dive() {
        dinosaur.diving().swimThrough(out, SWIM_SPEED);
        return dinosaur.isDiving();
    }

    @Override
    public void tick() {
        if (dinosaur.tickCount - startedAt > PATIENCE) {
            landfall.arrive();
        } else if (dinosaur.isInWater() && dive()) {
            swum++;
            if (swum > FAREWELL && landfall.stays()) {
                landfall.arrive();
            } else if (swum > LONGEST_FAREWELL || swum > FAREWELL && !dinosaur.level().hasNearbyAlivePlayer(dinosaur.getX(), dinosaur.getY(), dinosaur.getZ(), UNSEEN)) {
                dinosaur.discard();
            }
        } else if (!dinosaur.isActing()) {
            // Each has its own rhythm, or they would look like dancers.
            float phase = (dinosaur.tickCount / WEAVE_TICKS + dinosaur.getId() * 0.37F) * Mth.TWO_PI;
            Vec3 way = out.subtract(dinosaur.position()).multiply(1.0, 0.0, 1.0).normalize().yRot(WEAVING * Mth.DEG_TO_RAD * Mth.sin(phase));
            dinosaur.getMoveControl().setWantedPosition(dinosaur.getX() + way.x * AHEAD, dinosaur.getY(), dinosaur.getZ() + way.z * AHEAD, speed);
        }
    }
}
