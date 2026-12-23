package net.axelwf.dinomod.entity.ai;

import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/** One dinosaur's ties to the others of its kind: who they are, and what they hunt together. */
public final class Pack {
    /** How far a call for help carries, in blocks. */
    static final double CALL_DISTANCE = 32.0;

    private final DinosaurEntity dinosaur;
    private final boolean social;
    private @Nullable PackHunt hunt;

    /** @param social whether its species lives in packs. Otherwise it never has any mates */
    public Pack(DinosaurEntity dinosaur, boolean social) {
        this.dinosaur = dinosaur;
        this.social = social;
    }

    /** Wild ones stick together, and so do those with the same owner. */
    public boolean isMate(Entity other) {
        return social && other != dinosaur && other.getType() == dinosaur.getType() && other instanceof DinosaurEntity mate
            && (dinosaur.isTame() ? dinosaur.hasSameOwner(mate) : !mate.isTame());
    }

    /** Mates within this many blocks that are awake. */
    List<DinosaurEntity> mates(double distance) {
        return ((DinosaurTracker) dinosaur.level()).dinomod$dinosaurs().stream()
            .filter(other -> isMate(other) && other.isAlive() && !other.isKnockedOut() && other.closerThan(dinosaur, distance)).toList();
    }

    /** The hunt for this target. Joins the one its mates have started, or starts one. */
    PackHunt hunt(LivingEntity target) {
        if (hunt == null || hunt.target() != target) {
            leaveHunt();
            hunt = mates(CALL_DISTANCE * 2.0).stream().map(mate -> mate.pack().hunt)
                .filter(other -> other != null && other.target() == target).findFirst().orElseGet(() -> new PackHunt(target));
            hunt.join(dinosaur);
        }
        return hunt;
    }

    void leaveHunt() {
        if (hunt != null) {
            hunt.leave(dinosaur);
            hunt = null;
        }
    }
}
