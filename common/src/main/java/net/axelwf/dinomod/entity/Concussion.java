package net.axelwf.dinomod.entity;

import net.minecraft.world.entity.LivingEntity;

/**
 * What the blows of a very hard head do besides hurting: everybody but giants gets {@link Dizziness dizzy}, and dinosaurs of any size come closer to
 * passing out. Counts for every attack of a species, also for running somebody over.
 *
 * @param torpor for every point of damage the blow has before armor
 * @param ticks how long others are dizzy
 */
public record Concussion(float torpor, int ticks) {
    /** Runs on the server after a blow that hurt. */
    void strike(DinosaurEntity attacker, LivingEntity target, float damage) {
        if (!target.isAlive()) {
            return;
        }
        if (!Ramming.isHuge(target)) {
            Dizziness.daze(target, ticks, attacker);
        }
        if (target instanceof DinosaurEntity dinosaur) {
            dinosaur.tranquilize(damage * torpor);
        }
    }
}
