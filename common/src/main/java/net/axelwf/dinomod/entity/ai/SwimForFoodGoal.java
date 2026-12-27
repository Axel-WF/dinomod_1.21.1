package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.axelwf.dinomod.entity.hitbox.HitRegion;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * For the wild young of those that live in the water and are won over by hand: comes to whoever holds its favorite food there, shies away at first,
 * and then waits with its snout right in front of his hand. The rest is up to {@link net.axelwf.dinomod.entity.HandFeeding}.
 */
public final class SwimForFoodGoal extends Goal {
    private static final int LOOK_INTERVAL = 10;
    /** From how far away it notices the food, and from where on it loses interest, in blocks. */
    private static final double NOTICES = 14.0;
    private static final double FORGETS = 20.0;
    /** One that trusts nobody yet shies away when it is this close, in blocks. */
    private static final double TOO_CLOSE = 3.5;
    /** Where the hand is, from the eyes of whoever holds it, in blocks. */
    private static final double REACH = 0.9;
    private static final double HAND_HEIGHT = -0.35;
    /** Room between its snout and the hand, in blocks. */
    private static final double GAP = 0.15;
    /** Share of its normal speed on the way, and how much slower it gets for every block it is closer, in blocks per second. */
    private static final float PACE = 0.8F;
    private static final double SLOWING = 2.0;
    /** This close to its place it only turns, in blocks. */
    private static final double ARRIVED = 0.1;

    private final DinosaurEntity dinosaur;
    private final TargetingConditions conditions = TargetingConditions.forNonCombat().ignoreLineOfSight();
    private @Nullable Player player;
    private double snout;
    private double snoutHeight;
    private int nextLook;

    public SwimForFoodGoal(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
        setFlags(EnumSet.of(Flag.MOVE, Flag.LOOK));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook || !isWilling()) {
            return false;
        }
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        player = dinosaur.level().getNearestPlayer(conditions.range(NOTICES).selector(near -> near instanceof Player other && holdsFood(other)), dinosaur);
        return player != null;
    }

    @Override
    public boolean canContinueToUse() {
        return isWilling() && player != null && player.isAlive() && player.closerThan(dinosaur, FORGETS) && holdsFood(player);
    }

    private boolean isWilling() {
        return dinosaur.isDiving() && dinosaur.threat() == null && !dinosaur.isLeashed() && dinosaur.handFeeding().isApproachable();
    }

    private boolean holdsFood(Player player) {
        return player.isInWater() && (dinosaur.food().isFavorite(player.getItemInHand(InteractionHand.MAIN_HAND)) || dinosaur.food().isFavorite(player.getItemInHand(InteractionHand.OFF_HAND)));
    }

    @Override
    public void start() {
        dinosaur.stopIdling();
    }

    @Override
    public void stop() {
        player = null;
    }

    @Override
    public boolean requiresUpdateEveryTick() {
        return true;
    }

    @Override
    public void tick() {
        if (player == null) {
            return;
        }
        Vec3 way = player.getEyePosition().add(player.getViewVector(1.0F).scale(REACH)).add(0.0, HAND_HEIGHT, 0.0).subtract(dinosaur.diving().center());
        if (!dinosaur.isActing()) {
            feelSnout();
        }
        double left = way.horizontalDistance() - snout - GAP;
        if (left < TOO_CLOSE && dinosaur.handFeeding().progress() == 0.0F) {
            dinosaur.handFeeding().shyAway();
        }
        float normal = dinosaur.diving().motion().speed();
        float speed = dinosaur.action() == DinosaurAction.SHY || Math.abs(left) < ARRIVED ? 0.0F : (float) Mth.clamp(left * SLOWING, -dinosaur.diving().motion().backSpeed(), normal * PACE);
        dinosaur.getLookControl().setLookAt(player, dinosaur.getHeadRotSpeed(), dinosaur.getMaxHeadXRot());
        dinosaur.diving().swim(new Course(FreeSteering.yawOf(way), 0.0F, speed, true), way.y - snoutHeight);
    }

    /** Where its snout is compared to the middle of its body. That is different at every age, and a long neck never holds still. */
    private void feelSnout() {
        Vec3 center = dinosaur.diving().center();
        Vec3 forward = dinosaur.forward();
        snout = 0.0;
        for (DinosaurPart part : dinosaur.parts()) {
            if (part.region() != HitRegion.HEAD) {
                continue;
            }
            Vec3 middle = part.getBoundingBox().getCenter().subtract(center);
            double front = middle.dot(forward) + part.getBbWidth() / 2.0;
            if (front > snout) {
                snout = front;
                snoutHeight = middle.y;
            }
        }
    }
}
