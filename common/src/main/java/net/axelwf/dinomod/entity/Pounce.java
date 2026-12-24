package net.axelwf.dinomod.entity;

/**
 * How a species leaps at its prey. Whether it holds it down after that is up to {@link Hold}. Lengths are in blocks at scale 1.
 *
 * @param minDistance shortest leap
 * @param maxDistance longest leap
 * @param maxRise how much higher than itself it can land
 * @param damage what being hit by the leap costs
 * @param reach how far in front of its centre it hits
 */
public record Pounce(float minDistance, float maxDistance, float maxRise, float damage, float reach) {
}
