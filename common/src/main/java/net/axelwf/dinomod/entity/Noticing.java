package net.axelwf.dinomod.entity;

import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;

/**
 * How close somebody has to come before a wild one notices him. Every goal knows its own distance: seeing players, prey or danger, or feeling
 * steps. All of them ask here whether whoever is there treads so softly that it does not notice him yet. {@link DinosaurEntity#quietness} is
 * the number of a species.
 */
public final class Noticing {
    /** Who is this close to his animal walks beside it, in blocks. */
    private static final double BESIDE = 8.0;
    /** How much faster than a walk with a rider still counts as walking. */
    private static final double HURRY = 1.3;

    private Noticing() {
    }

    /**
     * Whether somebody who treads softly is still too far away to be noticed.
     *
     * @param distance how far away the watcher notices anybody else, in blocks
     */
    public static boolean slipsPast(DinosaurEntity watcher, LivingEntity other, double distance) {
        double quietness = quietness(other);
        return quietness < 1.0 && !other.closerThan(watcher, distance * quietness);
    }

    /** A rider is as quiet as his animal, and so is an owner who walks next to it. */
    private static double quietness(LivingEntity other) {
        if (other.getRootVehicle() instanceof DinosaurEntity dinosaur) {
            return treadsSoftly(dinosaur) ? dinosaur.quietness() : 1.0;
        }
        if (!(other instanceof Player player) || player.isSprinting()) {
            return 1.0;
        }
        double quietest = 1.0;
        for (DinosaurEntity dinosaur : ((DinosaurTracker) player.level()).dinomod$dinosaurs()) {
            if (dinosaur.quietness() < quietest && dinosaur.isOwnedBy(player) && dinosaur.isAlive() && isBeside(dinosaur, player)) {
                quietest = dinosaur.quietness();
            }
        }
        return quietest;
    }

    /** With a rider while he does not sprint, or next to its owner while neither of them hurries. A wild one only when it sneaks. */
    private static boolean treadsSoftly(DinosaurEntity dinosaur) {
        if (dinosaur.quietness() == 1.0F) {
            return false;
        }
        return dinosaur.riding().rider() != null ? !dinosaur.riding().isSprinting()
            : dinosaur.isTame() ? dinosaur.getOwner() instanceof Player owner && !owner.isSprinting() && isBeside(dinosaur, owner)
            : dinosaur.hiding().isStalking();
    }

    private static boolean isBeside(DinosaurEntity dinosaur, Player owner) {
        return dinosaur.followsOwner() && dinosaur.getTarget() == null && dinosaur.closerThan(owner, BESIDE)
            && dinosaur.moved().horizontalDistance() <= dinosaur.groundSpeed(dinosaur.riding().mount().walkSpeed()) * HURRY;
    }
}
