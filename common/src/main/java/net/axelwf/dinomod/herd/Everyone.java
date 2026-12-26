package net.axelwf.dinomod.herd;

import java.util.List;
import net.axelwf.dinomod.entity.DinosaurEntity;
import net.axelwf.dinomod.entity.hitbox.DinosaurTracker;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/** All tame dinosaurs around a player that are not in the {@link Herd}, at an antenna or in a pen. There may be a hundred of them. */
public final class Everyone {
    /** So many of them set off in the same tick. Otherwise a hundred would look for their way at once. */
    private static final int PER_TICK = 8;

    private Everyone() {
    }

    /** @param lookedAt what the player looks at, if the order is about that */
    public static void order(ServerPlayer player, HerdOrder order, @Nullable Entity lookedAt) {
        List<DinosaurEntity> listeners = listeners(player);
        if (listeners.isEmpty()) {
            Herd.say(player, "everyone.nobody");
            return;
        }
        switch (order) {
            case ATTACK -> {
                LivingEntity target = lookedAt instanceof LivingEntity living && Herd.isFairGame(player, living) && Herd.isEnemy(player, living) ? living : null;
                List<DinosaurEntity> fighters = target == null ? List.of() : listeners.stream().filter(dinosaur -> canFight(dinosaur, target)).toList();
                if (fighters.isEmpty()) {
                    Herd.say(player, "everyone.no_target");
                    return;
                }
                for (int i = 0; i < fighters.size(); i++) {
                    DinosaurEntity dinosaur = fighters.get(i);
                    dinosaur.herding().soon(i / PER_TICK, () -> dinosaur.herding().attackAndReturn(target));
                }
                Herd.say(player, "everyone.attack", fighters.size(), target.getName());
            }
            case FOLLOW -> {
                for (int i = 0; i < listeners.size(); i++) {
                    DinosaurEntity dinosaur = listeners.get(i);
                    dinosaur.herding().soon(i / PER_TICK, dinosaur.herding()::follow);
                }
                Herd.say(player, "everyone.follow", listeners.size());
            }
            case STAY -> {
                listeners.forEach(dinosaur -> dinosaur.herding().stay());
                Herd.say(player, "everyone.stay", listeners.size());
            }
            case WANDER -> {
                listeners.forEach(dinosaur -> dinosaur.herding().wander());
                Herd.say(player, "everyone.wander", listeners.size());
            }
            default -> throw new IllegalStateException("Only for the herd: " + order);
        }
        Herd.whistle(player, order);
    }

    /** Whoever hears the player and can do something. Those on a shoulder or in a net are carried, and tiny ones never take orders. */
    private static List<DinosaurEntity> listeners(ServerPlayer player) {
        Herd herd = Herds.of(player.server).herd(player.getUUID());
        return ((DinosaurTracker) player.level()).dinomod$dinosaurs().stream()
            .filter(dinosaur -> dinosaur.isOwnedBy(player) && dinosaur.isAlive() && dinosaur.closerThan(player, Herd.EARSHOT) && !dinosaur.species().isTiny()
                && !dinosaur.isKnockedOut() && !dinosaur.isPassenger() && !dinosaur.hasPassenger(passenger -> passenger instanceof Player) && !dinosaur.perching().isActive()
                && !dinosaur.work().isEmployed() && !dinosaur.residing().isResident() && !herd.contains(dinosaur.getUUID())).toList();
    }

    /** Whether it dares to, and gets there. */
    private static boolean canFight(DinosaurEntity dinosaur, LivingEntity target) {
        return dinosaur.canAttack(target) && dinosaur.canHuntIn(target) && (!dinosaur.diving().isAquatic() || target.isInWater());
    }
}
