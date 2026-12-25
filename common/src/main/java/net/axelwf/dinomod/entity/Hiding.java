package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.entity.hitbox.DinosaurPart;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.targeting.TargetingConditions;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Staying hidden until prey is close: in the ground until somebody comes by, above it while it sneaks up on its target, or in the water with
 * nothing but its eyes out, with and without a target. When and where it does that, and how it moves, is up to a goal, which calls {@link #start} and {@link #end}. This knows whether it is possible and ends it by
 * itself, see {@link #isOver}. {@link Hide} has the numbers of a species.
 */
public final class Hiding {
    /** How long it stays out after that. */
    private static final int PAUSE = 200;
    private static final int LOOK_INTERVAL = 10;
    private static final int WATCH_INTERVAL = 3;
    /** From here on into digging itself in it has to dig its way out again. */
    private static final int COVERED_TICK = 24;
    /** When the ground breaks open as it comes out. */
    private static final int BREAK_TICK = 3;
    private static final int DIG_INTERVAL = 4;
    private static final int DIG_DUST = 14;
    private static final int BREAK_DUST = 90;
    /** How far up it gets out of what fell on it, in blocks. */
    private static final int MOST_COVER = 4;
    /** Whoever sneaks is noticed by a target that looks past it by this many degrees at most: the closer it is, the harder it is to overlook. */
    private static final double WIDEST_VIEW = 60.0;
    private static final double NARROWEST_VIEW = 20.0;
    /** The same in between: this divided by the distance in blocks. */
    private static final double VIEW = 600.0;
    /** A target that has seen through it is worth a chase this many times as far away as the ambush. */
    private static final double RUSH = 2.0;
    /** How long it leaves alone anybody who is further away. */
    private static final int SPARED_TICKS = 600;
    private static final String TAG = "Hidden";

    private final DinosaurEntity dinosaur;
    private final TargetingConditions prey = TargetingConditions.forCombat();
    private boolean digging;
    private int readyAt;
    /** Whether its target looks at it, and for how many ticks altogether. */
    private boolean watched;
    private int watchedTicks;
    /** Whom it has lost interest in, and until when. */
    private @Nullable LivingEntity spared;
    private int sparedUntil;

    Hiding(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Whether it lies in wait. Known on every side. */
    public boolean isHidden() {
        return dinosaur.isHidden();
    }

    /** The same, or just digging itself in. Only known on the server. */
    public boolean isActive() {
        return isHidden() || digging;
    }

    /** Whether it lies under the ground. Known on every side. */
    public boolean isBuried() {
        return isHidden() && isBurrower();
    }

    /** Whether it sneaks up on its target. Known on every side. */
    public boolean isStalking() {
        return isHidden() && !isBurrower();
    }

    /** Whether its target looks at it while it sneaks up. */
    public boolean isWatched() {
        return watched;
    }

    /** Whether it digs itself in and waits, or else it sneaks up on its target. */
    private boolean isBurrower() {
        return dinosaur.hide() != null && dinosaur.hide().burrow() != null;
    }

    /** Whether it lies in the water with its eyes out instead. */
    private boolean isLurker() {
        return dinosaur.hide() != null && dinosaur.hide().lurk() != null;
    }

    /** Whether it has a reason to hide, wherever that would be. One that sneaks needs a target for it, one in the ground must not have any. */
    public boolean isPossible() {
        return dinosaur.hide() != null && !isActive() && dinosaur.tickCount >= readyAt && dinosaur.threat() == null
            && (isBurrower() ? !dinosaur.isTame() && dinosaur.getTarget() == null : isLurker() ? canLurk() : isStillFar(dinosaur.getTarget()))
            && !dinosaur.isLeashed() && !dinosaur.isVehicle() && !dinosaur.isPassenger();
    }

    /** At the surface, with nobody close that it wants to eat. */
    private boolean canLurk() {
        return dinosaur.diving().isSwimming() && !dinosaur.isDiving() && !dinosaur.lunging().isActive() && !dinosaur.isAggressive()
            && (dinosaur.getTarget() == null || isStillFar(dinosaur.getTarget()));
    }

    private boolean isStillFar(@Nullable LivingEntity target) {
        return target != null && target.isAlive() && !isClose(target);
    }

    private boolean isClose(Entity prey) {
        return prey.closerThan(dinosaur, dinosaur.hide().ambush());
    }

    /** Whether it could hide at this place. To dig itself in it needs level ground of the right kind from end to end, and nothing on it. */
    public boolean fits(Vec3 place) {
        Hide.Burrow burrow = dinosaur.hide().burrow();
        if (burrow == null) {
            return true;
        }
        double reach = dinosaur.bodyRadius();
        int y = Mth.floor(place.y + 1.0E-3);
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = Mth.floor(place.x - reach); x <= Mth.floor(place.x + reach); x++) {
            for (int z = Mth.floor(place.z - reach); z <= Mth.floor(place.z + reach); z++) {
                double awayX = Mth.clamp(place.x, x, x + 1.0) - place.x;
                double awayZ = Mth.clamp(place.z, z, z + 1.0) - place.z;
                if (awayX * awayX + awayZ * awayZ >= reach * reach) {
                    continue;
                }
                BlockState above = dinosaur.level().getBlockState(pos.set(x, y, z));
                BlockState ground = dinosaur.level().getBlockState(pos.setY(y - 1));
                if (!ground.is(burrow.ground()) || !ground.isCollisionShapeFullBlock(dinosaur.level(), pos)
                    || !above.getFluidState().isEmpty() || !above.getCollisionShape(dinosaur.level(), pos.setY(y)).isEmpty()) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Hides right here, if that works. */
    public boolean start() {
        if (!isPossible() || !isLurker() && !dinosaur.onGround() || !fits(dinosaur.position())) {
            return false;
        }
        if (!isBurrower()) {
            watched = false;
            watchedTicks = 0;
            dinosaur.setHidden(true);
            return true;
        }
        digging = dinosaur.perform(DinosaurAction.DIG_IN);
        return digging;
    }

    /** Lies still in the water while it waits for something to come by: out of sight where it is deep, and on its belly where it is not. Has to be called every tick. */
    public void rest() {
        if (!isLurker() || dinosaur.getTarget() != null) {
            return;
        }
        if (dinosaur.diving().isSwimming()) {
            start();
        } else if (dinosaur.isInWater()) {
            dinosaur.perform(DinosaurAction.SUNBATHE);
        }
    }

    /** Goes on with something else. If that is prey, it stays hidden for it. */
    public void stopResting() {
        if (isLurker()) {
            dinosaur.stopIdling();
            if (dinosaur.getTarget() == null) {
                end();
                readyAt = dinosaur.tickCount;
            }
        }
    }

    /** Whether it cares about this one right now. In the ground, and after losing interest, only when it comes close. */
    boolean notices(Entity prey) {
        return !isBuried() && !(prey == spared && dinosaur.tickCount < sparedUntil) || isClose(prey);
    }

    /** Runs on the server. */
    void tick() {
        if (dinosaur.hide() == null) {
            return;
        }
        if (digging && dinosaur.action() == DinosaurAction.NONE) {
            digging = false;
            bury();
        }
        digging = digging && dinosaur.action() == DinosaurAction.DIG_IN;
        throwDirt();
        if (isStalking()) {
            watched = isSeenBy(dinosaur.getTarget());
            watchedTicks = Math.max(watchedTicks + (watched ? 1 : -1), 0);
            if (watchedTicks >= dinosaur.hide().patience()) {
                giveUp();
            }
        }
        if (isActive() && isOver()) {
            end();
        }
    }

    private boolean isSeenBy(@Nullable LivingEntity target) {
        if (target == null) {
            return false;
        }
        Vec3 way = dinosaur.getEyePosition().subtract(target.getEyePosition());
        if (isLurker() && way.length() > dinosaur.hide().lurk().visible()) {
            return false;
        }
        double view = Mth.clamp(VIEW / way.length(), NARROWEST_VIEW, WIDEST_VIEW);
        return way.normalize().dot(target.getViewVector(1.0F)) > Math.cos(view * Mth.DEG_TO_RAD) && target.hasLineOfSight(dinosaur);
    }

    /** Stops sneaking up because it does not work. A target that is not far away has to fight now, and it loses interest in any other. */
    public void giveUp() {
        LivingEntity target = dinosaur.getTarget();
        if (isStalking() && target != null && !target.closerThan(dinosaur, dinosaur.hide().ambush() * RUSH)) {
            spared = target;
            sparedUntil = dinosaur.tickCount + SPARED_TICKS;
            dinosaur.setTarget(null);
        }
        end();
    }

    /** Somebody has found it, and gets all of its attention. */
    void hurt() {
        spared = null;
        end();
    }

    /** Everything that ends it, besides being hurt or passing out and what its goal decides. */
    private boolean isOver() {
        return dinosaur.threat() != null || dinosaur.isLeashed()
            || (isLurker() ? !canLurk() || dinosaur.isVehicle() : dinosaur.isInWater() || (isBurrower() ? isDisturbed() : !isStillFar(dinosaur.getTarget())));
    }

    /** Whether somebody comes close, or changes something about the ground. */
    private boolean isDisturbed() {
        return somebodyIsNear() || dinosaur.getTarget() != null || dinosaur.isTame() || !dinosaur.onGround()
            || dinosaur.tickCount % LOOK_INTERVAL == 0 && !fits(dinosaur.position());
    }

    /** The goals that look for prey take a while, and until then a player would already be gone. */
    private boolean somebodyIsNear() {
        return dinosaur.tickCount % WATCH_INTERVAL == 0 && dinosaur.level().getNearestPlayer(prey.range(dinosaur.hide().ambush()), dinosaur) != null;
    }

    private void bury() {
        dinosaur.setHidden(true);
        dinosaur.start(DinosaurAction.BURIED);
    }

    /** Comes out. Does nothing if it does not hide. */
    public void end() {
        if (!isActive()) {
            return;
        }
        boolean covered = isCovered();
        boolean acts = dinosaur.action() == DinosaurAction.DIG_IN || dinosaur.action() == DinosaurAction.BURIED;
        digging = false;
        watched = false;
        dinosaur.setHidden(false);
        readyAt = dinosaur.tickCount + PAUSE;
        if (acts) {
            climbOut();
            dinosaur.start(covered && dinosaur.isAlive() ? DinosaurAction.DIG_OUT : DinosaurAction.NONE);
        }
    }

    /** On top of whatever has fallen on it. */
    private void climbOut() {
        for (int height = 0; height <= MOST_COVER; height++) {
            if (dinosaur.level().noBlockCollision(dinosaur, dinosaur.getBoundingBox().move(0.0, height, 0.0))) {
                if (height > 0) {
                    dinosaur.appearAt(dinosaur.position().add(0.0, height, 0.0));
                }
                return;
            }
        }
    }

    private void throwDirt() {
        DinosaurAction action = dinosaur.action();
        int tick = dinosaur.actionTicks();
        boolean breaks = action == DinosaurAction.DIG_OUT && tick == BREAK_TICK;
        if (!breaks && (action != DinosaurAction.DIG_IN || tick % DIG_INTERVAL != 0)) {
            return;
        }
        BlockState ground = dinosaur.getBlockStateOn();
        if (ground.isAir() || !(dinosaur.level() instanceof ServerLevel level)) {
            return;
        }
        double spread = dinosaur.bodyRadius() / 3.0;
        level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, ground), dinosaur.getX(), dinosaur.getY() + 0.1, dinosaur.getZ(), breaks ? BREAK_DUST : DIG_DUST, spread, 0.1, spread, breaks ? 0.3 : 0.1);
        SoundType sound = ground.getSoundType();
        dinosaur.playSound(breaks ? sound.getBreakSound() : sound.getHitSound(), sound.getVolume() * (breaks ? 2.0F : 0.6F), sound.getPitch() * 0.7F);
    }

    /** Whether the ground is above its back, also shortly before and after it lies there. Known on every side. */
    public boolean isCovered() {
        return isBuried() || dinosaur.action() == DinosaurAction.DIG_IN && dinosaur.actionTicks() >= COVERED_TICK
            || dinosaur.action() == DinosaurAction.DIG_OUT && dinosaur.actionTicks() <= BREAK_TICK;
    }

    /** Whether the ground protects this part of its body. */
    public boolean covers(DinosaurPart part) {
        return isBuried() && part.getBoundingBox().getCenter().y < dinosaur.getY();
    }

    /** Only in the ground. Whoever sneaks has no target any more when it is loaded. */
    void save(CompoundTag tag) {
        if (isBuried()) {
            tag.putBoolean(TAG, true);
        }
    }

    void load(CompoundTag tag) {
        if (tag.getBoolean(TAG) && isBurrower()) {
            bury();
        }
    }
}
