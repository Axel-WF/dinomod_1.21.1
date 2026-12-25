package net.axelwf.dinomod.entity;

import java.util.List;

/**
 * How a species holds its prey, however it got hold of it, see {@link Holding}. Lengths are in blocks at scale 1.
 *
 * @param preyWidth widest prey it can hold
 * @param preyHeight tallest prey it can hold
 * @param distance how far in front of its centre the prey is
 * @param grip damage it takes before it lets go
 * @param ticks how long it holds on
 * @param strikes ticks into that at which it hurts its prey
 * @param damage what each of those costs. Whatever else they do goes into {@link DinosaurEntity#afterStrike}
 * @param flat whether its prey lies on the ground. Otherwise it stands
 */
public record Hold(float preyWidth, float preyHeight, float distance, float grip, int ticks, List<Integer> strikes, float damage, boolean flat) {
}
