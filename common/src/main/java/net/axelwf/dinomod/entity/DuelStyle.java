package net.axelwf.dinomod.entity;

import net.minecraft.world.phys.Vec3;

/**
 * How a species fights its rivals under water, see {@link Duel}. Needs the animations {@code duel_circle}, {@code duel_ram}, {@code duel_bite} and
 * {@code duel_hit}, with the same times as those of its rivals.
 *
 * @param prey where the middle of whoever it bites has to be then, from its own middle: to its right, up, and ahead. In blocks at scale 1
 * @param turn how many degrees to the right of where it looks itself he has to look
 */
public record DuelStyle(Vec3 prey, float turn) {
}
