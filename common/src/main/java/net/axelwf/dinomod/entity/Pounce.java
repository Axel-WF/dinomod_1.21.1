package net.axelwf.dinomod.entity;

/**
 * How a species leaps at its prey and holds it down. Lengths are in blocks at scale 1.
 *
 * @param minDistance shortest leap
 * @param maxDistance longest leap
 * @param maxRise how much higher than itself it can land
 * @param damage what being hit by the leap costs
 * @param preyWidth widest prey it can hold down
 * @param preyHeight tallest prey it can hold down
 * @param holdDistance how far in front of its centre the prey lies
 * @param biteDamage what each bite costs while it holds the prey down
 * @param grip damage it takes before it lets go
 */
public record Pounce(float minDistance, float maxDistance, float maxRise, float damage, float preyWidth, float preyHeight,
                     float holdDistance, float biteDamage, float grip) {
}
