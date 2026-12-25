package net.axelwf.dinomod.entity.ai;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import net.axelwf.dinomod.entity.DinosaurAction;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.Noticing;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ai.goal.target.TargetGoal;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Goes after players whose steps it feels through the ground, also behind walls. It never notices anyone who sneaks or stands still,
 * and leaves alone whoever stands in bright light. The first step only makes it listen.
 */
public final class FeelStepsGoal extends TargetGoal {
    private static final int LOOK_INTERVAL = 5;
    /** Blocks between two looks from which on it feels somebody. */
    private static final double STEP = 0.2;
    /** How long it listens before it goes after whoever still walks. */
    private static final int LISTENING_TICKS = 30;
    /** How long it remembers the first step. */
    private static final int ALERT_TICKS = 300;
    /** How long somebody has to stay unnoticed until it gives up. */
    private static final int MEMORY_TICKS = 100;
    /** This close it notices everybody, in blocks. */
    private static final double TOUCH = 3.0;
    /** How close it tolerates players when it is not hungry, in blocks. */
    private static final double TOLERANCE = 8.0;
    private static final int BRIGHT = 10;

    private final DinosaurEntity dinosaur;
    private final double distance;
    private final TargetingConditions conditions;
    /** Where everybody nearby was at the last look. */
    private final Map<UUID, Vec3> places = new HashMap<>();
    private int nextLook;
    private int alertedAt = -ALERT_TICKS;
    private int feltAt;

    /** @param distance blocks at which it feels somebody walk */
    public FeelStepsGoal(DinosaurEntity dinosaur, double distance) {
        super(dinosaur, false);
        this.dinosaur = dinosaur;
        this.distance = distance;
        this.conditions = TargetingConditions.forCombat().ignoreLineOfSight().ignoreInvisibilityTesting().range(distance);
        setFlags(EnumSet.of(Flag.TARGET));
    }

    @Override
    public boolean canUse() {
        if (dinosaur.tickCount < nextLook || !dinosaur.isWildHunter()) {
            return false;
        }
        Player walker = findWalker();
        if (walker == null) {
            return false;
        }
        int listened = dinosaur.tickCount - alertedAt;
        if (listened >= ALERT_TICKS) {
            alertedAt = dinosaur.tickCount;
            dinosaur.perform(DinosaurAction.SENSE);
            return false;
        }
        targetMob = walker;
        return listened >= LISTENING_TICKS;
    }

    private Player findWalker() {
        nextLook = dinosaur.tickCount + LOOK_INTERVAL;
        Player closest = null;
        Map<UUID, Vec3> before = Map.copyOf(places);
        places.clear();
        for (Player player : dinosaur.level().players()) {
            if (!player.closerThan(dinosaur, distance)) {
                continue;
            }
            places.put(player.getUUID(), player.position());
            if (isFelt(player, before.get(player.getUUID())) && bothers(player) && !isLit(player) && conditions.test(dinosaur, player) && !Noticing.slipsPast(dinosaur, player, distance)
                && (closest == null || dinosaur.distanceToSqr(player) < dinosaur.distanceToSqr(closest))) {
                closest = player;
            }
        }
        return closest;
    }

    private boolean bothers(Player player) {
        return dinosaur.food().isHunting() || player.closerThan(dinosaur, TOLERANCE);
    }

    private boolean isFelt(Player player, Vec3 before) {
        Entity walker = player.getRootVehicle();
        return player.closerThan(dinosaur, TOUCH)
            || before != null && player.position().subtract(before).horizontalDistance() > STEP && walker.onGround() && !walker.isSteppingCarefully();
    }

    /** What it wants to stay out of itself. */
    private static boolean isLit(Entity entity) {
        return entity.level().getMaxLocalRawBrightness(entity.blockPosition()) >= BRIGHT;
    }

    @Override
    public void start() {
        dinosaur.setTarget(targetMob);
        feltAt = dinosaur.tickCount;
        super.start();
    }

    @Override
    public boolean canContinueToUse() {
        if (!dinosaur.isWildHunter() || !super.canContinueToUse()) {
            return false;
        }
        if (dinosaur.getTarget() instanceof Player player && dinosaur.tickCount >= nextLook) {
            nextLook = dinosaur.tickCount + LOOK_INTERVAL;
            if (isFelt(player, places.put(player.getUUID(), player.position())) && !isLit(player) || dinosaur.getLastHurtByMob() == player) {
                feltAt = dinosaur.tickCount;
            }
        }
        return dinosaur.tickCount - feltAt < MEMORY_TICKS;
    }

    @Override
    public void stop() {
        super.stop();
        alertedAt = -ALERT_TICKS;
        places.clear();
    }
}
