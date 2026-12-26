package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.zoo.Grounds;
import net.axelwf.dinomod.zoo.PaddockStationBlockEntity;
import net.axelwf.dinomod.zoo.Pen;
import net.axelwf.dinomod.zoo.Range;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Where a tame dinosaur lives while it does what it likes instead of following its owner: in a pen of a zoo, or around the spot where it was told to
 * wander. Also remembers where one that was told to stay goes back to after a fight. Only known on the server.
 */
public final class Residing {
    private static final int CHECK_INTERVAL = 20;
    private static final String PLACE_TAG = "Paddock";
    private static final String SPOT_TAG = "Spot";
    private static final String WANDERING_TAG = "Wandering";

    private final DinosaurEntity dinosaur;
    private @Nullable GlobalPos place;
    private boolean penned;
    /** Where it wanders around, or if it does not, where it goes back to and stays. Every other order ends that. */
    private @Nullable GlobalPos spot;
    private boolean wandering;
    /** The land around its spot, made when somebody asks for it. */
    private @Nullable Range range;

    Residing(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    public boolean isResident() {
        return place != null;
    }

    public boolean isAt(PaddockStationBlockEntity station) {
        return place != null && station.getLevel() != null && place.dimension() == station.getLevel().dimension() && place.pos().equals(station.getBlockPos());
    }

    /** Null while it is not loaded. */
    public @Nullable PaddockStationBlockEntity station() {
        if (place == null || dinosaur.level().getServer() == null) {
            return null;
        }
        ServerLevel level = dinosaur.level().getServer().getLevel(place.dimension());
        return level != null && level.isLoaded(place.pos()) && level.getBlockEntity(place.pos()) instanceof PaddockStationBlockEntity station ? station : null;
    }

    /** Null without one, and while nobody knows it yet. */
    public @Nullable Pen pen() {
        PaddockStationBlockEntity station = station();
        return station == null ? null : station.pen();
    }

    /** Leaves its herd or its work for this. */
    public void moveIn(PaddockStationBlockEntity station) {
        leave();
        dinosaur.work().leave();
        dinosaur.herding().leave();
        dinosaur.perching().end();
        place = GlobalPos.of(station.getLevel().dimension(), station.getBlockPos());
        dinosaur.setTarget(null);
        dinosaur.setOrderedToSit(false);
        dinosaur.getNavigation().stop();
    }

    // ---- a spot of its own

    /** Strolls around here from now on. */
    public void wander() {
        dinosaur.setOrderedToSit(false);
        dinosaur.getNavigation().stop();
        settle(true);
    }

    /** One that was told to stay gets up, and goes back as soon as it has nothing else to do, see {@link net.axelwf.dinomod.entity.ai.HomeGoal}. */
    public void leavePost() {
        if (dinosaur.isOrderedToSit()) {
            dinosaur.setOrderedToSit(false);
            settle(false);
        }
    }

    /** It is back at its spot, or does not get there. */
    public void arrive() {
        if (spot != null && !wandering) {
            dinosaur.herding().stay();
        }
    }

    private void settle(boolean wandering) {
        BlockPos here = dinosaur.blockPosition();
        spot = GlobalPos.of(dinosaur.level().dimension(), dinosaur.isAirborne() ? dinosaur.level().getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, here) : here);
        this.wandering = wandering;
        range = null;
    }

    void forgetSpot() {
        spot = null;
        wandering = false;
        range = null;
    }

    public boolean isWandering() {
        return wandering;
    }

    /** Whether it wanders, or was told to stay and has not got back yet. */
    public boolean hasSpot() {
        return spot != null;
    }

    public @Nullable Vec3 spot() {
        return spot == null ? null : Vec3.atBottomCenterOf(spot.pos());
    }

    /** How far away from its spot it may be, in blocks. */
    public double range() {
        return wandering ? Range.DISTANCE : 0.0;
    }

    private @Nullable Range surroundings() {
        if (range == null && wandering && dinosaur.level() instanceof ServerLevel level) {
            range = Range.around(level, spot.pos(), dinosaur.bodyRadius());
        }
        return range;
    }

    /** Whoever rides, carries or leads it decides where it is from now on. */
    private boolean isTakenAway() {
        return dinosaur.riding().rider() != null || dinosaur.isPassenger() || dinosaur.isLeashed() || spot.dimension() != dinosaur.level().dimension();
    }

    // ---- both

    /** Follows its owner again. */
    public void leave() {
        forgetSpot();
        PaddockStationBlockEntity station = station();
        place = null;
        penned = false;
        if (station != null) {
            station.forget(dinosaur);
        }
    }

    /** Runs on the server. */
    void tick() {
        if (dinosaur.tickCount % CHECK_INTERVAL != 0) {
            return;
        }
        if (wandering && isTakenAway()) {
            settle(true);
        } else if (spot != null && isTakenAway()) {
            arrive();
        }
        if (place == null) {
            return;
        }
        PaddockStationBlockEntity station = station();
        ServerLevel level = (ServerLevel) dinosaur.level();
        if (place.dimension() != level.dimension() || (station == null ? level.isLoaded(place.pos()) : !station.houses(dinosaur))) {
            leave();
        } else if (station != null && station.pen() != null) {
            penned = station.pen().isClosed() && station.pen().contains(dinosaur.position());
        }
    }

    /** Whether it has a place of its own, so that it neither follows its owner nor fights for them. */
    public boolean isSettled() {
        return isResident() || hasSpot();
    }

    /** Whether it goes where it likes: wild ones, those that live in a pen, and those that wander. */
    public boolean roams() {
        return !dinosaur.isTame() || isResident() || wandering;
    }

    /** The same without those in a pen, for whoever swims. One that wanders has to get back first when it is too far away. */
    public boolean roamsFreely() {
        return !dinosaur.isTame() || wandering && (surroundings() == null || surroundings().distance(dinosaur.position()) <= Range.DISTANCE);
    }

    /** Where it strolls around, or null if it goes anywhere. */
    public @Nullable Grounds grounds() {
        return wandering ? surroundings() : pen();
    }

    /** Whether it may go there by itself. */
    public boolean mayGoTo(Vec3 goal) {
        Grounds grounds = grounds();
        return grounds == null || grounds.contains(goal);
    }

    /** Whether no closed fence is between it and this enemy. They would smell each other otherwise. */
    boolean allows(LivingEntity enemy) {
        return isTogetherWith(enemy) && !(enemy instanceof DinosaurEntity other && !other.residing().isTogetherWith(dinosaur));
    }

    private boolean isTogetherWith(LivingEntity other) {
        return !penned || mayGoTo(other.position());
    }

    void save(CompoundTag tag) {
        if (place != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, place).result().ifPresent(pos -> tag.put(PLACE_TAG, pos));
        }
        if (spot != null) {
            GlobalPos.CODEC.encodeStart(NbtOps.INSTANCE, spot).result().ifPresent(pos -> tag.put(SPOT_TAG, pos));
            tag.putBoolean(WANDERING_TAG, wandering);
        }
    }

    void load(CompoundTag tag) {
        place = tag.contains(PLACE_TAG) ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(PLACE_TAG)).result().orElse(null) : null;
        spot = tag.contains(SPOT_TAG) ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(SPOT_TAG)).result().orElse(null) : null;
        wandering = spot != null && tag.getBoolean(WANDERING_TAG);
        range = null;
    }
}
