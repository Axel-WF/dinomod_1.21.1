package net.axelwf.dinomod.entity.ai;

import net.axelwf.dinomod.entity.DinosaurEntity;
import net.minecraft.world.entity.FlyingMob;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.NeutralMob;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Enemy;

/** In an aggressive herd: goes for monsters and wild hunters that come close, without waiting for them to start. Never for villagers, pets or players. */
public final class HerdGuardGoal extends NearestAttackableTargetGoal<LivingEntity> {
    /** On average, in ticks. */
    private static final int LOOK_INTERVAL = 20;
    private static final double DISTANCE = 24.0;
    /** It does not follow an enemy further away from its owner than this. */
    private static final double LEASH = 40.0;
    /** When it has not hurt anyone for this long it gives up, and looks again after a while. */
    private static final int PATIENCE = 300;
    private static final int GIVE_UP_TICKS = 200;

    private final DinosaurEntity dinosaur;
    private int startedAt;
    private int nextLook;

    public HerdGuardGoal(DinosaurEntity dinosaur) {
        super(dinosaur, LivingEntity.class, LOOK_INTERVAL, true, false, null);
        this.dinosaur = dinosaur;
        targetConditions.selector(this::isEnemy);
    }

    private boolean isEnemy(LivingEntity target) {
        if (!dinosaur.canHuntIn(target)) {
            return false;
        }
        if (target instanceof DinosaurEntity other) {
            return !other.isTame() && other.isScary();
        }
        return target instanceof Enemy && !(target instanceof FlyingMob) && !(target instanceof NeutralMob calm && !calm.isAngry());
    }

    @Override
    public boolean canUse() {
        return dinosaur.herding().isAggressive() && dinosaur.tickCount >= nextLook && isNearOwner() && super.canUse();
    }

    @Override
    public boolean canContinueToUse() {
        return dinosaur.herding().isAggressive() && isNearOwner() && !isStuck() && super.canContinueToUse();
    }

    /** One that was told to stay guards that place, whoever is there. */
    private boolean isNearOwner() {
        LivingEntity owner = dinosaur.followsOwner() ? dinosaur.getOwner() : null;
        return owner == null || owner.level() != dinosaur.level() || dinosaur.closerThan(owner, LEASH);
    }

    private boolean isStuck() {
        return dinosaur.tickCount - Math.max(startedAt, dinosaur.getLastHurtMobTimestamp()) > PATIENCE;
    }

    @Override
    public void start() {
        super.start();
        startedAt = dinosaur.tickCount;
    }

    @Override
    public void stop() {
        if (isStuck()) {
            nextLook = dinosaur.tickCount + GIVE_UP_TICKS;
        }
        super.stop();
    }

    /** Once it fights, an enemy has to get further away to escape. */
    @Override
    protected double getFollowDistance() {
        return mob.getTarget() == null ? DISTANCE : Math.max(DISTANCE, super.getFollowDistance());
    }
}
