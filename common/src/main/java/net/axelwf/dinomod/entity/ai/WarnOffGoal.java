package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import java.util.function.BooleanSupplier;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.GrowthStage;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;

/** Wants to be left alone. Warns players who come close, and goes after those who do not take the hint. */
public final class WarnOffGoal extends TargetGoal {
    private static final int LOOK_INTERVAL = 10;
    private static final int WARN_INTERVAL = 70;
    /** How often it warns before it has had enough, if it is patient. */
    private static final int WARNINGS = 3;
    /** How long a player has to stay away until it forgets about them. */
    private static final int CALM_TICKS = 300;

    private final DinosaurEntity dinosaur;
    private final double tooClose;
    private final double distance;
    private final int patience;
    private final int pause;
    private final BooleanSupplier touchy;
    private final TargetingConditions conditions = TargetingConditions.forCombat();
    private int nextLook;
    private int warnedAt = -WARN_INTERVAL;
    private int warnings;
    private int calmAt;

    /**
     * @param distance blocks from its body at which it starts to warn
     * @param tooClose blocks from its body at which it attacks when warning did not help
     */
    public WarnOffGoal(DinosaurEntity dinosaur, double distance, double tooClose) {
        this(dinosaur, distance, tooClose, WARNINGS);
    }

    /** @param patience how often it warns before it has had enough */
    public WarnOffGoal(DinosaurEntity dinosaur, double distance, double tooClose, int patience) {
        this(dinosaur, distance, tooClose, patience, WARN_INTERVAL, () -> true);
    }

    /**
     * @param pause ticks between two warnings for whoever stays although he has had enough of them
     * @param touchy whether it wants to be left alone right now
     */
    public WarnOffGoal(DinosaurEntity dinosaur, double distance, double tooClose, int patience, int pause, BooleanSupplier touchy) {
        super(dinosaur, true);
        this.dinosaur = dinosaur;
        this.tooClose = tooClose;
        this.distance = distance;
        this.patience = patience;
        this.pause = pause;
        this.touchy = touchy;
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook || dinosaur.isTame() || !dinosaur.growth().hasReached(GrowthStage.ADOLESCENT) || dinosaur.isKnockedOut() || dinosaur.threat() != null) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        LivingEntity intruder = dinosaur.level().getNearestPlayer(conditions.range(distance + dinosaur.bodyRadius()), dinosaur);
        if (intruder == null || distanceTo(intruder) > distance || !touchy.getAsBoolean()) {
            if (dinosaur.tickCount >= calmAt) {
                warnings = 0;
            }
            return false;
        }
        calmAt = dinosaur.tickCount + CALM_TICKS;
        if (dinosaur.tickCount < warnedAt + WARN_INTERVAL) {
            return false;
        }
        if (warnings >= patience && distanceTo(intruder) < tooClose) {
            targetMob = intruder;
            return true;
        }
        if ((warnings < patience || dinosaur.tickCount >= warnedAt + pause) && dinosaur.perform(DinosaurAction.WARN)) {
            warnedAt = dinosaur.tickCount;
            warnings++;
        }
        return false;
    }

    /** From the closest part of its body, because it is a lot longer than wide. */
    private double distanceTo(LivingEntity intruder) {
        return Math.sqrt(dinosaur.partBounds().distanceToSqr(intruder.position()));
    }

    @Override
    public void start() {
        dinosaur.setTarget(targetMob);
        warnings = 0;
        super.start();
    }
}
