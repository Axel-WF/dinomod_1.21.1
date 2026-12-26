package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;

/** Looks for a player it has lost, see {@link net.axelwf.dinomod.entity.Searching}: goes to where it saw him last, looks around there and growls, and then leaves. */
public final class SearchGoal extends Goal {
    private static final double SPEED = 1.1;
    /** Places it looks at, with the first one. */
    private static final int STOPS = 4;
    private static final int PAUSE = 45;
    private static final int GLANCE = 15;
    private static final int LONGEST_WALK = 120;
    /** The same for the first one. The chase may have ended on the other side of whatever the player hides in. */
    private static final int LONGEST_WAY_BACK = 300;
    /** How far it walks around, in blocks and as a share of its size. */
    private static final double AROUND = 4.0;
    private static final double AROUND_SHARE = 0.8;
    private static final float GLANCE_ANGLE = 60.0F;

    private final DinosaurEntity dinosaur;
    private Vec3 middle = Vec3.ZERO;
    private Vec3 glance = Vec3.ZERO;
    private int stops;
    private int pause;
    private int walkUntil;

    public SearchGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return dinosaur.searching().place() != null && dinosaur.getTarget() == null && !dinosaur.isFree() && !dinosaur.isKnockedOut() && !dinosaur.isActing();
    }

    @Override
    public boolean canContinueToUse() {
        return stops < STOPS && dinosaur.searching().place() != null && dinosaur.getTarget() == null && !dinosaur.isFree();
    }

    @Override
    public void start() {
        middle = dinosaur.searching().place();
        stops = 0;
        pause = 0;
        walkTo(middle, LONGEST_WAY_BACK);
    }

    @Override
    public void stop() {
        dinosaur.getNavigation().stop();
        if (stops >= STOPS) {
            dinosaur.searching().end();
        }
    }

    private void walkTo(Vec3 place, int longest) {
        walkUntil = dinosaur.tickCount + longest;
        dinosaur.getNavigation().moveTo(place.x, place.y, place.z, SPEED);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (pause > 0) {
            lookAround();
            return;
        }
        if (dinosaur.getNavigation().isDone() || dinosaur.tickCount >= walkUntil) {
            dinosaur.getNavigation().stop();
            pause = PAUSE;
            if (stops % 2 == 0) {
                dinosaur.searching().growl();
            }
        }
    }

    private void lookAround() {
        if (pause % GLANCE == 0) {
            float yaw = dinosaur.yBodyRot + (dinosaur.getRandom().nextFloat() * 2.0F - 1.0F) * GLANCE_ANGLE;
            double distance = dinosaur.bodyRadius() + AROUND;
            glance = dinosaur.position().add(Vec3.directionFromRotation(0.0F, yaw).scale(distance));
        }
        dinosaur.getLookControl().setLookAt(glance.x, glance.y + 1.0, glance.z, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        if (--pause == 0 && ++stops < STOPS) {
            double angle = dinosaur.getRandom().nextDouble() * Mth.TWO_PI;
            double distance = AROUND + dinosaur.bodyRadius() * AROUND_SHARE;
            walkTo(middle.add(Math.cos(angle) * distance, 0.0, Math.sin(angle) * distance), LONGEST_WALK);
        }
    }
}
