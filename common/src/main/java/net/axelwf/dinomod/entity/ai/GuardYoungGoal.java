package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * For wild ones in the water that let nobody near their young: comes to its side, with its head towards whoever comes close, warns him, roars at last,
 * and only goes for him if he is still right beside the young one then. Once he is far enough away from it, that is over. This has to come before the
 * goal for attacking, because it also says when to stop.
 */
public final class GuardYoungGoal extends Goal {
    private static final int LOOK_INTERVAL = 10;
    /** How far away its young one may be, in blocks. */
    private static final double FAMILY = 40.0;
    /** How far from the young one somebody has to be until it lets go of him, in blocks. */
    private static final double SAFE = 36.0;
    /** How much further away than where it started to warn he has to be until it stops, in blocks. */
    private static final double SLACK = 4.0;
    private static final int WARN_INTERVAL = 70;
    /** How often it warns before it roars. */
    private static final int WARNINGS = 2;
    /** How long nobody has to come until it starts to count again, in ticks. */
    private static final int CALM_TICKS = 300;
    /** Room between its middle and the young one, and how close to it is close enough, in widths of its body. The young one moves as well. */
    private static final double BEHIND = 1.5;
    private static final double BESIDE = 2.5;

    private final DinosaurEntity dinosaur;
    private final double distance;
    private final double tooClose;
    private @Nullable DinosaurEntity young;
    private @Nullable Player intruder;
    /** Whether it already goes for him. */
    private boolean fighting;
    private int nextLook;
    private int nextWarning;
    private int warnings;
    private int calmAt;

    /**
     * @param distance blocks from the young one at which it starts to warn
     * @param tooClose blocks from the young one at which it attacks when warning did not help
     */
    public GuardYoungGoal(DinosaurEntity dinosaur, double distance, double tooClose) {
        this.dinosaur = dinosaur;
        this.distance = distance;
        this.tooClose = tooClose;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        if (fighting) {
            letGo();
            return false;
        }
        if (dinosaur.isTame() || !dinosaur.isDiving() || !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT) || dinosaur.threat() != null || dinosaur.getTarget() != null) {
            return false;
        }
        findIntruder();
        return intruder != null;
    }

    private void letGo() {
        if (dinosaur.getTarget() != intruder || intruder == null) {
            fighting = false;
        } else if (young == null || !young.isAlive() || young.isTame() || !intruder.isAlive() || !intruder.closerThan(young, SAFE)) {
            fighting = false;
            dinosaur.setTarget(null);
        }
    }

    private void findIntruder() {
        intruder = null;
        double closest = distance;
        for (DinosaurEntity mate : dinosaur.pack().mates(FAMILY)) {
            if (mate.isTame() || mate.growth().hasReached(GrowthStage.ADOLESCENT)) {
                continue;
            }
            Player player = mate.level().getNearestPlayer(mate.getX(), mate.getY(), mate.getZ(), closest, other -> other instanceof Player some && bothers(some));
            if (player != null) {
                closest = player.distanceTo(mate);
                intruder = player;
                young = mate;
            }
        }
    }

    private boolean bothers(Player player) {
        return player.canBeSeenAsEnemy() && player.getRootVehicle().isInWater() && dinosaur.canAttack(player);
    }

    @Override
    public boolean canContinueToUse() {
        return intruder != null && young != null && !fighting && young.isAlive() && !young.isTame() && dinosaur.threat() == null && dinosaur.getTarget() == null && dinosaur.isDiving()
            && bothers(intruder) && intruder.closerThan(young, distance + SLACK);
    }

    @Override
    public void start() {
        if (dinosaur.tickCount >= calmAt) {
            warnings = 0;
            nextWarning = 0;
        }
    }

    @Override
    public void stop() {
        calmAt = dinosaur.tickCount + CALM_TICKS;
        if (!fighting) {
            intruder = null;
        }
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (intruder == null || young == null) {
            return;
        }
        dinosaur.getLookControl().setLookAt(intruder, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        placeItself(intruder.position(), young.diving().center());
        if (dinosaur.tickCount < nextWarning || dinosaur.isActing()) {
            return;
        }
        if (warnings > WARNINGS) {
            if (intruder.closerThan(young, tooClose)) {
                fighting = true;
                dinosaur.setTarget(intruder);
            }
        } else if (dinosaur.perform(warnings == WARNINGS ? DinosaurAction.ROAR : DinosaurAction.WARN)) {
            warnings++;
            nextWarning = dinosaur.tickCount + WARN_INTERVAL;
        }
    }

    private void placeItself(Vec3 enemy, Vec3 child) {
        Vec3 center = dinosaur.diving().center();
        if (child.distanceTo(center) > BESIDE * dinosaur.getBbWidth()) {
            Vec3 away = child.subtract(enemy).multiply(1.0, 0.0, 1.0).normalize();
            dinosaur.diving().swimTowards(child.add(away.scale(BEHIND * dinosaur.getBbWidth())), dinosaur.diving().motion().speed());
        } else {
            dinosaur.diving().swim(new Course(FreeSteering.yawOf(enemy.subtract(center)), 0.0F, 0.0F, true), 0.0);
        }
    }
}
