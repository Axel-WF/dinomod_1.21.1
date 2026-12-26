package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.zoo.PaddockStationBlockEntity;
import net.axelwf.dinomod.zoo.Pen;
import net.minecraft.core.GlobalPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** In which pen of a zoo a tame dinosaur lives. There it does what it likes instead of following its owner. Only known on the server. */
public final class Residing {
    private static final int CHECK_INTERVAL = 20;
    private static final String PLACE_TAG = "Paddock";

    private final DinosaurEntity dinosaur;
    private @Nullable GlobalPos place;
    private boolean penned;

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

    /** Follows its owner again. */
    public void leave() {
        PaddockStationBlockEntity station = station();
        place = null;
        penned = false;
        if (station != null) {
            station.forget(dinosaur);
        }
    }

    /** Runs on the server. */
    void tick() {
        if (place == null || dinosaur.tickCount % CHECK_INTERVAL != 0) {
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

    /** Whether it goes where it likes: wild ones, and those that live in a pen. */
    public boolean roams() {
        return !dinosaur.isTame() || isResident();
    }

    /** Whether it may go there by itself. */
    public boolean mayGoTo(Vec3 goal) {
        Pen pen = pen();
        return pen == null || pen.contains(goal);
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
    }

    void load(CompoundTag tag) {
        place = tag.contains(PLACE_TAG) ? GlobalPos.CODEC.parse(NbtOps.INSTANCE, tag.get(PLACE_TAG)).result().orElse(null) : null;
    }
}
