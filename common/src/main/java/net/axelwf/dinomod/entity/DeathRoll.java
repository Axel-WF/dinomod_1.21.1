package net.axelwf.dinomod.entity;

import java.util.List;

/**
 * What a species does with the prey in its jaws, see {@link Drowning}: it drags it backwards into the water and rolls with it there. Its
 * animations are {@code drag}, {@code drag_swim}, {@code death_roll_start}, {@code death_roll} and {@code death_roll_end}, of which each of
 * the last three turns it around once.
 *
 * @param leastTurns how often it rolls at least
 * @param mostTurns how often it does if its prey still lives. Armor is hard to chew, so whoever wears enough of it only gets the least
 * @param damage what each turn costs its prey
 * @param depth water it needs for that, in blocks at scale 1
 * @param stride blocks one cycle of {@code drag} covers, at scale 1
 * @param swimStride the same for {@code drag_swim}
 * @param speed how fast it drags prey over the ground, in blocks per second
 * @param swimSpeed the same in deep water
 * @param shakes what it does instead when there is no water, one after the other. Each costs its prey as much as a turn
 */
public record DeathRoll(int leastTurns, int mostTurns, float damage, float depth, float stride, float swimStride, float speed, float swimSpeed, List<DinosaurAction> shakes) {
}
