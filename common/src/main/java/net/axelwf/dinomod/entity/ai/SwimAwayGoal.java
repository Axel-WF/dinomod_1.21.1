package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.zoo.Tank;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Swims off into the deep until a threat is far away. For those that never leave the water. */
public final class SwimAwayGoal extends Goal {
    /** When it cannot get away by then, it goes back to fighting. */
    private static final int MAX_TICKS = 800;
    private static final double STEP = 32.0;
    private static final double DEPTH = 12.0;
    /** One that could also walk looks this far for water, this often, and turns off in steps of so many degrees when there is a shore. */
    private static final int OPEN = 10;
    private static final int LOOK_INTERVAL = 10;
    private static final int TURN = 30;
    private static final int SHARPEST_TURN = 120;
    /** Blocks of open water that a turn of one step has to be worth. */
    private static final double TURN_COST = 0.8;

    private final DinosaurEntity dinosaur;
    /** Whether it gets away with others, and has to go as far as they do even if it is young. */
    private boolean accompanied;
    private int endAt;
    /** Degrees it goes past the straight way because of a shore. */
    private int turn;
    private int nextLook;
    /** Where it gets away to in a tank. */
    private @Nullable Vec3 refuge;

    public SwimAwayGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        return dinosaur.threat() != null && (dinosaur.diving().isAquatic() || dinosaur.diving().isSwimming());
    }

    @Override
    public boolean canContinueToUse() {
        LivingEntity threat = dinosaur.threat();
        return threat != null && threat.isAlive() && (dinosaur.diving().isAquatic() || dinosaur.diving().isSwimming()) && dinosaur.tickCount < endAt && !(accompanied ? FleeGoal.isFar(dinosaur, threat) : FleeGoal.isSafe(dinosaur, threat));
    }

    @Override
    public void start() {
        endAt = dinosaur.tickCount + MAX_TICKS;
        turn = 0;
        nextLook = 0;
        refuge = null;
        accompanied = !dinosaur.isTame() && dinosaur.pack().mates(FleeGoal.TOGETHER).stream().anyMatch(mate -> mate.threat() == dinosaur.threat());
        dinosaur.stopIdling();
    }

    @Override
    public void stop() {
        dinosaur.calmDown();
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        LivingEntity threat = dinosaur.threat();
        Tank tank = dinosaur.residing().tank();
        if (threat != null && tank != null) {
            if (refuge == null || dinosaur.tickCount >= nextLook) {
                nextLook = dinosaur.tickCount + LOOK_INTERVAL;
                refuge = tank.placeAwayFrom(threat.position(), dinosaur.getRandom(), Mth.ceil(dinosaur.bodyRadius()));
            }
            dinosaur.diving().swimTowards(refuge, dinosaur.diving().motion().sprintSpeed());
        } else if (threat != null) {
            Vec3 center = dinosaur.diving().center();
            // Whoever is with others goes the way all of them go, or nobody would find the others again.
            Vec3 away = (accompanied ? FleeGoal.middle(dinosaur) : center).subtract(threat.position()).multiply(1.0, 0.0, 1.0);
            away = away.lengthSqr() < 1.0 ? dinosaur.forward() : away.normalize();
            if (!dinosaur.diving().isAquatic()) {
                dinosaur.diving().stayInWater();
                if (dinosaur.tickCount >= nextLook) {
                    nextLook = dinosaur.tickCount + LOOK_INTERVAL;
                    turn = turnForWater(away);
                }
                away = turned(away, turn);
            }
            dinosaur.diving().swimTowards(center.add(away.scale(STEP)).subtract(0.0, DEPTH, 0.0), dinosaur.diving().motion().sprintSpeed());
        }
    }

    /** The smallest turn that leads through enough water. It rather keeps to the side it has already turned to. */
    private int turnForWater(Vec3 away) {
        int best = 0;
        double most = Double.NEGATIVE_INFINITY;
        for (int angle = -SHARPEST_TURN; angle <= SHARPEST_TURN; angle += TURN) {
            double worth = dinosaur.diving().openWater(turned(away, angle), OPEN) - Math.abs(angle) / TURN * TURN_COST + (angle * turn > 0 ? TURN_COST : 0.0);
            if (worth > most) {
                most = worth;
                best = angle;
            }
        }
        return best;
    }

    private static Vec3 turned(Vec3 way, int degrees) {
        return way.yRot(degrees * Mth.DEG_TO_RAD);
    }
}
