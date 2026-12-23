package net.axelwf.dinomod.entity;

/**
 * How a species charges, see {@link Charging}.
 *
 * @param stride blocks one cycle of the {@code charge} animation covers at scale 1
 * @param speed top speed, in blocks per second
 * @param buildUp seconds from standing to that
 * @param turnSpeed degrees per tick it can still turn at top speed
 * @param minDamage what being hit costs at the lowest speed that hurts
 * @param maxDamage the same at top speed
 * @param reach how far in front of its centre its horns meet a wall, in blocks at scale 1
 */
public record Charge(float stride, float speed, float buildUp, float turnSpeed, float minDamage, float maxDamage, float reach) {
}
