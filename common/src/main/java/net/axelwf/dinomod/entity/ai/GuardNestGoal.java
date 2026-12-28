package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.NestDefence;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * The parents of a wild nest defend it. Whoever comes near gets a roar first, and is attacked if he comes closer or does not leave. Sneaking
 * helps on the way there, but not right at the nest. Whoever takes an egg or breaks the nest gets no warning. The species needs the
 * animation {@code roar}.
 */
public final class GuardNestGoal extends TargetGoal {
    private static final int LOOK_INTERVAL = 10;
    /** How close to the nest nobody may come, in blocks, and how close not even after the first warning. */
    private static final double DISTANCE = 14.0;
    private static final double TOO_CLOSE = 4.0;
    /** How far away from the nest a parent still notices that. */
    private static final double SENSES = 24.0;
    /** How long after the roar somebody has to leave, and until it forgets that it has warned him. */
    private static final int WARNING_TICKS = 80;
    /** How long it takes at most to turn towards him before it roars. */
    private static final int TURNING_TICKS = 70;
    private static final int CALM_TICKS = 400;
    private static final int MEMORY_TICKS = 400;

    private final DinosaurEntity dinosaur;
    private final TargetingConditions anybody = TargetingConditions.forCombat().ignoreInvisibilityTesting().ignoreLineOfSight();
    private int nextLook;
    private int warnedAt = -CALM_TICKS;
    private int seenAt = -CALM_TICKS - 1;
    /** Whether it has seen somebody and has not roared yet. */
    private boolean silent;

    public GuardNestGoal(DinosaurEntity dinosaur) {
        super(dinosaur, false);
        this.dinosaur = dinosaur;
        setUnseenMemoryTicks(MEMORY_TICKS);
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.nestDefence() == NestDefence.STARE) {
            return false;
        }
        if (dinosaur.nesting().thief() != null) {
            Player thief = dinosaur.nesting().thief();
            dinosaur.nesting().forgetThief();
            dinosaur.nesting().defendAgainst(thief);
            targetMob = thief;
            return !dinosaur.isTame() && !dinosaur.isKnockedOut() && canAttack(targetMob, anybody);
        }
        BlockPos nest = dinosaur.nesting().home();
        if (nest == null || dinosaur.tickCount < nextLook) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        if (!dinosaur.growth().isAdult() || dinosaur.isKnockedOut() || dinosaur.threat() != null || dinosaur.nesting().distance() > SENSES + dinosaur.bodyRadius() || !dinosaur.nesting().isParent()) {
            return false;
        }
        Vec3 middle = Vec3.atCenterOf(nest);
        Player intruder = dinosaur.level().getNearestPlayer(anybody, dinosaur, middle.x, middle.y, middle.z);
        double away = intruder == null ? Double.POSITIVE_INFINITY : intruder.position().distanceTo(middle);
        if (intruder == null || away > DISTANCE * (away > TOO_CLOSE ? intruder.getVisibilityPercent(dinosaur) : 1.0)) {
            return false;
        }
        boolean forgotten = dinosaur.tickCount - seenAt > CALM_TICKS;
        seenAt = dinosaur.tickCount;
        if (forgotten) {
            warnedAt = dinosaur.tickCount;
            silent = true;
        }
        if (silent) {
            // Whoever swims needs a moment to turn, and warns nobody with its side towards him.
            if (dinosaur.isDiving() && (forgotten || dinosaur.nesting().isTurning() && dinosaur.tickCount - warnedAt < TURNING_TICKS)) {
                return false;
            }
            silent = false;
            warnedAt = dinosaur.tickCount;
            // Whoever is busy with something else warns nobody, but he still has the same time to leave.
            dinosaur.perform(DinosaurAction.ROAR);
            dinosaur.getLookControl().setLookAt(intruder);
            return false;
        }
        if (dinosaur.tickCount - warnedAt < WARNING_TICKS && (away > TOO_CLOSE || dinosaur.action() == DinosaurAction.ROAR)) {
            return false;
        }
        dinosaur.nesting().defendAgainst(intruder);
        targetMob = intruder;
        return canAttack(targetMob, anybody);
    }

    @Override
    public void start() {
        dinosaur.setTarget(targetMob);
        super.start();
    }
}
