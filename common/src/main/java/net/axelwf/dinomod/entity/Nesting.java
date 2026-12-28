package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.nest.WildNest;
import net.axelwf.dinomod.nest.WildNests;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** The wild nest it belongs to, if any. Who else lives there is in {@link WildNest}. On the server only. */
public final class Nesting {
    private static final int CHECK_INTERVAL = 40;
    private static final int ANGRY_TICKS = 600;
    private static final String TAG = "Nest";

    private final DinosaurEntity dinosaur;
    private @Nullable BlockPos home;
    private @Nullable Player thief;
    /** Whom it is defending the nest against, and until when. */
    private @Nullable Player enemy;
    private int enemyUntil;
    /** The last tick in which it was still turning towards somebody at its nest. */
    private int turnedAt = -CHECK_INTERVAL;

    Nesting(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    public void settle(BlockPos nest) {
        home = nest;
        dinosaur.restrictTo(nest, WildNest.RANGE);
    }

    public @Nullable BlockPos home() {
        return home;
    }

    public boolean hasHome() {
        return home != null;
    }

    private @Nullable WildNest nest() {
        return home != null && dinosaur.level() instanceof ServerLevel level ? WildNests.of(level).at(home) : null;
    }

    public boolean isParent() {
        WildNest nest = nest();
        return nest != null && nest.isParent(dinosaur.getUUID());
    }

    /** Whether it is its turn to stay at the nest. */
    public boolean isGuard() {
        WildNest nest = nest();
        return nest != null && nest.isGuard(dinosaur.getUUID());
    }

    /** How far away from its nest it lives, in blocks from the middle of its body. */
    public double range() {
        return (isGuard() ? WildNest.GUARD_RANGE : WildNest.RANGE) + dinosaur.bodyRadius();
    }

    /** From its nest, in blocks. 0 without one. */
    public double distance() {
        return home == null ? 0.0 : Vec3.atCenterOf(home).subtract(dinosaur.position()).horizontalDistance();
    }

    /** Whether a fish may swim there by itself. Those that walk go home on their own legs. */
    public boolean mayGoTo(Vec3 goal) {
        return home == null || !dinosaur.diving().isAquatic() || Vec3.atCenterOf(home).subtract(goal).horizontalDistance() <= range();
    }

    /** Whether it has to fly to get home. */
    public boolean isLost() {
        return home != null && distance() > range() * 2.0;
    }

    /** Whoever robbed the nest. */
    public @Nullable Player thief() {
        return thief;
    }

    public void chase(Player thief) {
        this.thief = thief;
    }

    public void defendAgainst(Player enemy) {
        this.enemy = enemy;
        enemyUntil = dinosaur.tickCount + ANGRY_TICKS;
    }

    /** For those that would not dare to attack anybody otherwise. */
    boolean defendsAgainst(LivingEntity other) {
        return other == enemy && dinosaur.tickCount < enemyUntil;
    }

    /** For whoever turns towards an intruder: in every tick in which it does not face him yet. */
    public void turn() {
        turnedAt = dinosaur.tickCount;
    }

    /** Whether it would warn somebody with its side towards him. */
    public boolean isTurning() {
        return dinosaur.tickCount - turnedAt <= 1;
    }

    public void forgetThief() {
        thief = null;
    }

    /** Runs on the server. */
    void tick() {
        if (home == null || dinosaur.tickCount % CHECK_INTERVAL != 0) {
            return;
        }
        WildNest nest = nest();
        if (dinosaur.isTame()) {
            leave();
        } else if (nest == null || !nest.isMember(dinosaur.getUUID())) {
            home = null;
            dinosaur.clearRestriction();
            // From now on it goes away by itself like all the others.
            dinosaur.visit().start();
        } else {
            dinosaur.restrictTo(home, (int) range());
        }
    }

    /** It does not come back: it is dead, gone, or belongs to somebody. */
    void leave() {
        if (home != null && dinosaur.level() instanceof ServerLevel level) {
            WildNests.of(level).leave(home, dinosaur.getUUID());
            home = null;
            dinosaur.clearRestriction();
        }
    }

    void save(CompoundTag tag) {
        if (home != null) {
            tag.put(TAG, NbtUtils.writeBlockPos(home));
        }
    }

    void load(CompoundTag tag) {
        home = NbtUtils.readBlockPos(tag, TAG).orElse(null);
        if (home != null) {
            dinosaur.restrictTo(home, WildNest.RANGE);
        }
    }
}
