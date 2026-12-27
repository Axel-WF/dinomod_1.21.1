package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.registry.ModTags;
import net.minecraft.core.BlockPos;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * For the wild young of a species that is fed by hand, while no grown one is around: it stays where it is, looks for them and whimpers. It lets
 * players come who take their time, and runs from those who sprint. One that lives in the water drifts there, between plants if there are any.
 * The rest is up to {@link net.axelwf.dinomod.entity.HandFeeding}.
 */
public final class LostGoal extends Goal {
    private static final int LOOK_INTERVAL = 20;
    private static final int WATCH_INTERVAL = 6;
    /** How close somebody who runs has to come to scare it, and how close anybody has to be until it looks at them, in blocks. */
    private static final double SCARED = 10.0;
    private static final double CURIOUS = 14.0;
    /** Ticks between two calls: at least, and at most that much longer. */
    private static final int WHIMPER_INTERVAL = 90;
    private static final int WHIMPER_VARIATION = 120;
    /** How long it looks one way, and how far to the side, in degrees. */
    private static final int GLANCE_TICKS = 35;
    private static final float GLANCE = 65.0F;
    private static final double GLANCE_DISTANCE = 8.0;

    /** How far away it looks for plants to hide between, how many places at once, how often, and how close to them is close enough. */
    private static final int HIDEOUT_DISTANCE = 12;
    private static final int HIDEOUT_TRIES = 30;
    private static final int HIDEOUT_INTERVAL = 100;
    private static final double HIDDEN = 1.0;
    private static final float SNEAKING = 0.5F;

    private final DinosaurEntity dinosaur;
    private final TargetingConditions conditions = TargetingConditions.forNonCombat();
    private boolean alone;
    private float glance;
    private int nextLook;
    private int nextWatch;
    private int nextWhimper;
    private int nextGlance;
    private int nextHideout;
    private @Nullable Vec3 hideout;

    public LostGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK, Flag.JUMP));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            alone = dinosaur.handFeeding().isAlone();
        }
        return alone && dinosaur.threat() == null && dinosaur.diving().isAtHome() && !dinosaur.isLeashed();
    }

    @Override
    public void start() {
        dinosaur.getNavigation().stop();
        nextGlance = 0;
        hideout = null;
        nextWhimper = dinosaur.tickCount + dinosaur.getRandom().nextInt(WHIMPER_INTERVAL);
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return dinosaur.diving().isAquatic();
    }

    @Override
    public void tick() {
        Player player = dinosaur.level().getNearestPlayer(conditions.range(CURIOUS), dinosaur);
        if (dinosaur.tickCount >= nextWatch) {
            nextWatch = dinosaur.tickCount + WATCH_INTERVAL;
            if (player != null && player.isSprinting() && player.closerThan(dinosaur, SCARED)) {
                dinosaur.fleeFrom(player);
                return;
            }
        }
        if (player != null) {
            dinosaur.getLookControl().setLookAt(player, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
            glance = FreeSteering.yawOf(player.position().subtract(dinosaur.position()));
        } else {
            lookAround();
        }
        if (dinosaur.isDiving() && player == null && isOnTheWay()) {
            dinosaur.diving().swimTowards(hideout, dinosaur.diving().motion().speed() * SNEAKING);
        } else if (dinosaur.isDiving()) {
            dinosaur.diving().swim(new Course(glance, 0.0F, 0.0F, true), 0.0);
        }
        if (dinosaur.tickCount >= nextWhimper) {
            nextWhimper = dinosaur.tickCount + WHIMPER_INTERVAL + dinosaur.getRandom().nextInt(WHIMPER_VARIATION);
            dinosaur.handFeeding().whimper();
        }
    }

    /** Whether there are plants somewhere, and it is not between them yet. */
    private boolean isOnTheWay() {
        if (hideout == null && dinosaur.tickCount >= nextHideout) {
            nextHideout = dinosaur.tickCount + HIDEOUT_INTERVAL;
            for (int i = 0; i < HIDEOUT_TRIES && hideout == null; i++) {
                BlockPos pos = dinosaur.blockPosition().offset(dinosaur.getRandom().nextIntBetweenInclusive(-HIDEOUT_DISTANCE, HIDEOUT_DISTANCE), dinosaur.getRandom().nextIntBetweenInclusive(-HIDEOUT_DISTANCE / 2, HIDEOUT_DISTANCE / 4),
                    dinosaur.getRandom().nextIntBetweenInclusive(-HIDEOUT_DISTANCE, HIDEOUT_DISTANCE));
                Vec3 place = Vec3.atCenterOf(pos);
                if (dinosaur.level().getBlockState(pos).is(ModTags.HIDES_DIVERS) && SwimRoute.isWaterBetween(dinosaur, dinosaur.diving().center(), place)) {
                    hideout = place;
                }
            }
        }
        return hideout != null && hideout.subtract(dinosaur.diving().center()).horizontalDistance() > HIDDEN + dinosaur.getBbWidth() / 2.0;
    }

    private void lookAround() {
        if (dinosaur.tickCount >= nextGlance) {
            nextGlance = dinosaur.tickCount + GLANCE_TICKS;
            glance = dinosaur.yBodyRot + Mth.nextFloat(dinosaur.getRandom(), -GLANCE, GLANCE);
        }
        Vec3 there = dinosaur.getEyePosition().add(Vec3.directionFromRotation(0.0F, glance).scale(GLANCE_DISTANCE));
        dinosaur.getLookControl().setLookAt(there.x, there.y, there.z, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
    }
}
