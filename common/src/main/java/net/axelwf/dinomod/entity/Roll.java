package net.axelwf.dinomod.entity;

/**
 * How a species rolls away as a ball, see {@link Rolling}.
 *
 * @param stride blocks one turn covers at scale 1
 * @param height how high the ball is, in blocks at scale 1
 * @param speed top speed on level ground, in blocks per second
 * @param minDamage what being hit costs at the lowest speed that hurts
 * @param maxDamage the same at top speed
 * @param rumble what it sounds like, a few times per turn
 */
public record Roll(float stride, float height, float speed, float minDamage, float maxDamage, DinosaurSounds.Sound rumble) {
}
