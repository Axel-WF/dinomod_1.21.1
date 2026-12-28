package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * What picks the prey of a wild hunter, on land and in the sea. A chase that gets nowhere ends, and the nearest other prey is next. Players are
 * none of its business: it never gives them up.
 */
abstract class PreyGoal extends NearestAttackableTargetGoal<LivingEntity> {
    /** So long it goes on without hitting its prey or getting closer to it, in ticks. */
    private static final int PATIENCE = 140;
    /** This much closer than it has been counts as getting closer, in blocks. */
    private static final double HEADWAY = 1.0;
    /** How long it leaves alone whom it gave up, and how long it does not hunt when there was nobody else, in ticks. */
    private static final int GIVE_UP_TICKS = 600;
    /** A hit this long ago still counts, in ticks. */
    private static final int HIT_TICKS = 10;

    protected final DinosaurEntity dinosaur;
    /** The one whose distance it watches, and the closest it has got to him since it last got anywhere. */
    private @Nullable LivingEntity chased;
    private double closest;
    private int patience;
    private int lastCheck;
    /** Whether it has just given up, and looks for the next one right away. */
    private boolean givenUp;
    private int restsUntil;

    PreyGoal(DinosaurEntity dinosaur, int interval, boolean mustSee) {
        super(dinosaur, LivingEntity.class, interval, mustSee, false, null);
        this.dinosaur = dinosaur;
        targetConditions.selector(target -> isPrey(target)
            && (target instanceof Player || dinosaur.tickCount >= restsUntil && !dinosaur.pack().hasGivenUpOn(target)));
    }

    /** Whether it would go for this one. */
    protected abstract boolean isPrey(LivingEntity target);

    /** Whether the next look is for somebody instead of the one it has just given up. */
    protected final boolean looksForNext() {
        return givenUp;
    }

    @Override
    public boolean canUse() {
        if (!givenUp) {
            return super.canUse();
        }
        givenUp = false;
        findTarget();
        if (target == null) {
            restsUntil = dinosaur.tickCount + GIVE_UP_TICKS;
        }
        return target != null;
    }

    @Override
    public void start() {
        super.start();
        chased = null;
        lastCheck = dinosaur.tickCount;
    }

    @Override
    public boolean canContinueToUse() {
        return !getsNowhere() && super.canContinueToUse();
    }

    private boolean getsNowhere() {
        LivingEntity prey = dinosaur.getTarget();
        int passed = dinosaur.tickCount - lastCheck;
        lastCheck = dinosaur.tickCount;
        if (prey == null || prey instanceof Player) {
            chased = null;
            return false;
        }
        double distance = dinosaur.getBoundingBox().getCenter().distanceTo(prey.getBoundingBox().getCenter());
        if (prey != chased || distance <= closest - HEADWAY || isHit(prey)) {
            chased = prey;
            closest = distance;
            patience = PATIENCE;
        } else if (!isPreparing(prey)) {
            patience -= passed;
        }
        if (patience > 0) {
            return false;
        }
        dinosaur.pack().giveUpOn(prey, GIVE_UP_TICKS);
        givenUp = true;
        chased = null;
        return true;
    }

    /** By this one or one of its pack. */
    private boolean isHit(LivingEntity prey) {
        LivingEntity by = prey.getLastHurtByMob();
        return by != null && (by == dinosaur || dinosaur.pack().isMate(by)) && prey.tickCount - prey.getLastHurtByMobTimestamp() <= HIT_TICKS;
    }

    /** Whether it does not come closer on purpose: it sneaks or lies in wait, holds on, roars, or waits for its turn in the pack. */
    private boolean isPreparing(LivingEntity prey) {
        DinosaurAction action = dinosaur.action();
        return action == DinosaurAction.ROAR || action == DinosaurAction.GROWL || dinosaur.hiding().isStalking() || dinosaur.lunging().isActive()
            || dinosaur.grasping().prey() != null || dinosaur.pack().isLyingInWait() || dinosaur.pack().waitsForTurn(prey);
    }
}
