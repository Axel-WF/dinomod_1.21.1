package net.axelwf.dinomod.entity;

import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/** Where a wild hunter saw a player last, and that it still looks for him there after it has given up the hunt. On the server only. */
public final class Searching {
    private static final int LOOK_INTERVAL = 5;
    private static final int LONGEST = 500;
    /** It does not come back for somebody who got this far away, in blocks. */
    private static final double TOO_FAR = 48.0;
    /** A growl is a quiet, low warning. */
    private static final float GROWL_VOLUME = 0.4F;
    private static final float GROWL_PITCH = 0.75F;

    private final DinosaurEntity dinosaur;
    private @Nullable Player quarry;
    private Vec3 lastSeen = Vec3.ZERO;
    private @Nullable Vec3 place;
    private int until;

    Searching(DinosaurEntity dinosaur) {
        this.dinosaur = dinosaur;
    }

    /** Around where it searches, or null. */
    public @Nullable Vec3 place() {
        return place;
    }

    public void end() {
        place = null;
    }

    public void growl() {
        DinosaurSounds.Sound warning = dinosaur.species().sounds().warning();
        dinosaur.play(new DinosaurSounds.Sound(warning.event(), warning.volume() * GROWL_VOLUME, warning.pitch() * GROWL_PITCH));
    }

    void tick() {
        if (dinosaur.tickCount % LOOK_INTERVAL != 0) {
            return;
        }
        LivingEntity target = dinosaur.getTarget();
        if (!dinosaur.isWildHunter() || dinosaur.food().grazes() || dinosaur.threat() != null || target != null && !(target instanceof Player)) {
            quarry = null;
            place = null;
        } else if (target instanceof Player player) {
            place = null;
            if (player != quarry || dinosaur.getSensing().hasLineOfSight(player)) {
                quarry = player;
                lastSeen = player.position();
            }
        } else if (quarry != null) {
            if (quarry.canBeSeenAsEnemy() && quarry.level() == dinosaur.level() && lastSeen.closerThan(dinosaur.position(), TOO_FAR) && !dinosaur.getSensing().hasLineOfSight(quarry)) {
                place = lastSeen;
                until = dinosaur.tickCount + LONGEST;
            }
            quarry = null;
        }
        if (dinosaur.tickCount >= until) {
            place = null;
        }
    }
}
